package com.aimusic.backend.validation;

import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.music.*;
import com.aimusic.backend.validation.core.Accepted;
import com.aimusic.backend.validation.core.Diagnostic;
import com.aimusic.backend.validation.core.Severity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static com.aimusic.backend.validation.core.Code.*;
import static org.junit.jupiter.api.Assertions.*;

class MelodySpellingTest {
    private MelodySpelling spelling(String tonic, Mode mode) {
        return new MelodySpelling(new MusicalKey(ChordProgressionValidator.pitch(tonic), mode));
    }

    @ParameterizedTest
    @CsvSource({
            "Db,MAJOR,C#,4,Db,4",
            "C,MAJOR,B#,3,C,4",
            "C,MAJOR,Cb,4,B,3",
            "C#,MAJOR,C,4,B#,3",
            "Gb,MAJOR,B,3,Cb,4",
            "F#,NATURAL_MINOR,Db,4,C#,4",
            "C#,MAJOR,C,-1,B#,-2",
            "C,MAJOR,B#,-2,C,-1",
            "G,MAJOR,Gb,9,F#,9"
    })
    void suggestsAnEquivalentPitchOnlyOnce(String tonic, Mode mode, String from, int octave,
                                            String to, int writtenOctave) {
        var rule = spelling(tonic, mode);
        var original = ChordProgressionValidator.pitch(from).atOctave(octave);
        var candidate = rule.suggest(original).orElseThrow();
        assertEquals(ChordProgressionValidator.pitch(to).atOctave(writtenOctave), candidate);
        assertEquals(original.toMidiNumber(), candidate.toMidiNumber());
        assertTrue(rule.suggest(candidate).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"Db,Db", "C,C#", "G#,G", "Fb,A", "C,G"})
    void skipsCorrectChromaticAndDoubleAccidentalSpellings(String tonic, String name) {
        assertTrue(spelling(tonic, Mode.MAJOR).suggest(ChordProgressionValidator.pitch(name).atOctave(4)).isEmpty());
    }

    @Test
    void highestMidiPitchNeedsNoChangeInCMajor() {
        var highest = new Pitch(NoteName.G, Accidental.NATURAL, 9);
        assertEquals(127, highest.toMidiNumber());
        assertTrue(spelling("C", Mode.MAJOR).suggest(highest).isEmpty());
    }

    @Test
    void keepsWarningsBeforeAdviceAndPreservesV1Output() {
        var parser = new MelodyParser(new ChordProgressionParser());
        var request = parser.parseRequest("""
                {"context":{"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":4,"denominator":4},"measureCount":1},
                 "progression":{"measures":[{"chords":[{"root":"G","quality":"MAJOR","bass":"G","units":4}]}]},
                 "range":{"lowMidi":60,"highMidi":72}}
                """);
        String json = """
                {"measures":[{"events":[{"type":"REST","steps":8},
                  {"type":"NOTE","pitchClass":"B#","octave":3,"steps":8}]}]}
                """;
        var draft = new Melody(List.of(new Melody.Bar(List.of(
                new Melody.RestEvent(8), new Melody.NoteEvent("B#", 3, 8)))));
        var result = (Accepted<Melody>) new MelodyValidator().validate(request, draft);
        assertSame(draft, result.value());
        assertEquals(List.of(ACCENT_NON_CHORD, ENHARMONIC_SPELLING),
                result.notices().stream().map(Diagnostic::code).toList());
        var advice = result.notices().getLast();
        assertEquals(Severity.SUGGESTION, advice.severity());
        assertEquals("/measures/0/events/1", advice.at().pointer());
        assertEquals(new Pitch(NoteName.C, Accidental.NATURAL, 4), advice.suggestion().orElseThrow());

        var response = parser.parse(json, request);
        assertEquals(draft, response.melody());
        assertEquals(List.of(V1DiagnosticMapper.toMelody(result.notices().getFirst())), response.warnings());
    }
}
