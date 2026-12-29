package com.aimusic.backend.dto;

public record ChordApiError(String code, String path, Long expected, Long actual) {
    public static ChordApiError from(ChordDiagnostic diagnostic) {
        return new ChordApiError(diagnostic.code().name(), diagnostic.path(),
                diagnostic.expected(), diagnostic.actual());
    }
}
