package com.aimusic.backend.validation;

import com.aimusic.backend.dto.ChordDiagnostic;

public final class InvalidChordException extends IllegalArgumentException {
    private final ChordDiagnostic diagnostic;

    InvalidChordException(ChordDiagnostic diagnostic) {
        super(diagnostic.code().name());
        this.diagnostic = diagnostic;
    }

    public ChordDiagnostic diagnostic() {
        return diagnostic;
    }
}
