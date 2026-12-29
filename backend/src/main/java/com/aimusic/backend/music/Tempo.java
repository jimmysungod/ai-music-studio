package com.aimusic.backend.music;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.Objects;

/** Constant tempo measured in quarter notes per minute, independent of meter. */
public record Tempo(int quarterNotesPerMinute) {
    private static final BigInteger SECONDS_PER_MINUTE_TIMES_QUARTERS_PER_WHOLE =
            BigInteger.valueOf(60L * 4);

    public Tempo {
        if (quarterNotesPerMinute <= 0) {
            throw new IllegalArgumentException("Quarter notes per minute must be positive");
        }
    }

    /** Round only the final quotient to DECIMAL128 precision. */
    public BigDecimal secondsFor(NoteDuration duration) {
        Objects.requireNonNull(duration, "duration");
        var numerator = duration.numerator().multiply(SECONDS_PER_MINUTE_TIMES_QUARTERS_PER_WHOLE);
        var denominator = duration.denominator().multiply(BigInteger.valueOf(quarterNotesPerMinute));
        return new BigDecimal(numerator).divide(new BigDecimal(denominator), MathContext.DECIMAL128);
    }

    public BigDecimal eventSeconds(MusicalEvent event) {
        return secondsFor(Objects.requireNonNull(event, "event").duration());
    }

    public BigDecimal capacitySeconds(TimeSignature meter) {
        return secondsFor(Objects.requireNonNull(meter, "meter").capacity());
    }

    /** Includes rests and overflow, without padding incomplete measures. */
    public BigDecimal elapsedSeconds(Measure measure) {
        return Objects.requireNonNull(measure, "measure").validate().totalDuration()
                .map(this::secondsFor).orElse(BigDecimal.ZERO);
    }
}
