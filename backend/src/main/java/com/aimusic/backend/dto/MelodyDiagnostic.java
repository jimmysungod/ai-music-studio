package com.aimusic.backend.dto;

public record MelodyDiagnostic(Code code, String path, Long expected, Long actual, String chordPath) {
    public enum Code {
        INVALID_JSON, INVALID_SCHEMA, INVALID_METER, UNSUPPORTED_METER, INVALID_BASS,
        INVALID_RANGE, INVALID_PITCH, PITCH_OUT_OF_RANGE, MEASURE_COUNT_MISMATCH,
        MEASURE_UNDERFULL, MEASURE_OVERFLOW, EMPTY_MELODY,
        OUT_OF_KEY, ACCENT_NON_CHORD, HELD_NON_CHORD
    }

    public MelodyDiagnostic(Code code, String path) {
        this(code, path, null, null, null);
    }
}
