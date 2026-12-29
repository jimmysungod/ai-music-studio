package com.aimusic.backend.dto;

public record MelodyApiError(String code, String path, Long expected, Long actual) {
    public static MelodyApiError from(MelodyDiagnostic diagnostic) {
        return new MelodyApiError(diagnostic.code().name(), diagnostic.path(),
                diagnostic.expected(), diagnostic.actual());
    }
}
