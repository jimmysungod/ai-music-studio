package com.aimusic.backend.validation.core;

import java.util.Optional;

/** Count and capacity checks for schema-validated progressions and melodies. */
public final class MeasureRules {
    private final Location measures;

    public MeasureRules(Document document) {
        if (document == Document.REQUEST) {
            throw new IllegalArgumentException("Validate the source draft before embedding its diagnostics");
        }
        measures = new Location(document, "/measures");
    }

    public Optional<Diagnostic> checkCount(int expected, int actual) {
        if (expected < 1 || actual < 0) throw new IllegalArgumentException("Invalid measure count");
        return expected == actual ? Optional.empty()
                : mismatch(Code.MEASURE_COUNT_MISMATCH, measures, expected, actual);
    }

    public Capacity startMeasure(int index, int capacity) {
        return new Capacity(measures.index(index), capacity);
    }

    private static Optional<Diagnostic> mismatch(Code code, Location at, long expected, long actual) {
        var comparison = new Comparison(code.comparisonUnit(at.document()).orElseThrow(), expected, actual);
        return Optional.of(new Diagnostic(code, at, Optional.empty(), Optional.of(comparison), Optional.empty()));
    }

    /** One instance per measure. Keep the first overflow even if the caller continues. */
    public static final class Capacity {
        private final Location items;
        private final String durationField;
        private final int expected;
        private long total;
        private int nextIndex;
        private Optional<Diagnostic> overflow = Optional.empty();

        private Capacity(Location measure, int expected) {
            if (expected < 1) throw new IllegalArgumentException("Capacity must be positive");
            boolean melody = measure.document() == Document.MELODY;
            items = measure.child(melody ? "events" : "chords");
            durationField = melody ? "steps" : "units";
            this.expected = expected;
        }

        public Optional<Diagnostic> add(int duration) {
            if (overflow.isPresent()) return overflow;
            if (duration < 1) throw new IllegalArgumentException("Duration must be positive");
            total += duration;
            if (total > expected) {
                overflow = mismatch(Code.MEASURE_OVERFLOW, items.index(nextIndex).child(durationField), expected, total);
            } else {
                nextIndex++;
            }
            return overflow;
        }

        public Optional<Diagnostic> finish() {
            return total < expected ? mismatch(Code.MEASURE_UNDERFULL, items, expected, total) : overflow;
        }
    }
}
