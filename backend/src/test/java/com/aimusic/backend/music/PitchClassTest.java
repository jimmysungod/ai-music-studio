package com.aimusic.backend.music;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.aimusic.backend.music.Accidental.*;
import static com.aimusic.backend.music.NoteName.*;
import static org.junit.jupiter.api.Assertions.*;

class PitchClassTest {
    @ParameterizedTest
    @CsvSource({
            "C,FLAT,11", "C,NATURAL,0", "C,SHARP,1",
            "D,FLAT,1", "D,NATURAL,2", "D,SHARP,3",
            "E,FLAT,3", "E,NATURAL,4", "E,SHARP,5",
            "F,FLAT,4", "F,NATURAL,5", "F,SHARP,6",
            "G,FLAT,6", "G,NATURAL,7", "G,SHARP,8",
            "A,FLAT,8", "A,NATURAL,9", "A,SHARP,10",
            "B,FLAT,10", "B,NATURAL,11", "B,SHARP,0"
    })
    void mapsAllSpellingsAndRoundTripsAtWrittenOctave(NoteName name, Accidental accidental, int expected) {
        var spelling = new PitchClass(name, accidental);
        assertEquals(expected, spelling.semitone());
        var pitch = spelling.atOctave(4);
        assertEquals(new Pitch(name, accidental, 4), pitch);
        assertEquals(expected, pitch.toMidiNumber() % 12);
        assertEquals(spelling, pitch.toPitchClass());
    }

    @Test
    void ignoresOctaveButKeepsSpelling() {
        var c = new Pitch(C, NATURAL, 3).toPitchClass();
        var higher = new Pitch(C, NATURAL, 5).toPitchClass();
        assertEquals(c, higher);
        assertFalse(c.isEnharmonicWith(higher));
        assertEquals(new Pitch(C, NATURAL, 4), c.atOctave(4));
    }

    @Test
    void recognizesDifferentSpellingsSymmetrically() {
        var sharp = new PitchClass(C, SHARP);
        var flat = new PitchClass(D, FLAT);
        assertNotEquals(sharp, flat);
        assertTrue(sharp.isEnharmonicWith(flat));
        assertTrue(flat.isEnharmonicWith(sharp));
        assertFalse(sharp.isEnharmonicWith(new PitchClass(D, NATURAL)));
    }

    @Test
    void distinguishesWrittenOctaveFromSoundingOctave() {
        var bSharp = new PitchClass(B, SHARP);
        var c = new PitchClass(C, NATURAL);
        assertTrue(bSharp.isEnharmonicWith(c));
        assertTrue(bSharp.atOctave(3).isEnharmonicWith(c.atOctave(4)));
        assertFalse(bSharp.atOctave(4).isEnharmonicWith(c.atOctave(4)));
        assertEquals(59, new PitchClass(C, FLAT).atOctave(4).toMidiNumber());
    }

    @Test
    void enforcesMidiRangeWhenAddingOctave() {
        assertEquals(0, new PitchClass(B, SHARP).atOctave(-2).toMidiNumber());
        assertEquals(127, new PitchClass(G, NATURAL).atOctave(9).toMidiNumber());
        assertThrows(IllegalArgumentException.class, () -> new PitchClass(C, FLAT).atOctave(-1));
        assertThrows(IllegalArgumentException.class, () -> new PitchClass(G, SHARP).atOctave(9));
    }

    @Test
    void rejectsMissingComponentsAndComparisonTarget() {
        assertThrows(NullPointerException.class, () -> new PitchClass(null, NATURAL));
        assertThrows(NullPointerException.class, () -> new PitchClass(C, null));
        assertThrows(NullPointerException.class, () -> new PitchClass(C, NATURAL).isEnharmonicWith(null));
    }
}
