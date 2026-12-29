package com.aimusic.backend.validation;

import com.aimusic.backend.music.TimeSignature;
import java.util.Map;
import java.util.Set;

public final class MelodyMeter {
    private static final Map<TimeSignature, Set<Integer>> ACCENTS = Map.of(
            new TimeSignature(2, 4), Set.of(0),
            new TimeSignature(3, 4), Set.of(0),
            new TimeSignature(4, 4), Set.of(0, 8),
            new TimeSignature(5, 4), Set.of(0, 12),
            new TimeSignature(6, 8), Set.of(0, 6),
            new TimeSignature(7, 8), Set.of(0, 4, 8),
            new TimeSignature(9, 8), Set.of(0, 6, 12),
            new TimeSignature(12, 8), Set.of(0, 6, 12, 18));

    private MelodyMeter() {}

    static boolean supported(TimeSignature meter) {
        return ACCENTS.containsKey(meter);
    }

    public static boolean accented(TimeSignature meter, int step) {
        return ACCENTS.get(meter).contains(step);
    }
}
