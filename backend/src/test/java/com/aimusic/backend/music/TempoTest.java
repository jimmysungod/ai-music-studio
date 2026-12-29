package com.aimusic.backend.music;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;

import org.junit.jupiter.api.Test;

import static com.aimusic.backend.music.NoteDuration.*;
import static org.junit.jupiter.api.Assertions.*;

class TempoTest {
    private final Tempo tempo = new Tempo(120);
    private final TimeSignature common = new TimeSignature(4, 4);
    private final Note note = new Note(new Pitch(NoteName.C, Accidental.NATURAL, 4), QUARTER);

    @Test
    void requiresPositiveTempo() {
        assertThrows(IllegalArgumentException.class, () -> new Tempo(0));
        assertThrows(IllegalArgumentException.class, () -> new Tempo(-1));
        assertEquals(new BigDecimal("60"), new Tempo(1).secondsFor(QUARTER));
        assertEquals(BigDecimal.ONE, new Tempo(Integer.MAX_VALUE)
                .secondsFor(NoteDuration.of(Integer.MAX_VALUE, 240)));
    }

    @Test
    void convertsNotesAndRestsUsingTheSameUnit() {
        assertEquals(new BigDecimal("0.5"), tempo.eventSeconds(note));
        assertEquals(new BigDecimal("0.25"), tempo.eventSeconds(new Rest(EIGHTH)));
        assertEquals(BigDecimal.ONE, tempo.secondsFor(HALF));
        assertEquals(new BigDecimal("2"), tempo.secondsFor(WHOLE));
        assertEquals(new BigDecimal("0.75"), tempo.secondsFor(QUARTER.dotted()));
    }

    @Test
    void meterDoesNotRedefineTheTempoUnit() {
        assertEquals(new BigDecimal("2"), tempo.capacitySeconds(common));
        assertEquals(new BigDecimal("1.5"), tempo.capacitySeconds(new TimeSignature(3, 4)));
        assertEquals(new BigDecimal("1.5"), tempo.capacitySeconds(new TimeSignature(6, 8)));
    }

    @Test
    void countsActualEventsWithoutPaddingOrClipping() {
        assertEquals(BigDecimal.ZERO, tempo.elapsedSeconds(new Measure(common, List.of())));
        assertEquals(new BigDecimal("0.75"), tempo.elapsedSeconds(
                new Measure(common, List.of(note, new Rest(EIGHTH)))));
        assertEquals(new BigDecimal("2.5"), tempo.elapsedSeconds(
                new Measure(common, List.of(note, new Rest(WHOLE)))));
    }

    @Test
    void roundsOnceAfterSummingFractions() {
        assertEquals(new BigDecimal("0.6666666666666666666666666666666667"),
                new Tempo(90).secondsFor(QUARTER));
        Rest triplet = new Rest(EIGHTH.triplet());
        assertEquals(new BigDecimal("0.5"), tempo.elapsedSeconds(
                new Measure(common, List.of(triplet, triplet, triplet))));
        assertEquals(0, new BigDecimal("2E-400").compareTo(
                tempo.secondsFor(new NoteDuration(BigInteger.ONE, BigInteger.TEN.pow(400)))));
    }

    @Test
    void rejectsMissingInputs() {
        assertThrows(NullPointerException.class, () -> tempo.secondsFor(null));
        assertThrows(NullPointerException.class, () -> tempo.eventSeconds(null));
        assertThrows(NullPointerException.class, () -> tempo.capacitySeconds(null));
        assertThrows(NullPointerException.class, () -> tempo.elapsedSeconds(null));
    }
}
