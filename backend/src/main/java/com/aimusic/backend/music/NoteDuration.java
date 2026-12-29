package com.aimusic.backend.music;

import java.math.BigInteger;
import java.util.Objects;

/** A positive, reduced fraction of a whole note, independent of tempo and meter. */
public record NoteDuration(BigInteger numerator, BigInteger denominator) implements Comparable<NoteDuration> {
    public static final NoteDuration WHOLE = of(1, 1);
    public static final NoteDuration HALF = of(1, 2);
    public static final NoteDuration QUARTER = of(1, 4);
    public static final NoteDuration EIGHTH = of(1, 8);
    public static final NoteDuration SIXTEENTH = of(1, 16);

    public NoteDuration {
        Objects.requireNonNull(numerator, "numerator");
        Objects.requireNonNull(denominator, "denominator");
        if (numerator.signum() <= 0 || denominator.signum() <= 0) {
            throw new IllegalArgumentException("Duration numerator and denominator must both be positive");
        }
        BigInteger divisor = numerator.gcd(denominator);
        numerator = numerator.divide(divisor);
        denominator = denominator.divide(divisor);
    }

    public static NoteDuration of(long numerator, long denominator) {
        return new NoteDuration(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator));
    }

    public NoteDuration add(NoteDuration other) {
        Objects.requireNonNull(other, "other");
        BigInteger sum = numerator.multiply(other.denominator).add(other.numerator.multiply(denominator));
        return new NoteDuration(sum, denominator.multiply(other.denominator));
    }

    @Override
    public int compareTo(NoteDuration other) {
        Objects.requireNonNull(other, "other");
        return numerator.multiply(other.denominator).compareTo(other.numerator.multiply(denominator));
    }

    /** Adds half of the current duration. */
    public NoteDuration dotted() {
        return new NoteDuration(numerator.multiply(BigInteger.valueOf(3)), denominator.multiply(BigInteger.TWO));
    }

    /** Duration of one note in a three-in-the-time-of-two triplet. */
    public NoteDuration triplet() {
        return new NoteDuration(numerator.multiply(BigInteger.TWO), denominator.multiply(BigInteger.valueOf(3)));
    }

    @Override
    public String toString() {
        return numerator + "/" + denominator;
    }
}
