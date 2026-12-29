package com.aimusic.backend.music;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/** A single voice in written order. Drafts may be empty, short or overfull. */
public record Measure(TimeSignature meter, List<MusicalEvent> events) {
    public Measure {
        Objects.requireNonNull(meter, "meter");
        events = List.copyOf(events);
    }

    public enum Status {
        COMPLETE, MEASURE_UNDERFULL, MEASURE_OVERFLOW
    }

    /**
     * Empty total means zero elapsed time. Difference is the absolute shortfall
     * or excess, absent for a complete measure. Event numbers start at one.
     */
    public record Validation(Status status, NoteDuration capacity, Optional<NoteDuration> totalDuration,
                             Optional<NoteDuration> difference, OptionalInt firstOverflowEvent) {}

    public Validation validate() {
        var capacity = meter.capacity();
        if (events.isEmpty()) {
            return new Validation(Status.MEASURE_UNDERFULL, capacity, Optional.empty(),
                    Optional.of(capacity), OptionalInt.empty());
        }

        var total = events.getFirst().duration();
        var overflow = total.compareTo(capacity) > 0 ? OptionalInt.of(1) : OptionalInt.empty();
        for (int i = 1; i < events.size(); i++) {
            total = total.add(events.get(i).duration());
            if (overflow.isEmpty() && total.compareTo(capacity) > 0) {
                overflow = OptionalInt.of(i + 1);
            }
        }

        int comparison = total.compareTo(capacity);
        if (comparison == 0) {
            return new Validation(Status.COMPLETE, capacity, Optional.of(total), Optional.empty(), overflow);
        }
        var status = comparison < 0 ? Status.MEASURE_UNDERFULL : Status.MEASURE_OVERFLOW;
        return new Validation(status, capacity, Optional.of(total), Optional.of(difference(total, capacity)), overflow);
    }

    private static NoteDuration difference(NoteDuration left, NoteDuration right) {
        var scaledLeft = left.numerator().multiply(right.denominator());
        var scaledRight = right.numerator().multiply(left.denominator());
        return new NoteDuration(scaledLeft.subtract(scaledRight).abs(),
                left.denominator().multiply(right.denominator()));
    }
}
