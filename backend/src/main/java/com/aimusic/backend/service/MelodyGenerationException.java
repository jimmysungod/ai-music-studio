package com.aimusic.backend.service;

public final class MelodyGenerationException extends RuntimeException {
    public enum Reason {
        TIMEOUT, UPSTREAM_FAILURE, INVALID_RESPONSE, TRUNCATED
    }

    private final Reason reason;

    MelodyGenerationException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
