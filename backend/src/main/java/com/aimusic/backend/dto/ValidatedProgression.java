package com.aimusic.backend.dto;

import java.util.List;

public record ValidatedProgression(ChordProgression progression, List<ChordDiagnostic> warnings) {
    public ValidatedProgression {
        warnings = List.copyOf(warnings);
    }
}
