package com.aimusic.backend.abc;

import com.aimusic.backend.dto.MelodyDiagnostic;
import com.aimusic.backend.music.Tempo;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.InvalidMelodyException;
import com.aimusic.backend.validation.MelodyParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.aimusic.backend.abc.AbcConversionException.Code.*;
import static org.junit.jupiter.api.Assertions.*;

class AbcHeaderWriterTest {
    private static final MelodyParser PARSER = new MelodyParser(new ChordProgressionParser());
    private static final Tempo TEMPO = new Tempo(120);
    private final AbcHeaderWriter writer = new AbcHeaderWriter();

    private String request(String tonic, String mode, int numerator, int denominator) {
        return """
                {"context":{"key":{"tonic":"%s","mode":"%s"},
                  "meter":{"numerator":%d,"denominator":%d},"measureCount":1},
                 "progression":{"measures":[{"chords":[{"root":"C","quality":"MAJOR","bass":"C","units":%d}]}]},
                 "range":{"lowMidi":60,"highMidi":72}}
                """.formatted(tonic, mode, numerator, denominator, numerator);
    }

    private String melody(int steps) {
        return """
                {"measures":[{"events":[{"type":"NOTE","pitchClass":"C","octave":4,"steps":%d}]}]}
                """.formatted(steps);
    }

    private AbcScoreInput score(String tonic, String mode) {
        return AbcScoreInput.parse(PARSER, request(tonic, mode, 6, 8), melody(12), TEMPO);
    }

    @Test
    void a01WritesExactHeaderAndPreservesImmutableSnapshot() {
        var input = score("Db", "MAJOR");
        String expected = "X:1\nT:Untitled\nM:6/8\nL:1/16\nQ:1/4=120\nK:Db\n";
        assertEquals(expected, writer.write(input));
        assertTrue(writer.write(score("A", "NATURAL_MINOR")).endsWith("K:Am\n"));
        assertEquals(expected, writer.write(input));
        assertFalse(input.request().chordWarnings().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> input.request().progression().measures().clear());
        assertThrows(UnsupportedOperationException.class, () -> input.melody().melody().measures().getFirst().events().clear());
    }

    @ParameterizedTest
    @CsvSource({"2,4,8", "3,4,12", "4,4,16", "5,4,20", "6,8,12", "7,8,14", "9,8,18", "12,8,24"})
    void a02PreservesWrittenMeterAndExplicitTempo(int numerator, int denominator, int steps) {
        var input = AbcScoreInput.parse(PARSER, request("C", "MAJOR", numerator, denominator),
                melody(steps), new Tempo(93));
        assertEquals("X:1\nT:Untitled\nM:" + numerator + "/" + denominator
                + "\nL:1/16\nQ:1/4=93\nK:C\n", writer.write(input));
    }

    @Test
    void a02RejectsCutTimeBeforeConversion() {
        var error = assertThrows(InvalidMelodyException.class, () ->
                AbcScoreInput.parse(PARSER, request("C", "MAJOR", 2, 2), melody(16), TEMPO));
        assertEquals(MelodyDiagnostic.Code.UNSUPPORTED_METER, error.diagnostic().code());
    }

    @ParameterizedTest
    @CsvSource({"Cb,Ab,-7", "Gb,Eb,-6", "Db,Bb,-5", "Ab,F,-4", "Eb,C,-3", "Bb,G,-2", "F,D,-1",
            "C,A,0", "G,E,1", "D,B,2", "A,F#,3", "E,C#,4", "B,G#,5", "F#,D#,6", "C#,A#,7"})
    void a03ChecksRelativeKeysAndSignedFifths(String major, String minor, int fifths) {
        var majorInput = score(major, "MAJOR");
        var minorInput = score(minor, "NATURAL_MINOR");
        assertTrue(writer.write(majorInput).endsWith("\nK:" + major + "\n"));
        assertTrue(writer.write(minorInput).endsWith("\nK:" + minor + "m\n"));
        assertEquals(fifths, AbcKeySignature.from(majorInput.request().context().key()).fifths());
        assertEquals(fifths, AbcKeySignature.from(minorInput.request().context().key()).fifths());
    }

    @ParameterizedTest
    @CsvSource({"G#,MAJOR", "Fb,MAJOR", "Db,NATURAL_MINOR", "E#,NATURAL_MINOR"})
    void a03RejectsUnsupportedSignaturesWithoutRespelling(String tonic, String mode) {
        var input = score(tonic, mode);
        var error = assertThrows(AbcConversionException.class, () -> writer.write(input));
        assertEquals(UNSUPPORTED_KEY_SIGNATURE, error.code());
        assertEquals("/context/key", error.path());
    }

    @Test
    void a11RequiresExplicitTempo() {
        var error = assertThrows(AbcConversionException.class, () ->
                AbcScoreInput.parse(PARSER, request("C", "MAJOR", 4, 4), melody(16), null));
        assertEquals(MISSING_INPUT, error.code());
        assertEquals("/tempo", error.path());
    }

    @Test
    void checksMelodyAgainstTheSuppliedContext() {
        var error = assertThrows(InvalidMelodyException.class, () ->
                AbcScoreInput.parse(PARSER, request("C", "MAJOR", 4, 4), melody(12), TEMPO));
        assertEquals(new MelodyDiagnostic(MelodyDiagnostic.Code.MEASURE_UNDERFULL,
                "/measures/0/events", 16L, 12L, null), error.diagnostic());
    }
}
