package com.aimusic.backend.abc;

public final class AbcConversionException extends IllegalArgumentException {
    public enum Code {
        MISSING_INPUT, UNSUPPORTED_KEY_SIGNATURE, TIMELINE_MISMATCH
    }

    private final Code code;
    private final String path;

    AbcConversionException(Code code, String path) {
        super(code.name());
        this.code = code;
        this.path = path;
    }

    public Code code() {
        return code;
    }

    public String path() {
        return path;
    }

    static void requireInput(Object value, String path) {
        if (value == null) throw new AbcConversionException(Code.MISSING_INPUT, path);
    }
}
