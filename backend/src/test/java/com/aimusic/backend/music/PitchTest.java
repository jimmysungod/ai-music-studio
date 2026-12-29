package com.aimusic.backend.music;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.aimusic.backend.music.Accidental.*;
import static com.aimusic.backend.music.NoteName.*;
import static org.junit.jupiter.api.Assertions.*;

class PitchTest {
    @ParameterizedTest
    @CsvSource({
            "C,NATURAL,-1,0", "B,SHARP,-2,0",
            "C,NATURAL,4,60", "D,NATURAL,4,62", "E,NATURAL,4,64",
            "F,NATURAL,4,65", "G,NATURAL,4,67", "A,NATURAL,4,69", "B,NATURAL,4,71",
            "C,SHARP,4,61", "D,FLAT,4,61", "B,SHARP,3,60", "C,FLAT,4,59",
            "F,SHARP,9,126", "G,NATURAL,9,127"
    })
    void convertsSpelledPitch(NoteName name, Accidental accidental, int octave, int expected) {
        assertEquals(expected, new Pitch(name, accidental, octave).toMidiNumber());
    }

    @Test
    void preservesSpellingAndDistinguishesOctaves() {
        var sharp = new Pitch(C, SHARP, 4);
        var flat = new Pitch(D, FLAT, 4);
        var same = new Pitch(C, SHARP, 4);
        assertNotEquals(sharp, flat);
        assertTrue(sharp.isEnharmonicWith(flat));
        assertTrue(flat.isEnharmonicWith(sharp));
        assertEquals(sharp, same);
        assertFalse(sharp.isEnharmonicWith(same));
        assertFalse(sharp.isEnharmonicWith(new Pitch(D, FLAT, 5)));
        assertTrue(new Pitch(B, SHARP, 3).isEnharmonicWith(new Pitch(C, NATURAL, 4)));
    }

    @Test
    void rejectsMissingComponents() {
        assertThrows(NullPointerException.class, () -> new Pitch(null, NATURAL, 4));
        assertThrows(NullPointerException.class, () -> new Pitch(C, null, 4));
        assertThrows(NullPointerException.class, () -> new Pitch(C, NATURAL, 4).isEnharmonicWith(null));
    }

    @Test
    void rejectsNotesJustOutsideMidiRange() {
        assertThrows(IllegalArgumentException.class, () -> new Pitch(C, FLAT, -1));
        assertThrows(IllegalArgumentException.class, () -> new Pitch(G, SHARP, 9));
        assertThrows(IllegalArgumentException.class, () -> new Pitch(A, FLAT, 9));
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, Integer.MAX_VALUE, 1 << 30, -(1 << 30)})
    void rejectsOctavesThatCouldWrapInIntArithmetic(int octave) {
        assertThrows(IllegalArgumentException.class, () -> new Pitch(C, NATURAL, octave));
    }

    @Test
    void coversEveryMidiNumber() {
        NoteName[] letters = {C, C, D, D, E, F, F, G, G, A, A, B};
        for (int number = 0; number <= 127; number++) {
            int step = number % 12;
            var accidental = switch (step) {
                case 1, 3, 6, 8, 10 -> SHARP;
                default -> NATURAL;
            };
            var pitch = new Pitch(letters[step], accidental, number / 12 - 1);
            assertEquals(number, pitch.toMidiNumber(), pitch::toString);
        }
    }
}
