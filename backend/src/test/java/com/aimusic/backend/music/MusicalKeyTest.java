package com.aimusic.backend.music;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static com.aimusic.backend.music.Accidental.*;
import static com.aimusic.backend.music.Mode.*;
import static com.aimusic.backend.music.NoteName.*;
import static org.junit.jupiter.api.Assertions.*;

class MusicalKeyTest {
    @Test
    void relativeKeysSharePositionsButStartOnDifferentTonics() {
        var major = new MusicalKey(new PitchClass(C, NATURAL), MAJOR);
        var minor = new MusicalKey(new PitchClass(A, NATURAL), NATURAL_MINOR);
        assertEquals(List.of(0, 2, 4, 5, 7, 9, 11), major.scaleSemitones());
        assertEquals(List.of(9, 11, 0, 2, 4, 5, 7), minor.scaleSemitones());
        assertEquals(Set.copyOf(major.scaleSemitones()), Set.copyOf(minor.scaleSemitones()));
        assertNotEquals(major, minor);
        assertTrue(minor.contains(new PitchClass(G, NATURAL)));
        assertFalse(minor.contains(new PitchClass(G, SHARP)));
    }

    @Test
    void parallelKeysDifferOnThirdSixthAndSeventhDegrees() {
        var tonic = new PitchClass(C, NATURAL);
        var minor = new MusicalKey(tonic, NATURAL_MINOR);
        assertEquals(List.of(0, 2, 3, 5, 7, 8, 10), minor.scaleSemitones());
        assertNotEquals(new MusicalKey(tonic, MAJOR), minor);
    }

    @Test
    void acceptsEnharmonicSpellingsAcrossOctaves() {
        var key = new MusicalKey(new PitchClass(G, NATURAL), MAJOR);
        assertEquals(List.of(7, 9, 11, 0, 2, 4, 6), key.scaleSemitones());
        assertTrue(key.contains(new Pitch(F, SHARP, 3).toPitchClass()));
        assertTrue(key.contains(new Pitch(G, FLAT, 5).toPitchClass()));
        assertFalse(key.contains(new PitchClass(F, NATURAL)));
    }

    @Test
    void retainsTonicSpellingForEnharmonicKeys() {
        var sharp = new MusicalKey(new PitchClass(C, SHARP), MAJOR);
        var flat = new MusicalKey(new PitchClass(D, FLAT), MAJOR);
        assertEquals(List.of(1, 3, 5, 6, 8, 10, 0), flat.scaleSemitones());
        assertEquals(sharp.scaleSemitones(), flat.scaleSemitones());
        assertNotEquals(sharp, flat);
    }

    @ParameterizedTest
    @EnumSource(Mode.class)
    void checksEverySupportedTonicAndCandidateAgainstScaleSteps(Mode mode) {
        var steps = switch (mode) {
            case MAJOR -> List.of(2, 2, 1, 2, 2, 2, 1);
            case NATURAL_MINOR -> List.of(2, 1, 2, 2, 1, 2, 2);
        };
        var spellings = Arrays.stream(NoteName.values())
                .flatMap(name -> Arrays.stream(Accidental.values())
                        .map(accidental -> new PitchClass(name, accidental)))
                .toList();
        for (var tonic : spellings) {
            var key = new MusicalKey(tonic, mode);
            var scale = key.scaleSemitones();
            assertEquals(7, scale.size());
            int position = tonic.semitone();
            for (int i = 0; i < steps.size(); i++) {
                assertEquals(position, scale.get(i), key::toString);
                position = (position + steps.get(i)) % 12;
            }
            assertEquals(tonic.semitone(), position);
            for (var candidate : spellings) {
                assertEquals(scale.contains(candidate.semitone()), key.contains(candidate),
                        () -> key + " / " + candidate);
            }
        }
    }

    @Test
    void protectsSharedIntervalsAndReturnedScale() {
        var key = new MusicalKey(new PitchClass(C, NATURAL), MAJOR);
        assertThrows(UnsupportedOperationException.class, () -> MAJOR.semitoneOffsets().clear());
        assertThrows(UnsupportedOperationException.class, () -> key.scaleSemitones().clear());
    }

    @Test
    void rejectsNullComponentsAndCandidate() {
        var tonic = new PitchClass(C, NATURAL);
        assertThrows(NullPointerException.class, () -> new MusicalKey(null, MAJOR));
        assertThrows(NullPointerException.class, () -> new MusicalKey(tonic, null));
        assertThrows(NullPointerException.class, () -> new MusicalKey(tonic, MAJOR).contains(null));
    }
}
