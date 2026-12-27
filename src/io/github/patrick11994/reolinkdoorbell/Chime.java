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
    static final String[] TUNES = {"Ding-dong", "Soft two-tone", "Soft melody", "Single tone", "Three-tone", "Westminster", "Bell", "Marimba", "Wind chimes", "Music box", "Vibraphone", "Harp", "Glass", "Cuckoo", "Knock", "Electric bell", "Soft swell", "Tubular bells", "Auld Lang Syne", "Countdown", "Champagne"};
    /** The silence after the last round, so the speaker plays the end before stop. */
    private static final double GAP = 0.5;
    /** A round cut short for the next one fades out over this long, under the next one's start. */
    private static final double CUT_FADE = 0.15;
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

    /** Seconds from one round's start to the next: the soft tunes' slow fade is cut short, so repeats follow on. */
    private static double period(String tune) {
        switch (tune) {
            case "Soft two-tone": return 3.4;  // the second tone has sounded for 2.4 s
            case "Soft melody": return 3.6;  // the last note has sounded for 1.8 s
            case "Single tone": return 3.0;
            case "Three-tone": return 2.6;  // the last tone has sounded for 1.7 s
            case "Westminster": return 5.0;  // the last note has sounded for 1.2 s
            case "Bell": return 3.0;
            case "Marimba": return 2.0;
            case "Wind chimes": return 3.5;
            case "Music box": return 3.2;
            case "Vibraphone": return 3.0;
            case "Harp": return 2.6;
            case "Glass": return 2.8;
            case "Cuckoo": return 2.4;
            case "Knock": return 2.4;
            case "Electric bell": return 2.3;
            case "Soft swell": return 4.0;
            case "Tubular bells": return 4.0;
            case "Auld Lang Syne": return 6.0;
            case "Countdown": return 3.6;
            case "Champagne": return 3.4;
            default: return 2.0;  // the dong has sounded for 1.45 s
        }
    }

    /** The whole chime, peak 1.0: the rounds, each but the last cut short with a quick fade, and the silence after. */
    static double[] rounds(String tune, int repeats) {
        double[] shape = samples(tune);
        int period = (int) (period(tune) * RATE), fade = (int) (CUT_FADE * RATE);
        double[] pcm = new double[period * (repeats - 1) + shape.length + (int) (RATE * GAP)];
        for (int r = 0; r < repeats; r++) {
            boolean last = r == repeats - 1;
            int length = last ? shape.length : Math.min(shape.length, period + fade);
            for (int i = 0; i < length; i++) {
                double cut = last || i < period ? 1 : 1 - (i - period) / (double) fade;
                pcm[r * period + i] += shape[i] * cut;
            }
        }
        double peak = 0;
        for (double v : pcm) peak = Math.max(peak, Math.abs(v));
        if (peak > 1) for (int i = 0; i < pcm.length; i++) pcm[i] /= peak;  // a fading round under the next one's start
        return pcm;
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
        double[] shape = rounds(tune, repeats);
        double gain = PEAK * Math.max(0, Math.min(100, percent)) / 100.0;
        short[] pcm = new short[shape.length];
        for (int i = 0; i < shape.length; i++) pcm[i] = (short) Math.round(shape[i] * gain);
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

    /** Pure tones with their octave: {ratio, level, extra decay per second}. */
    private static double[][] withOctave(double octave) {
        return new double[][] {{1, 1, 0}, {2, octave, 0}};
    }

    /** A bell's partials, the hum below and the minor third above among them; the higher ones die away sooner. */
    private static final double[][] BELL = {{0.5, 0.35, 0}, {1, 1, 0}, {1.19, 0.45, 0.6}, {1.5, 0.3, 0.9}, {2, 0.35, 1.2}, {2.5, 0.15, 1.8}, {3, 0.1, 2.4}};
    /** A marimba bar: the tone, and the bright fourth partial that is gone almost at once. */
    private static final double[][] WOOD = {{1, 1, 0}, {3.93, 0.35, 9}, {9.2, 0.08, 18}};

    /** A clapper's strike on a bell: the tone and its metallic partials, the higher ones shorter. */
    private static final double[][] STRIKE = {{1, 1, 0}, {2, 0.5, 10}, {2.76, 0.35, 15}, {3.5, 0.2, 20}};
    /** A music box tine: the tone and a high, quickly fading overtone. */
    private static final double[][] MUSIC_BOX = {{1, 1, 0}, {5.4, 0.25, 6}, {2, 0.15, 1}};
    /** A vibraphone bar: a mellow tone, its fourth partial briefly. */
    private static final double[][] VIBES = {{1, 1, 0}, {4, 0.12, 5}, {10, 0.03, 12}};
    /** A tapped glass: pure, with an inharmonic ring above. */
    private static final double[][] GLASS = {{1, 1, 0}, {2.32, 0.18, 1.5}, {4.25, 0.06, 3}};
    /** A soft flute-like tone, as a cuckoo clock's pipes. */
    private static final double[][] FLUTE = {{1, 1, 0}, {2, 0.12, 0}, {3, 0.05, 0}};
    /** A knuckle on a wooden door: a low thud with a woody crack that dies at once. */
    private static final double[][] KNUCKLE = {{1, 1, 0}, {2.3, 0.6, 15}, {3.9, 0.4, 30}, {7.1, 0.25, 60}};

    /** One round of the tune, peak 1.0. */
    static double[] synthesize(String tune) {
        switch (tune) {
            // Low, nearly pure tones with a soft start and a slow fade, after the examples in #40; a little of the
            // octave above, so small tablet speakers still play them.
            case "Soft two-tone": return notes(new double[][] {{349.23, 0.0}, {293.66, 1.0}}, 4.2, 0.12, 0.9, withOctave(0.2));  // F4, D4
            case "Soft melody": return notes(new double[][] {{261.63, 0.0}, {329.63, 0.6}, {392.00, 1.2}, {329.63, 1.8}}, 4.2, 0.12, 1.0, withOctave(0.2));  // C4 E4 G4 E4
            case "Single tone": return notes(new double[][] {{392.00, 0.0}}, 3.5, 0.03, 0.9, withOctave(0.2));  // G4
            case "Three-tone": return notes(new double[][] {{392.00, 0.0}, {493.88, 0.45}, {587.33, 0.9}}, 3.0, 0.008, 1.4, withOctave(0.3));  // G4 B4 D5
            case "Westminster": return notes(new double[][] {{659.25, 0.0}, {523.25, 0.5}, {587.33, 1.0}, {392.00, 1.5},
                {392.00, 2.3}, {587.33, 2.8}, {659.25, 3.3}, {523.25, 3.8}}, 6.0, 0.005, 1.2, withOctave(0.3));  // E5 C5 D5 G4, G4 D5 E5 C5
            case "Bell": return notes(new double[][] {{440.00, 0.0}}, 4.0, 0.003, 0.8, BELL);  // A4
            case "Marimba": return notes(new double[][] {{523.25, 0.0}, {659.25, 0.18}, {783.99, 0.36}, {1046.50, 0.54}}, 2.0, 0.002, 3.5, WOOD);  // C5 E5 G5 C6
            case "Wind chimes": return notes(windChimes(), 4.0, 0.002, 1.3, BELL);
            case "Music box": return notes(new double[][] {{783.99, 0.0}, {1046.50, 0.25}, {1318.51, 0.5}, {1174.66, 0.75}, {1046.50, 1.0}, {1318.51, 1.5}},
                3.0, 0.002, 2.2, MUSIC_BOX);  // G5 C6 E6 D6 C6, E6
            case "Vibraphone": return tremolo(notes(new double[][] {{523.25, 0.0}, {659.25, 0.0}, {392.00, 0.8}, {493.88, 0.8}},
                3.4, 0.004, 0.9, VIBES), 5.5, 0.35);  // C5 and E5, then G4 and B4
            case "Harp": return plucks(new double[] {261.63, 329.63, 392.00, 523.25, 659.25, 783.99}, 0.09, 3.0);  // C4 to G5, upward
            case "Glass": return notes(new double[][] {{987.77, 0.0}, {1318.51, 0.35}}, 3.0, 0.002, 0.9, GLASS);  // B5, E6
            case "Cuckoo": return notes(new double[][] {{523.25, 0.0}, {440.00, 0.28}, {523.25, 0.9}, {440.00, 1.18}},
                2.2, 0.025, 4.0, FLUTE);  // C5 A4, twice
            case "Knock": return notes(new double[][] {{150, 0.0}, {150, 0.24}, {150, 0.48}}, 1.2, 0.001, 22, KNUCKLE);
            case "Electric bell": return classicBell(880.00, 1.9, 1.5, 18);  // A5
            case "Soft swell": return notes(new double[][] {{261.63, 0.0}, {329.63, 0.0}, {392.00, 0.0}, {493.88, 0.0}}, 4.5, 1.2, 0.7, withOctave(0.1));  // Cmaj7
            case "Tubular bells": return notes(new double[][] {{440.00, 0.0}, {349.23, 0.8}, {293.66, 1.6}}, 4.4, 0.003, 0.6, BELL);  // A4 F4 D4
            // New Year. Auld Lang Syne (1788, public domain): "Should auld acquaintance be forgot, and never brought to mind".
            case "Auld Lang Syne": return notes(new double[][] {{523.25, 0.0}, {698.46, 0.32}, {698.46, 0.80}, {698.46, 0.96}, {880.00, 1.28},
                {783.99, 1.60}, {698.46, 2.08}, {783.99, 2.24}, {880.00, 2.56}, {698.46, 2.88}, {698.46, 3.36}, {880.00, 3.52},
                {1046.50, 3.84}, {1174.66, 4.16}}, 5.8, 0.003, 1.6, BELL);  // C5, F5 F5 F5 A5, G5 F5 G5 A5, F5 F5 A5 C6, D6
            case "Countdown": return countdown();
            case "Champagne": return champagne();
            default: return notes(new double[][] {{659.25, 0.0}, {523.25, 0.55}}, 1.8, 0.005, 3.2, withOctave(0.35));  // E5 "ding", C5 "dong"
        }
    }

    /** pcm with its loudness swinging rate times a second by depth, as a vibraphone's motor does. */
    private static double[] tremolo(double[] pcm, double rate, double depth) {
        for (int i = 0; i < pcm.length; i++) pcm[i] *= 1 - depth * (0.5 + 0.5 * Math.sin(2 * Math.PI * rate * i / RATE));
        return peakOne(pcm);
    }

    /**
     * An electric bell: only the clapper's strikes, rate times a second for seconds and a little unevenly, as a real
     * one does, each a short metallic hit at the bell's pitch.
     */
    private static double[] classicBell(double frequency, double length, double seconds, double rate) {
        java.util.Random random = new java.util.Random(40);
        int strikes = (int) (seconds * rate);
        double[][] hits = new double[strikes][];
        for (int k = 0; k < strikes; k++) hits[k] = new double[] {frequency, k / rate + (random.nextDouble() - 0.5) * 0.006};
        return notes(hits, length, 0.003, 22, STRIKE);
    }

    /** pcm times gain, as a layer under the next notes. */
    private static double[] scaled(double[] pcm, double gain) {
        for (int i = 0; i < pcm.length; i++) pcm[i] *= gain;
        return pcm;
    }

    /** Three beeps, "3, 2, 1", then a bright C major chord with a little sparkle above it. */
    private static double[] countdown() {
        double length = 3.6;
        double[] beeps = scaled(notes(new double[][] {{880.00, 0.0}, {880.00, 0.6}, {880.00, 1.2}}, length, 0.005, 10, FLUTE), 2.5);
        double[] chord = scaled(notes(new double[][] {{523.25, 1.8}, {659.25, 1.8}, {783.99, 1.8}, {1046.50, 1.8}}, length, 0.004, 1.2, withOctave(0.3), beeps), 1.6);
        return notes(new double[][] {{1046.50, 1.95}, {1318.51, 2.1}, {1567.98, 2.25}, {1318.51, 2.45}}, length, 0.002, 3, GLASS, chord);  // C6 E6 G6 E6
    }

    /**
     * A cork's soft pop, the fizz of champagne with its tiny crackles, then two glasses clinking, the same every ring.
     * The pop is a falling tone more than a bang, so it does not startle.
     */
    private static double[] champagne() {
        double length = 3.2;
        double[] pcm = new double[(int) (RATE * length) - RATE / 5];
        java.util.Random random = new java.util.Random(40);
        double phase = 0, smooth = 0, previous = 0, crackle = 0;
        for (int i = 0; i < pcm.length; i++) {
            double t = i / (double) RATE;
            double noise = random.nextDouble() * 2 - 1;
            if (t >= 0.05 && t < 0.25) {  // the pop: a tone falling from 400 to 150 Hz, and a puff of air
                double u = t - 0.05;
                phase += 2 * Math.PI * (150 + 250 * Math.exp(-u / 0.012)) / RATE;
                smooth += (noise - smooth) * 0.15;
                pcm[i] += Math.min(1, u / 0.002) * (Math.exp(-u * 40) * Math.sin(phase) + 0.5 * Math.exp(-u * 90) * smooth);
            }
            if (t >= 0.15) {  // the fizz: a soft hiss with tiny crackles, fading
                double u = t - 0.15, level = 0.07 * Math.exp(-u * 0.9) * Math.min(1, u / 0.15);
                if (random.nextDouble() < 0.0006) crackle = level * 2.5;
                crackle *= 0.97;
                pcm[i] += level * (noise - previous) * 0.5 + crackle * (random.nextDouble() * 2 - 1);
            }
            previous = noise;
        }
        return notes(new double[][] {{1318.51, 1.3}, {1396.91, 1.45}}, length, 0.001, 2.5, GLASS, scaled(pcm, 0.8));  // E6, F6
    }

    /** Plucked strings, one after the other every step seconds (Karplus-Strong), the same every ring. */
    private static double[] plucks(double[] frequencies, double step, double length) {
        double[] pcm = new double[(int) (RATE * length) - RATE / 5];  // notes() adds the last 0.2 s back as its fade
        java.util.Random random = new java.util.Random(40);
        for (int n = 0; n < frequencies.length; n++) {
            double[] string = new double[(int) Math.round(RATE / frequencies[n])];
            for (int k = 0; k < string.length; k++) string[k] = random.nextDouble() * 2 - 1;
            // Softened first, as a finger plucks rather than a pick: a raw noise burst clicks.
            for (int pass = 0; pass < 4; pass++) {
                double[] soft = new double[string.length];
                for (int k = 0; k < string.length; k++) {
                    soft[k] = 0.25 * string[(k + string.length - 1) % string.length] + 0.5 * string[k] + 0.25 * string[(k + 1) % string.length];
                }
                string = soft;
            }
            int start = (int) (n * step * RATE);
            for (int i = start, k = 0; i < pcm.length; i++, k = (k + 1) % string.length) {
                pcm[i] += string[k];
                string[k] = 0.996 * 0.5 * (string[k] + string[(k + 1) % string.length]);
            }
        }
        return notes(new double[0][], length, 1, 0, withOctave(0), pcm);
    }

    /** A few high notes of a pentatonic scale at uneven times, the same every ring. */
    private static double[][] windChimes() {
        double[] scale = {1046.50, 1174.66, 1318.51, 1567.98, 1760.00};  // C6 D6 E6 G6 A6
        java.util.Random random = new java.util.Random(40);
        double[][] notes = new double[7][];
        double at = 0;
        for (int n = 0; n < notes.length; n++) {
            notes[n] = new double[] {scale[random.nextInt(scale.length)], at};
            at += 0.2 + random.nextDouble() * 0.3;
        }
        return notes;
    }

    /**
     * Notes of {frequency, start}, each made of partials {ratio, level, extra decay}, rising over attack seconds and
     * fading at decay per second.
     */
    private static double[] notes(double[][] notes, double length, double attack, double decay, double[][] partials) {
        return notes(notes, length, attack, decay, partials, new double[0]);
    }

    /** As above, on top of base: sound made otherwise, such as plucked strings. */
    private static double[] notes(double[][] notes, double length, double attack, double decay, double[][] partials, double[] base) {
        double[] pcm = java.util.Arrays.copyOf(base, (int) (RATE * length));
        for (double[] note : notes) {
            int start = (int) (note[1] * RATE);
            for (int i = start; i < pcm.length; i++) {
                double t = (i - start) / (double) RATE;
                double rise = Math.min(1, t / attack), value = 0;
                for (double[] partial : partials) {
                    value += partial[1] * Math.exp(-(decay + partial[2]) * t) * Math.sin(2 * Math.PI * note[0] * partial[0] * t);
                }
                pcm[i] += rise * value;
            }
        }
        int fade = RATE / 5;  // the last 0.2 s down to silence: no click where the round ends
        for (int i = 0; i < fade; i++) pcm[pcm.length - 1 - i] *= i / (double) fade;
        return peakOne(pcm);
    }

    /** pcm scaled to peak 1.0, so every tune is as loud at the same Chime volume. */
    private static double[] peakOne(double[] pcm) {
        double peak = 0;
        for (double v : pcm) peak = Math.max(peak, Math.abs(v));
        for (int i = 0; i < pcm.length; i++) pcm[i] /= peak;
        return pcm;
    }
}
