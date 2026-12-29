package com.aimusic.backend.music;

import com.aimusic.backend.dto.ChordRequest;
import com.aimusic.backend.prompt.ChordPromptBuilder;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.aimusic.backend.music.Accidental.*;
import static com.aimusic.backend.music.ChordQuality.*;
import static com.aimusic.backend.music.NoteName.*;
import static org.junit.jupiter.api.Assertions.*;

class DiatonicTriadsTest {
    @Test
    void supportsSixTriadsAndAllThreePositionsForEveryKey() {
        for (var letter : NoteName.values()) {
            for (var sign : Accidental.values()) {
                for (var mode : Mode.values()) {
                    var key = new MusicalKey(new PitchClass(letter, sign), mode);
                    var candidates = DiatonicTriads.forKey(key);
                    assertEquals(6, candidates.size(), key::toString);
                    assertEquals(key.tonic(), candidates.getFirst().root());
                    assertEquals(6L, candidates.stream().map(c -> c.root().semitone()).distinct().count());
                    var qualities = mode == Mode.MAJOR
                            ? List.of(MAJOR, MINOR, MINOR, MAJOR, MAJOR, MINOR)
                            : List.of(MINOR, MAJOR, MINOR, MINOR, MAJOR, MAJOR);
                    assertEquals(qualities, candidates.stream().map(DiatonicTriads.Candidate::quality).toList());
                    for (var triad : candidates) {
                        var basses = List.of(triad.root(), triad.third(), triad.fifth());
                        assertTrue(basses.stream().allMatch(key::contains));
                        assertEquals(List.of(Chord.Inversion.ROOT_POSITION, Chord.Inversion.FIRST,
                                        Chord.Inversion.SECOND),
                                basses.stream().map(bass -> new Chord(triad.root(), triad.quality(), bass)
                                        .inversion()).toList());
                    }
                }
            }
        }
    }

    @Test
    void preservesFlatAndSharpSpellingsInPrompt() {
        var builder = new ChordPromptBuilder();
        var meter = new TimeSignature(4, 4);
        var major = new MusicalKey(new PitchClass(D, FLAT), Mode.MAJOR);
        var minor = new MusicalKey(new PitchClass(F, SHARP), Mode.NATURAL_MINOR);
        var flats = builder.build(new ChordRequest(major, meter, 4)).system();
        var sharps = builder.build(new ChordRequest(minor, meter, 4)).system();
        assertTrue(flats.contains("Db MAJOR [Db, F, Ab]"));
        assertTrue(flats.contains("Eb MINOR [Eb, Gb, Bb]"));
        assertTrue(sharps.contains("F# MINOR [F#, A, C#]"));
        assertTrue(sharps.contains("E MAJOR [E, G#, B]"));
    }

    @Test
    void doubleSharpsUseRepresentableEnharmonicEquivalent() {
        var key = new MusicalKey(new PitchClass(G, SHARP), Mode.MAJOR);
        var dominant = DiatonicTriads.forKey(key).get(4);
        assertEquals(new PitchClass(D, SHARP), dominant.root());
        assertEquals(new PitchClass(G, NATURAL), dominant.third());
    }
}
