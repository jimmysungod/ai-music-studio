package com.aimusic.backend.validation.core;

import java.util.Optional;

public enum Code {
    INVALID_JSON, INVALID_SCHEMA, INVALID_METER, UNSUPPORTED_METER, INVALID_BASS,
    INVALID_RANGE, INVALID_PITCH, PITCH_OUT_OF_RANGE, MEASURE_COUNT_MISMATCH,
    MEASURE_UNDERFULL, MEASURE_OVERFLOW, EMPTY_MELODY,
    OUT_OF_KEY, ACCENT_NON_CHORD, HELD_NON_CHORD, ENHARMONIC_SPELLING;

    public Severity severity() {
        return switch (this) {
            case OUT_OF_KEY, ACCENT_NON_CHORD, HELD_NON_CHORD -> Severity.WARNING;
            case ENHARMONIC_SPELLING -> Severity.SUGGESTION;
            case INVALID_JSON, INVALID_SCHEMA, INVALID_METER, UNSUPPORTED_METER, INVALID_BASS,
                 INVALID_RANGE, INVALID_PITCH, PITCH_OUT_OF_RANGE, MEASURE_COUNT_MISMATCH,
                 MEASURE_UNDERFULL, MEASURE_OVERFLOW, EMPTY_MELODY -> Severity.ERROR;
        };
    }

    public Optional<Unit> comparisonUnit(Document document) {
        return switch (this) {
            case MEASURE_COUNT_MISMATCH -> Optional.of(Unit.MEASURES);
            case PITCH_OUT_OF_RANGE -> Optional.of(Unit.MIDI);
            // Capacity failures inside a v1 request refer to the embedded progression.
            case MEASURE_OVERFLOW, MEASURE_UNDERFULL -> Optional.of(
                    document == Document.MELODY ? Unit.SIXTEENTH_STEPS : Unit.CHORD_UNITS);
            default -> Optional.empty();
        };
    }
}
