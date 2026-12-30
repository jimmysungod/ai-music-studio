package com.aimusic.backend.abc;

import com.aimusic.backend.music.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.BitSet;

import static com.aimusic.backend.music.Accidental.*;
import static com.aimusic.backend.music.NoteName.*;
import static org.junit.jupiter.api.Assertions.*;

class AbcPitchWriterTest {
    private static AbcKeySignature major(NoteName tonic, Accidental accidental) {
        return AbcKeySignature.from(new MusicalKey(new PitchClass(tonic, accidental), Mode.MAJOR));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
            "C|NATURAL|3|C,", "C|NATURAL|4|C", "C|NATURAL|5|c", "C|NATURAL|6|c'",
            "B|SHARP|3|^B,", "C|FLAT|4|_C", "B|SHARP|-2|^B,,,,,,",
            "C|NATURAL|-1|C,,,,,", "G|NATURAL|9|g''''"
    })
    void a04PreservesWrittenOctave(NoteName name, Accidental accidental, int octave, String expected) {
        var writer = new AbcPitchWriter(major(C, NATURAL));
        assertEquals(expected, writer.write(new Pitch(name, accidental, octave)));
    }

    @Test
    void a04EveryLegalSpellingDecodesToItsOriginalMidiNumber() {
        var covered = new BitSet(128);
        var key = major(C, NATURAL);
        for (var name : NoteName.values()) {
            for (var accidental : Accidental.values()) {
                for (int octave = -2; octave <= 9; octave++) {
                    int number = 12 * (octave + 1) + name.semitones() + accidental.semitones();
                    if (number < 0 || number > 127) continue;
                    var pitch = new Pitch(name, accidental, octave);
                    String token = new AbcPitchWriter(key).write(pitch);
                    assertEquals(pitch.toMidiNumber(), decodeInCMajor(token), token);
                    covered.set(number);
                }
            }
        }
        assertEquals(128, covered.cardinality());
    }

    // Decode from middle C without calling the production octave or key helpers.
    private int decodeInCMajor(String token) {
        assertTrue(token.matches("[_^]?([A-G],*|[a-g]'*)"), token);
        int offset = token.startsWith("^") ? 1 : token.startsWith("_") ? -1 : 0;
        int index = offset == 0 ? 0 : 1;
        char letter = token.charAt(index);
        int semitones = "C D EF G A B".indexOf(Character.toUpperCase(letter));
        int marks = token.length() - index - 1;
        int base = Character.isLowerCase(letter) ? 72 + 12 * marks : 60 - 12 * marks;
        return base + semitones + offset;
    }

    @Test
    void a05SharpKeyTracksLettersAcrossOctavesAndResetsPerMeasure() {
        var key = major(G, NATURAL);
        var bar = new AbcPitchWriter(key);
        var sharp = new Pitch(F, SHARP, 4);
        assertEquals("F", bar.write(sharp));
        assertEquals("=F", bar.write(new Pitch(F, NATURAL, 4)));
        assertEquals("^f", bar.write(new Pitch(F, SHARP, 5)));
        assertEquals("F", new AbcPitchWriter(key).write(sharp));
        assertEquals("^F", bar.write(sharp));
        assertEquals("C", bar.write(new Pitch(C, NATURAL, 4)));
    }

    @Test
    void a05FlatKeyKeepsExplicitMarksAcrossRepeatedFragments() {
        var key = major(F, NATURAL);
        var bar = new AbcPitchWriter(key);
        var flat = new Pitch(B, FLAT, 4);
        assertEquals("B", bar.write(flat));
        assertEquals("=b", bar.write(new Pitch(B, NATURAL, 5)));
        assertEquals("_B", bar.write(flat));
        assertEquals("_B", bar.write(flat));
        assertEquals("^B,", bar.write(new Pitch(B, SHARP, 3)));
        assertEquals("B", new AbcPitchWriter(key).write(flat));
    }

    @Test
    void a05AllSignatureSizesFollowTheOrderOfFifths() {
        for (int fifths = -7; fifths <= 7; fifths++) {
            var signature = new AbcKeySignature("test", fifths);
            String altered = (fifths < 0 ? "BEADGCF" : "FCGDAEB").substring(0, Math.abs(fifths));
            for (var letter : NoteName.values()) {
                var expected = altered.contains(letter.name()) ? (fifths < 0 ? FLAT : SHARP) : NATURAL;
                assertEquals(expected, signature.accidentalFor(letter));
            }
        }
    }
}
