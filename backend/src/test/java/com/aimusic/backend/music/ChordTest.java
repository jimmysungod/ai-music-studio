package com.aimusic.backend.music;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;

import static com.aimusic.backend.music.Accidental.*;
import static com.aimusic.backend.music.Chord.Inversion.*;
import static com.aimusic.backend.music.ChordQuality.*;
import static com.aimusic.backend.music.NoteName.*;
import static org.junit.jupiter.api.Assertions.*;

class ChordTest {
    private static final PitchClass C_ROOT = new PitchClass(C, NATURAL);

    @Test
    void defaultsToRootPosition() {
        var chord = new Chord(C_ROOT, MAJOR);
        assertEquals(new Chord(C_ROOT, MAJOR, C_ROOT), chord);
        assertEquals(ROOT_POSITION, chord.inversion());
        assertEquals(List.of(0, 4, 7), chord.chordSemitones());
        assertTrue(chord.contains(new PitchClass(E, NATURAL)));
        assertFalse(chord.contains(new PitchClass(E, FLAT)));
    }

    @Test
    void bassDeterminesInversionWithoutReorderingChordTones() {
        var root = new PitchClass(A, NATURAL);
        var first = new Chord(root, MINOR, C_ROOT);
        var second = new Chord(root, MINOR, new PitchClass(E, NATURAL));
        assertEquals(FIRST, first.inversion());
        assertEquals(SECOND, second.inversion());
        assertEquals(List.of(9, 0, 4), first.chordSemitones());
        assertEquals(first.chordSemitones(), second.chordSemitones());
        assertNotEquals(first, second);
    }

    @Test
    void preservesEnharmonicRootAndBassSpellings() {
        var root = new PitchClass(D, FLAT);
        var bass = new PitchClass(C, SHARP);
        var chord = new Chord(root, MAJOR, bass);
        assertEquals(root, chord.root());
        assertEquals(bass, chord.bass());
        assertEquals(ROOT_POSITION, chord.inversion());
        assertEquals(List.of(1, 5, 8), chord.chordSemitones());
        assertTrue(chord.contains(new PitchClass(G, SHARP)));
        assertNotEquals(new Chord(root, MAJOR), chord);
    }

    @Test
    void rejectsANonChordBassEvenWhenItBelongsToTheKey() {
        var d = new PitchClass(D, NATURAL);
        assertTrue(new MusicalKey(C_ROOT, Mode.MAJOR).contains(d));
        assertFalse(new Chord(C_ROOT, MAJOR).contains(d));
        assertThrows(IllegalArgumentException.class, () -> new Chord(C_ROOT, MAJOR, d));
    }

    @ParameterizedTest
    @EnumSource(ChordQuality.class)
    void checksAllRootAndBassSpellings(ChordQuality quality) {
        var spellings = Arrays.stream(NoteName.values())
                .flatMap(name -> Arrays.stream(Accidental.values()).map(a -> new PitchClass(name, a)))
                .toList();
        for (var root : spellings) {
            int start = root.semitone();
            int third = (start + (quality == MAJOR ? 4 : 3)) % 12;
            int fifth = (start + 7) % 12;
            var chord = new Chord(root, quality);
            assertEquals(List.of(start, third, fifth), chord.chordSemitones());
            for (var bass : spellings) {
                int position = bass.semitone();
                boolean member = position == start || position == third || position == fifth;
                assertEquals(member, chord.contains(bass), () -> chord + " / " + bass);
                if (member) {
                    var expected = position == start ? ROOT_POSITION : position == third ? FIRST : SECOND;
                    assertEquals(expected, new Chord(root, quality, bass).inversion());
                } else {
                    assertThrows(IllegalArgumentException.class, () -> new Chord(root, quality, bass));
                }
            }
        }
    }

    @Test
    void protectsIntervalsAndCalculatedPositions() {
        var chord = new Chord(C_ROOT, MINOR);
        assertThrows(UnsupportedOperationException.class, () -> MINOR.semitoneOffsets().clear());
        assertThrows(UnsupportedOperationException.class, () -> chord.chordSemitones().clear());
    }

    @Test
    void rejectsNulls() {
        assertThrows(NullPointerException.class, () -> new Chord(null, MAJOR));
        assertThrows(NullPointerException.class, () -> new Chord(C_ROOT, null));
        assertThrows(NullPointerException.class, () -> new Chord(C_ROOT, MINOR, null));
        assertThrows(NullPointerException.class, () -> new Chord(C_ROOT, MAJOR).contains(null));
    }
}
