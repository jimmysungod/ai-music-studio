package com.aimusic.backend.validation;

public final class InvalidLyricsException extends RuntimeException {
    public enum Reason {
        INVALID_JSON, INVALID_SCHEMA, BLANK_TEXT, INVALID_ORDER, CHORUS_MISMATCH
    }

    private final Reason reason;

    InvalidLyricsException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
