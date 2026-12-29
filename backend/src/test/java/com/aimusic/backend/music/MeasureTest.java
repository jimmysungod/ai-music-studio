package com.aimusic.backend.music;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Stream;

import static com.aimusic.backend.music.Measure.Status.*;
import static com.aimusic.backend.music.NoteDuration.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class MeasureTest {
    private static final TimeSignature FOUR_FOUR = new TimeSignature(4, 4);

    private static Note note(NoteDuration duration) {
        return new Note(new Pitch(NoteName.C, Accidental.NATURAL, 4), duration);
    }

    static Stream<Arguments> completeMeasures() {
        var triplet = note(EIGHTH.triplet());
        return Stream.of(
                arguments("A", FOUR_FOUR, List.of(note(QUARTER), new Rest(EIGHTH), note(EIGHTH), note(HALF)), WHOLE),
                arguments("D", new TimeSignature(6, 8), List.of(note(QUARTER.dotted()), new Rest(QUARTER.dotted())),
                        of(3, 4)),
                arguments("E", new TimeSignature(3, 4), List.of(note(QUARTER), note(QUARTER), note(QUARTER)), of(3, 4)),
                arguments("F", FOUR_FOUR, List.of(triplet, triplet, triplet, note(HALF.dotted())), WHOLE),
                arguments("G", FOUR_FOUR, List.of(new Rest(WHOLE)), WHOLE));
    }

    @ParameterizedTest(name = "Case {0}")
    @MethodSource("completeMeasures")
    void complete(String id, TimeSignature meter, List<MusicalEvent> events, NoteDuration expected) {
        var result = new Measure(meter, events).validate();
        assertEquals(COMPLETE, result.status());
        assertEquals(expected, result.capacity());
        assertEquals(Optional.of(expected), result.totalDuration());
        assertTrue(result.difference().isEmpty());
        assertTrue(result.firstOverflowEvent().isEmpty());
    }

    @Test
    void caseBReportsShortfallAtEnd() {
        var result = new Measure(FOUR_FOUR, List.of(note(QUARTER), note(EIGHTH), note(HALF))).validate();
        assertEquals(MEASURE_UNDERFULL, result.status());
        assertEquals(Optional.of(of(7, 8)), result.totalDuration());
        assertEquals(Optional.of(EIGHTH), result.difference());
        assertTrue(result.firstOverflowEvent().isEmpty());
    }

    @Test
    void caseCReportsFirstEventPastExactBoundary() {
        var meter = new TimeSignature(3, 4);
        var result = new Measure(meter, List.of(note(HALF), note(QUARTER), note(EIGHTH))).validate();
        assertEquals(MEASURE_OVERFLOW, result.status());
        assertEquals(OptionalInt.of(3), result.firstOverflowEvent());
        assertEquals(Optional.of(of(7, 8)), result.totalDuration());
        assertEquals(Optional.of(EIGHTH), result.difference());
    }

    @Test
    void emptyDraftIsMissingTheEntireCapacity() {
        var result = new Measure(new TimeSignature(6, 8), List.of()).validate();
        assertEquals(MEASURE_UNDERFULL, result.status());
        assertTrue(result.totalDuration().isEmpty());
        assertEquals(Optional.of(of(3, 4)), result.difference());
        assertTrue(result.firstOverflowEvent().isEmpty());
    }

    @Test
    void keepsCountingAfterFirstEventOverflows() {
        var result = new Measure(FOUR_FOUR, List.of(new Rest(WHOLE.dotted()), note(QUARTER))).validate();
        assertEquals(MEASURE_OVERFLOW, result.status());
        assertEquals(OptionalInt.of(1), result.firstOverflowEvent());
        assertEquals(Optional.of(of(7, 4)), result.totalDuration());
        assertEquals(Optional.of(of(3, 4)), result.difference());
    }

    @Test
    void detectsTinyExcessWithoutRounding() {
        var tiny = new NoteDuration(BigInteger.ONE, BigInteger.ONE.shiftLeft(100));
        var result = new Measure(FOUR_FOUR, List.of(note(WHOLE), new Rest(tiny))).validate();
        assertEquals(OptionalInt.of(2), result.firstOverflowEvent());
        assertEquals(Optional.of(tiny), result.difference());
    }

    @Test
    void takesAnImmutableSnapshotInWrittenOrder() {
        var input = new ArrayList<MusicalEvent>(List.of(note(QUARTER), new Rest(HALF)));
        var measure = new Measure(FOUR_FOUR, input);
        input.clear();
        assertEquals(List.of(note(QUARTER), new Rest(HALF)), measure.events());
        assertThrows(UnsupportedOperationException.class, () -> measure.events().clear());
    }

    @Test
    void rejectsNullMeterListOrEvent() {
        assertThrows(NullPointerException.class, () -> new Measure(null, List.of()));
        assertThrows(NullPointerException.class, () -> new Measure(FOUR_FOUR, null));
        assertThrows(NullPointerException.class, () -> new Measure(FOUR_FOUR, Arrays.asList(note(HALF), null)));
    }
}
