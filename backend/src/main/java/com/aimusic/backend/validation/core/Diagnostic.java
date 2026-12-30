package com.aimusic.backend.validation.core;

import com.aimusic.backend.music.Pitch;

import java.util.Objects;
import java.util.Optional;

public record Diagnostic(Code code, Location at, Optional<Location> related,
                         Optional<Comparison> comparison, Optional<Pitch> suggestion) {
    public Diagnostic {
        Objects.requireNonNull(code);
        Objects.requireNonNull(at);
        Objects.requireNonNull(related);
        Objects.requireNonNull(comparison);
        Objects.requireNonNull(suggestion);
        if (!comparison.map(Comparison::unit).equals(code.comparisonUnit(at.document()))) {
            throw new IllegalArgumentException("Missing or unexpected comparison unit");
        }
        if (comparison.isPresent()) {
            var values = comparison.get();
            if ((code == Code.MEASURE_OVERFLOW && values.actual() < values.expected()) ||
                    (code == Code.MEASURE_UNDERFULL && values.actual() > values.expected())) {
                throw new IllegalArgumentException("Inconsistent capacity diagnostic");
            }
        }
        boolean harmony = code == Code.ACCENT_NON_CHORD || code == Code.HELD_NON_CHORD;
        if (harmony != related.isPresent() || (harmony && (at.document() != Document.MELODY ||
                related.orElseThrow().document() != Document.REQUEST))) {
            throw new IllegalArgumentException("Harmony warnings require a related request location");
        }
        if (suggestion.isPresent() != (code == Code.ENHARMONIC_SPELLING) ||
                (suggestion.isPresent() && at.document() != Document.MELODY)) {
            throw new IllegalArgumentException("Only melody spelling advice carries a suggested pitch");
        }
    }

    public Diagnostic(Code code, Location at) {
        this(code, at, Optional.empty(), Optional.empty(), Optional.empty());
    }

    public Severity severity() {
        return code.severity();
    }
}
