package com.aimusic.backend.music;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import static com.aimusic.backend.music.Accidental.NATURAL;
import static com.aimusic.backend.music.NoteDuration.*;
import static org.junit.jupiter.api.Assertions.*;

class MusicDomainAcceptanceTest {
    private final Pitch c = new Pitch(NoteName.C, NATURAL, 4);
    private final Pitch d = new Pitch(NoteName.D, NATURAL, 4);
    private final Pitch e = new Pitch(NoteName.E, NATURAL, 4);
    private final Tempo tempo = new Tempo(120);

    @Test
    void completeMeasureCanIncludeADiatonicNonChordTone() {
        var key = new MusicalKey(c.toPitchClass(), Mode.MAJOR);
        var chord = new Chord(key.tonic(), ChordQuality.MAJOR, e.toPitchClass());
        var bar = new Measure(new TimeSignature(4, 4), List.of(
                new Note(c, QUARTER), new Rest(EIGHTH), new Note(d, EIGHTH), new Note(e, HALF)));

        var pitches = bar.events().stream().filter(Note.class::isInstance)
                .map(Note.class::cast).map(note -> note.pitch().toPitchClass()).toList();
        assertTrue(pitches.stream().allMatch(key::contains));
        assertEquals(List.of(true, false, true), pitches.stream().map(chord::contains).toList());
        assertThrows(IllegalArgumentException.class,
                () -> new Chord(key.tonic(), ChordQuality.MAJOR, d.toPitchClass()));
        assertEquals(Measure.Status.COMPLETE, bar.validate().status());
        assertEquals(new BigDecimal("2"), tempo.elapsedSeconds(bar));
    }

    @Test
    void minorTriadBassKeepsItsRoleAcrossOctaves() {
        var key = new MusicalKey(new PitchClass(NoteName.A, NATURAL), Mode.NATURAL_MINOR);
        var bass = new Pitch(NoteName.C, NATURAL, 3);
        var chord = new Chord(key.tonic(), ChordQuality.MINOR, bass.toPitchClass());
        assertEquals(12, c.toMidiNumber() - bass.toMidiNumber());
        assertEquals(Chord.Inversion.FIRST, chord.inversion());
        assertEquals(c.toPitchClass(), chord.bass());
        assertTrue(key.contains(chord.bass()));
        assertTrue(chord.contains(c.toPitchClass()));
        assertTrue(chord.contains(e.toPitchClass()));
    }

    @Test
    void editingCompoundMeterChangesElapsedTimeWithoutChangingCapacity() {
        var meter = new TimeSignature(6, 8);
        var sound = new Note(c, QUARTER.dotted());
        var silence = new Rest(QUARTER.dotted());
        var draft = new Measure(meter, List.of(sound));
        var full = new Measure(meter, List.of(sound, silence));
        var excess = new Measure(meter, List.of(sound, silence, new Note(e, EIGHTH)));

        assertEquals(Measure.Status.MEASURE_UNDERFULL, draft.validate().status());
        assertEquals(new BigDecimal("0.75"), tempo.elapsedSeconds(draft));
        assertEquals(Measure.Status.COMPLETE, full.validate().status());
        assertEquals(tempo.capacitySeconds(meter), tempo.elapsedSeconds(full));
        assertEquals(Measure.Status.MEASURE_OVERFLOW, excess.validate().status());
        assertEquals(3, excess.validate().firstOverflowEvent().orElseThrow());
        assertEquals(EIGHTH, excess.validate().difference().orElseThrow());
        assertEquals(new BigDecimal("1.75"), tempo.elapsedSeconds(excess));
        assertEquals(new BigDecimal("1.5"), tempo.capacitySeconds(excess.meter()));
    }
}
