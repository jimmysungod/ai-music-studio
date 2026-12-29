package com.aimusic.backend.music;

/** Preserves the written meter even when different meters have equal capacity. */
public record TimeSignature(int numerator, int denominator) {
    public TimeSignature {
        if (numerator <= 0) {
            throw new IllegalArgumentException("Time signature numerator must be positive");
        }
        if (denominator <= 0 || Integer.bitCount(denominator) != 1) {
            throw new IllegalArgumentException("Time signature denominator must be a positive power of two");
        }
    }

    public NoteDuration capacity() {
        return NoteDuration.of(numerator, denominator);
    }
}
