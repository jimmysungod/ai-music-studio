package com.aimusic.backend.dto;

import java.util.List;

public record MelodyGenerationResponse(String model, String schemaVersion, Melody melody,
                                       List<MelodyDiagnostic> warnings) {
    public MelodyGenerationResponse {
        warnings = List.copyOf(warnings);
    }
}
