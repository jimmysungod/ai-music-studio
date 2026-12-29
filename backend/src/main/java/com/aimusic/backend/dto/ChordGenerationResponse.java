package com.aimusic.backend.dto;

import java.util.List;

public record ChordGenerationResponse(String model, String schemaVersion,
                                      ChordProgression progression, List<ChordDiagnostic> warnings) {
    public ChordGenerationResponse {
        warnings = List.copyOf(warnings);
    }
}
