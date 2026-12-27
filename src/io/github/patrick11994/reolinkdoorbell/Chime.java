// SPDX-License-Identifier: Apache-2.0
package io.github.patrick11994.reolinkdoorbell;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * A synthesized chime on a short-lived thread: the "ding-dong", or one of the soft tunes, low tones with a slow fade
 * (#40), played once or repeated. It follows one of Android's volumes (notifications, media or alarm, from the Chime
 * sound setting) and is scaled by the Chime volume setting: 100 % peaks just under full scale, the default 40 % is
 * the soft chime earlier versions played. Speaker or Answer stops it.
 */
final class Chime {
    private static final int RATE = 24000;
    private static final double PEAK = 32767 * 0.89;  // -1 dBFS at 100 %
    /** The Chime sound setting's options. */
    static final String[] STREAMS = {"Notifications", "Media", "Alarm"};
    /** The Chime tune setting's options; the first is the default. */
    static final String[] TUNES = {"Ding-dong", "Soft two-tone", "Soft melody"};
    /** The silence after each round: between repeats, and after the last, so the speaker plays the end before stop. */
    private static final double GAP = 0.5;
    private static final Map<String, double[]> samples = new ConcurrentHashMap<>();  // per tune, peak 1.0
    private static volatile int generation;  // each play and stop: an older chime still playing stops

    private Chime() {}

    /** One of TUNES, the default for anything else. */
    static String tune(String name) {
        return java.util.Arrays.asList(TUNES).contains(name) ? name : TUNES[0];
    }

    /**
     * How long the first round sounds, about, from play: the tune and the silence after it. Start with the speaker on
     * waits that long, as call mode would silence it; the door's sound then stops the repeats.
     */
    static long millis(String tune) {
        return Math.round((samples(tune(tune)).length / (double) RATE + GAP) * 1000);
    }

    /**
     * percent is the Chime volume setting, stream one of STREAMS, tune one of TUNES, repeats how many rounds; log hears
     * why a chime may stay silent. A chime still playing stops.
     */
    static void play(int percent, String stream, String tune, int repeats, Consumer<String> log) {
        int mine = ++generation;
        Thread thread = new Thread(() -> playNow(percent, stream, tune(tune), Math.max(1, Math.min(3, repeats)), mine, log), "reolink-chime");
        thread.setDaemon(true);
        thread.start();
    }

    /** Stops a chime that is still playing, such as its repeats once someone listens or answers. */
    static void stop() {
        generation++;
    }

    private static void playNow(int percent, String stream, String tune, int repeats, int mine, Consumer<String> log) {
        double[] shape = samples(tune);
        double gain = PEAK * Math.max(0, Math.min(100, percent)) / 100.0;
        int round = shape.length + (int) (RATE * GAP);
        short[] pcm = new short[round * repeats];
        for (int r = 0; r < repeats; r++) {
            for (int i = 0; i < shape.length; i++) pcm[r * round + i] = (short) Math.round(shape[i] * gain);
        }
        int usage = "Media".equals(stream) ? AudioAttributes.USAGE_MEDIA
            : "Alarm".equals(stream) ? AudioAttributes.USAGE_ALARM : AudioAttributes.USAGE_NOTIFICATION_RINGTONE;
        AudioTrack track = null;
        try {
            // Streamed, not static: an Echo Dot cannot create a static track at all (#20), streaming plays everywhere.
            AudioFormat format = new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build();
            int buffer = Math.max(AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2, RATE / 5 * 2);
            track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(format).setBufferSizeInBytes(buffer).setTransferMode(AudioTrack.MODE_STREAM).build();
            if (track.getState() == AudioTrack.STATE_UNINITIALIZED) {
                log.accept("chime: Android did not open the " + stream + " sound");
                return;
            }
            track.play();
            muted(stream, usage, log);
            // Queued without blocking and then played out, both within a deadline: a stalled output must not keep the
            // track and this thread forever.
            long deadline = System.nanoTime() + (pcm.length * 1000L / RATE + 1000) * 1_000_000L;
            int written = 0;
            while (written < pcm.length && System.nanoTime() < deadline && mine == generation) {
                int taken = track.write(pcm, written, pcm.length - written, AudioTrack.WRITE_NON_BLOCKING);
                if (taken < 0) break;
                written += taken;
                if (written < pcm.length) Thread.sleep(10);
            }
            if (mine != generation) {
                track.pause();  // stopped: what is queued goes too
                track.flush();
                return;
            }
            if (written != pcm.length) log.accept("chime: Android took " + written + " of " + pcm.length + " samples");
            while (track.getPlaybackHeadPosition() < written && System.nanoTime() < deadline && mine == generation) Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException unavailable) {
            log.accept("chime: no sound: " + unavailable);  // no sound is better than a failed ring
        } finally {
            if (track != null) {
                try { track.stop(); } catch (RuntimeException ignored) {}
                track.release();
            }
        }
    }

    /** Says so when the Android volume the chime follows is all the way down, such as the ring volume on an Echo Dot (#20). */
    private static void muted(String stream, int usage, Consumer<String> log) {
        try {
            Context app = app();
            if (app == null) return;
            AudioManager audio = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
            int type = usage == AudioAttributes.USAGE_MEDIA ? AudioManager.STREAM_MUSIC
                : usage == AudioAttributes.USAGE_ALARM ? AudioManager.STREAM_ALARM : AudioManager.STREAM_RING;
            int volume = audio.getStreamVolume(type), max = audio.getStreamMaxVolume(type);
            String name = type == AudioManager.STREAM_MUSIC ? "media" : type == AudioManager.STREAM_ALARM ? "alarm" : "ring";
            if (volume == 0) log.accept("chime: the " + name + " volume (Chime sound: " + stream + ") is 0 of " + max + " on this device, so the chime is silent");
            if (type == AudioManager.STREAM_RING && audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) {
                log.accept("chime: this device is on silent or vibrate, which mutes the " + stream + " sound");
            }
        } catch (RuntimeException unknown) {
            // Only a hint for the logs.
        }
    }

    /** Kiosk Satellite's application, which a plugin runs in; start gives no Context. Null if Android hides it. */
    static Context app() {
        try {
            return (Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError hidden) {
            return null;
        }
    }

    private static double[] samples(String tune) {
        return samples.computeIfAbsent(tune, Chime::synthesize);
    }

    /** One round of the tune, peak 1.0. */
    static double[] synthesize(String tune) {
        switch (tune) {
            // Low, nearly pure tones with a soft start and a slow fade, after the examples in #40; a little of the
            // octave above, so small tablet speakers still play them.
            case "Soft two-tone": return notes(new double[][] {{349.23, 0.0}, {293.66, 1.0}}, 4.2, 0.12, 0.9, 0.2);  // F4, D4
            case "Soft melody": return notes(new double[][] {{261.63, 0.0}, {329.63, 0.6}, {392.00, 1.2}, {329.63, 1.8}}, 4.2, 0.12, 1.0, 0.2);  // C4 E4 G4 E4
            default: return notes(new double[][] {{659.25, 0.0}, {523.25, 0.55}}, 1.8, 0.005, 3.2, 0.35);  // E5 "ding", C5 "dong"
        }
    }

    /** Notes of {frequency, start}, each a tone with its octave, rising over attack seconds and fading at decay per second. */
    private static double[] notes(double[][] notes, double length, double attack, double decay, double octave) {
        double[] pcm = new double[(int) (RATE * length)];
        for (double[] note : notes) {
            int start = (int) (note[1] * RATE);
            for (int i = start; i < pcm.length; i++) {
                double t = (i - start) / (double) RATE;
                double envelope = Math.exp(-decay * t) * Math.min(1, t / attack);
                pcm[i] += envelope * (Math.sin(2 * Math.PI * note[0] * t) + octave * Math.sin(2 * Math.PI * note[0] * 2 * t));
            }
        }
        int fade = RATE / 5;  // the last 0.2 s down to silence: no click where the round ends
        for (int i = 0; i < fade; i++) pcm[pcm.length - 1 - i] *= i / (double) fade;
        double peak = 0;
        for (double v : pcm) peak = Math.max(peak, Math.abs(v));
        for (int i = 0; i < pcm.length; i++) pcm[i] /= peak;
        return pcm;
    }
}
