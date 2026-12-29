package com.aimusic.backend.dto;

public record ChordDiagnostic(Code code, String path, Long expected, Long actual) {
    public enum Code {
        INVALID_JSON, INVALID_SCHEMA, INVALID_METER, MEASURE_COUNT_MISMATCH,
        INVALID_BASS, MEASURE_OVERFLOW, MEASURE_UNDERFULL, OUT_OF_KEY
    }

    public ChordDiagnostic(Code code, String path) {
        this(code, path, null, null);
    }
}
