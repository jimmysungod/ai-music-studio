package com.aimusic.backend.validation.core;

import java.util.Objects;
import java.util.regex.Pattern;

public record Location(Document document, String pointer) {
    private static final Pattern BAD_ESCAPE = Pattern.compile("~(?![01])");

    public Location {
        Objects.requireNonNull(document);
        Objects.requireNonNull(pointer);
        if ((!pointer.isEmpty() && !pointer.startsWith("/")) || BAD_ESCAPE.matcher(pointer).find()) {
            throw new IllegalArgumentException("Invalid JSON Pointer");
        }
    }

    public Location child(String token) {
        return new Location(document, pointer + "/" + escape(token));
    }

    public Location index(int index) {
        if (index < 0) throw new IllegalArgumentException("Negative index");
        return child(Integer.toString(index));
    }

    public static String escape(String token) {
        return token.replace("~", "~0").replace("/", "~1");
    }
}
