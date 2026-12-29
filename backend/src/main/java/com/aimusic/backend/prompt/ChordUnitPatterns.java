package com.aimusic.backend.prompt;

import com.aimusic.backend.music.TimeSignature;

import java.util.ArrayList;
import java.util.List;

final class ChordUnitPatterns {
    private static final int MAX_EXPLICIT_UNITS = 16;

    private ChordUnitPatterns() {}

    static List<List<Integer>> examples(TimeSignature meter) {
        int units = meter.numerator();
        var patterns = new ArrayList<List<Integer>>();
        patterns.add(List.of(units));
        if (units <= MAX_EXPLICIT_UNITS) {
            for (int first = 1; first < units; first++) {
                patterns.add(List.of(first, units - first));
            }
        } else {
            // Bound prompt size even for Integer.MAX_VALUE. Validation still accepts all legal splits.
            int half = units / 2;
            patterns.add(List.of(half, units - half));
            patterns.add(List.of(units - 1, 1));
            patterns.add(List.of(1, units - 1));
        }
        return List.copyOf(patterns);
    }
}
