package com.aimusic.backend.music;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.aimusic.backend.music.NoteDuration.*;
import static org.junit.jupiter.api.Assertions.*;

class MusicalEventTest {
    private static final Pitch MIDDLE_C = new Pitch(NoteName.C, Accidental.NATURAL, 4);

    @Test
    void preservesPitchSpellingAndDuration() {
        var sharp = new Pitch(NoteName.B, Accidental.SHARP, 3);
        var note = new Note(sharp, QUARTER.dotted());
        assertEquals(sharp, note.pitch());
        assertEquals(60, note.pitch().toMidiNumber());
        assertEquals(new Note(sharp, NoteDuration.of(3, 8)), note);
        assertNotEquals(new Note(MIDDLE_C, note.duration()), note);
    }

    @Test
    void distinguishesSilenceFromANoteOfEqualDuration() {
        MusicalEvent rest = new Rest(EIGHTH);
        MusicalEvent note = new Note(MIDDLE_C, EIGHTH);
        assertEquals(note.duration(), rest.duration());
        assertNotEquals(note, rest);
        assertEquals(new Rest(NoteDuration.of(2, 16)), rest);
    }

    @Test
    void includesRestsWhenAccumulatingElapsedTime() {
        List<MusicalEvent> events = List.of(new Note(MIDDLE_C, QUARTER), new Rest(EIGHTH),
                new Note(MIDDLE_C, EIGHTH), new Note(MIDDLE_C, HALF));
        assertEquals(NoteDuration.of(3, 8), events.get(0).duration().add(events.get(1).duration()));
        assertEquals(WHOLE, events.stream().map(MusicalEvent::duration).reduce(NoteDuration::add).orElseThrow());
    }

    @Test
    void keepsTripletDurationsExactAcrossEventTypes() {
        var unit = EIGHTH.triplet();
        List<MusicalEvent> events = List.of(new Note(MIDDLE_C, unit), new Rest(unit), new Note(MIDDLE_C, unit));
        assertEquals(QUARTER, events.stream().map(MusicalEvent::duration).reduce(NoteDuration::add).orElseThrow());
    }

    @Test
    void rejectsMissingPitchOrDuration() {
        assertThrows(NullPointerException.class, () -> new Note(null, QUARTER));
        assertThrows(NullPointerException.class, () -> new Note(MIDDLE_C, null));
        assertThrows(NullPointerException.class, () -> new Rest(null));
    }
}
