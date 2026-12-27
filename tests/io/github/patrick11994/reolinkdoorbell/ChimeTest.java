// SPDX-License-Identifier: Apache-2.0
package io.github.patrick11994.reolinkdoorbell;

/** The chime tunes (#40): each one a full round at peak 1.0 that ends in silence, and how long the first round lasts. */
public final class ChimeTest {
    public static void main(String[] args) {
        check(Chime.tune("Soft melody"), "Soft melody");
        check(Chime.tune(""), "Ding-dong");
        check(Chime.tune("Big Ben"), "Ding-dong");
        // The ding-dong lasts as before: 1.8 s and the silence after it.
        check(Chime.millis("Ding-dong"), 2_300L);
        check(Chime.millis("Soft two-tone"), 4_700L);
        for (String tune : Chime.TUNES) {
            double[] pcm = Chime.synthesize(tune);
            double peak = 0;
            for (double v : pcm) peak = Math.max(peak, Math.abs(v));
            if (Math.abs(peak - 1) > 1e-9) throw new AssertionError(tune + " peaks at " + peak);
            if (Math.abs(pcm[pcm.length - 1]) > 1e-9) throw new AssertionError(tune + " does not end in silence");
            // No clicks: the loudest tone, 1760 Hz, moves at most 2 * pi * 1760 / 24000 = 0.46 between samples.
            for (int i = 1; i < pcm.length; i++) {
                if (Math.abs(pcm[i] - pcm[i - 1]) > 0.6) throw new AssertionError(tune + " jumps at " + i / 24000.0 + " s");
            }
        }
        // Repeats follow on: a second round starts before the first one's slow fade is over, and the whole ends in silence.
        double[] once = Chime.rounds("Soft two-tone", 1), twice = Chime.rounds("Soft two-tone", 2);
        check(twice.length - once.length, (int) (3.4 * 24000));
        for (double[] pcm : new double[][] {twice, Chime.rounds("Soft melody", 3), Chime.rounds("Ding-dong", 3)}) {
            double peak = 0;
            for (double v : pcm) peak = Math.max(peak, Math.abs(v));
            if (peak > 1 + 1e-9) throw new AssertionError("a repeated chime peaks at " + peak);
            if (Math.abs(pcm[pcm.length - 1]) > 1e-9) throw new AssertionError("a repeated chime does not end in silence");
        }
        System.out.println("ChimeTest passed");
    }

    private static void check(Object actual, Object expected) {
        if (!expected.equals(actual)) throw new AssertionError("expected " + expected + " but got " + actual);
    }
}
