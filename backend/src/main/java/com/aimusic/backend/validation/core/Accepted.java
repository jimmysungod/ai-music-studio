package com.aimusic.backend.validation.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** The value must already be an immutable snapshot. */
public record Accepted<T>(T value, List<Diagnostic> notices) implements ValidationResult<T> {
    private record Key(Code code, Location at, Optional<Location> related) {}

    public Accepted {
        Objects.requireNonNull(value);
        var unique = new LinkedHashMap<Key, Diagnostic>();
        for (var notice : notices) {
            if (notice.severity() == Severity.ERROR) {
                throw new IllegalArgumentException("Accepted results cannot contain errors");
            }
            unique.putIfAbsent(new Key(notice.code(), notice.at(), notice.related()), notice);
        }
        notices = List.copyOf(unique.values());
    }
}
