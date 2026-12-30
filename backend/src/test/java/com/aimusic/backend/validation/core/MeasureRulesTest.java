package com.aimusic.backend.validation.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MeasureRulesTest {
    private final MeasureRules chords = new MeasureRules(Document.PROGRESSION);
    private final MeasureRules melody = new MeasureRules(Document.MELODY);

    @Test
    void countUsesSourceDocumentAndMeasures() {
        assertTrue(chords.checkCount(2, 2).isEmpty());
        var error = melody.checkCount(2, 0).orElseThrow();
        assertEquals(Code.MEASURE_COUNT_MISMATCH, error.code());
        assertEquals(new Location(Document.MELODY, "/measures"), error.at());
        assertEquals(new Comparison(Unit.MEASURES, 2, 0), error.comparison().orElseThrow());
    }

    @Test
    void firstOverflowPreservesLongTotalAndOriginalIndex() {
        var bar = chords.startMeasure(1, Integer.MAX_VALUE);
        assertTrue(bar.add(Integer.MAX_VALUE).isEmpty());
        var error = bar.add(1).orElseThrow();
        assertEquals(Code.MEASURE_OVERFLOW, error.code());
        assertEquals(new Location(Document.PROGRESSION, "/measures/1/chords/1/units"), error.at());
        assertEquals(new Comparison(Unit.CHORD_UNITS, Integer.MAX_VALUE, 2147483648L),
                error.comparison().orElseThrow());
        assertEquals(error, bar.add(2).orElseThrow());
        assertEquals(error, bar.finish().orElseThrow());
    }

    @Test
    void interleavedBarsDoNotShareTotals() {
        var first = chords.startMeasure(0, 6);
        var second = chords.startMeasure(1, 6);
        assertTrue(first.add(3).isEmpty());
        assertTrue(second.add(6).isEmpty());
        assertTrue(second.finish().isEmpty());
        var error = first.finish().orElseThrow();
        assertEquals(Code.MEASURE_UNDERFULL, error.code());
        assertEquals("/measures/0/chords", error.at().pointer());
        assertEquals(new Comparison(Unit.CHORD_UNITS, 6, 3), error.comparison().orElseThrow());
    }

    @Test
    void melodyUsesSixteenthStepsAndEventPaths() {
        var bar = melody.startMeasure(0, 12);
        assertTrue(bar.add(6).isEmpty());
        var error = bar.add(7).orElseThrow();
        assertEquals("/measures/0/events/1/steps", error.at().pointer());
        assertEquals(new Comparison(Unit.SIXTEENTH_STEPS, 12, 13), error.comparison().orElseThrow());
        var empty = melody.startMeasure(1, 12).finish().orElseThrow();
        assertEquals("/measures/1/events", empty.at().pointer());
        assertEquals(0, empty.comparison().orElseThrow().actual());
    }

    @Test
    void invalidArgumentsFailBeforeAccumulation() {
        assertThrows(IllegalArgumentException.class, () -> new MeasureRules(Document.REQUEST));
        assertThrows(IllegalArgumentException.class, () -> chords.checkCount(0, 0));
        assertThrows(IllegalArgumentException.class, () -> chords.checkCount(1, -1));
        assertThrows(IllegalArgumentException.class, () -> chords.startMeasure(-1, 4));
        assertThrows(IllegalArgumentException.class, () -> chords.startMeasure(0, 0));
        var bar = chords.startMeasure(0, 4);
        assertThrows(IllegalArgumentException.class, () -> bar.add(0));
        assertEquals("/measures/0/chords/0/units", bar.add(5).orElseThrow().at().pointer());
    }
}
