package com.aimusic.backend.validation;

import com.aimusic.backend.dto.AbcScoreError;

public final class InvalidAbcScoreException extends IllegalArgumentException {
    private final AbcScoreError error;

    InvalidAbcScoreException(String code, String path) {
        this(new AbcScoreError(code, path));
    }

    private InvalidAbcScoreException(AbcScoreError error) {
        super(error.code());
        this.error = error;
    }

    public static InvalidAbcScoreException from(String source, InvalidMelodyException failure) {
        var d = failure.diagnostic();
        return new InvalidAbcScoreException(new AbcScoreError(d.code().name(), source + d.path(),
                d.expected(), d.actual()));
    }

    public AbcScoreError error() {
        return error;
    }
}
