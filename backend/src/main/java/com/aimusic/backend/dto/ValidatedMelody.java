package com.aimusic.backend.dto;

import java.util.List;

public record ValidatedMelody(Melody melody, List<MelodyDiagnostic> warnings) {
    public ValidatedMelody {
        warnings = List.copyOf(warnings);
    }
}
