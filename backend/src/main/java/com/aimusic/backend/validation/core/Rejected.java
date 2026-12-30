package com.aimusic.backend.validation.core;

import java.util.Objects;

public record Rejected<T>(Diagnostic error) implements ValidationResult<T> {
    public Rejected {
        if (Objects.requireNonNull(error).severity() != Severity.ERROR) {
            throw new IllegalArgumentException("Rejected results require an error");
        }
    }
}
