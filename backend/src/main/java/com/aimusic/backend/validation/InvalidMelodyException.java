package com.aimusic.backend.validation;

import com.aimusic.backend.dto.MelodyDiagnostic;

public final class InvalidMelodyException extends IllegalArgumentException {
    private final MelodyDiagnostic diagnostic;

    InvalidMelodyException(MelodyDiagnostic diagnostic) {
        super(diagnostic.code().name());
        this.diagnostic = diagnostic;
    }

    InvalidMelodyException(MelodyDiagnostic.Code code, String path) {
        this(new MelodyDiagnostic(code, path));
    }

    public MelodyDiagnostic diagnostic() {
        return diagnostic;
    }
}
