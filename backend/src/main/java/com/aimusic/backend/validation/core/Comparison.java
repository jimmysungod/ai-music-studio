package com.aimusic.backend.validation.core;

import java.util.Objects;

public record Comparison(Unit unit, long expected, long actual) {
    public Comparison {
        Objects.requireNonNull(unit);
        if (expected < 0 || actual < 0 || expected == actual ||
                (unit == Unit.MIDI && (expected > 127 || actual > 127))) {
            throw new IllegalArgumentException("Expected distinct values in the unit's domain");
        }
    }
}
