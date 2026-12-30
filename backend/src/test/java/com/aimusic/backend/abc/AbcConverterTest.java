package com.aimusic.backend.abc;

import com.aimusic.backend.dto.MelodyDiagnostic;
import com.aimusic.backend.music.Tempo;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.InvalidMelodyException;
import com.aimusic.backend.validation.MelodyParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static com.aimusic.backend.dto.MelodyDiagnostic.Code.*;
import static org.junit.jupiter.api.Assertions.*;

class AbcConverterTest {
    private static final MelodyParser PARSER = new MelodyParser(new ChordProgressionParser());
    private static final String REST = "{\"events\":[{\"type\":\"REST\",\"steps\":16}]}";
    private static final String HEADER = "X:1\nT:Untitled\nM:4/4\nL:1/16\nQ:1/4=96\nK:";
    private final AbcConverter converter = new AbcConverter();

    private String request(String tonic, int count) {
        String bar = "{\"chords\":[{\"root\":\"C\",\"quality\":\"MAJOR\",\"bass\":\"C\",\"units\":4}]}";
        return """
                {"context":{"key":{"tonic":"%s","mode":"MAJOR"},"meter":{"numerator":4,"denominator":4},"measureCount":%d},
                 "progression":{"measures":[%s]},"range":{"lowMidi":48,"highMidi":84}}
                """.formatted(tonic, count, String.join(",", Collections.nCopies(count, bar)));
    }

    private String noteBar(String spelling, int steps) {
        return """
                {"events":[{"type":"NOTE","pitchClass":"%s","octave":4,"steps":%d}]}
                """.formatted(spelling, steps);
    }

    private AbcScoreInput parse(String request, String... bars) {
        return AbcScoreInput.parse(PARSER, request, "{\"measures\":[" + String.join(",", bars) + "]}",
                new Tempo(96));
    }

    @Test
    void a10CompleteRestBeforeSoundingMeasure() {
        var input = parse(request("C", 2), REST, noteBar("C", 16));
        assertEquals("""
                X:1
                T:Untitled
                M:4/4
                L:1/16
                Q:1/4=96
                K:C
                "C"z16 |
                "C"C16 |]
                """, converter.convert(input));
    }

    @Test
    void a10RejectsAllRestsAtValidationBoundary() {
        var error = assertThrows(InvalidMelodyException.class, () -> parse(request("C", 2), REST, REST));
        assertEquals(new MelodyDiagnostic(EMPTY_MELODY, "/measures"), error.diagnostic());
    }

    @Test
    void a10LastMeasureFailurePreventsConversion() {
        var error = assertThrows(InvalidMelodyException.class, () ->
                parse(request("C", 2), noteBar("C", 16), noteBar("C", 15)));
        assertEquals(new MelodyDiagnostic(MEASURE_UNDERFULL, "/measures/1/events", 16L, 15L, null),
                error.diagnostic());
    }

    @Test
    void a10PreservesNestedBassError() {
        var invalid = request("C", 1).replace("\"bass\":\"C\"", "\"bass\":\"F\"");
        var error = assertThrows(InvalidMelodyException.class, () -> parse(invalid, REST));
        assertEquals(new MelodyDiagnostic(INVALID_BASS, "/progression/measures/0/chords/0/bass"), error.diagnostic());
    }

    @Test
    void a11KeepsSpellingAndWarningsWithoutEmbeddingDiagnostics() {
        var request = request("Db", 2);
        var input = parse(request, noteBar("C#", 16), noteBar("D", 16));
        var original = parse(request, noteBar("C#", 16), noteBar("D", 16));
        assertTrue(input.melody().warnings().contains(new MelodyDiagnostic(OUT_OF_KEY, "/measures/1/events/0")));
        assertEquals(HEADER + "Db\n\"C\"^C16 |\n\"C\"=D16 |]\n", converter.convert(input));
        assertEquals(original.request(), input.request());
        assertEquals(original.melody(), input.melody());
        assertEquals(original.tempo(), input.tempo());
    }

    @Test
    void a12InterleavedKeysAndMeasureResetsAreByteStable() {
        var sharp = parse(request("G", 2), noteBar("F", 16), noteBar("F#", 16));
        var natural = parse(request("C", 1), noteBar("F", 16));
        String expected = HEADER + "G\n\"C\"=F16 |\n\"C\"F16 |]\n";
        assertEquals(expected, converter.convert(sharp));
        assertEquals(HEADER + "C\n\"C\"F16 |]\n", converter.convert(natural));
        assertArrayEquals(expected.getBytes(StandardCharsets.UTF_8),
                converter.convert(sharp).getBytes(StandardCharsets.UTF_8));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8})
    void a12ExactlyOneFinalBarlineAndLineFeed(int count) {
        var bars = Collections.nCopies(count, noteBar("C", 16)).toArray(String[]::new);
        var input = parse(request("C", count), bars);
        assertEquals(HEADER + "C\n" + "\"C\"C16 |\n".repeat(count - 1) + "\"C\"C16 |]\n",
                converter.convert(input));
    }

    @Test
    void rejectsMissingSnapshotAndUnsupportedKey() {
        var missing = assertThrows(AbcConversionException.class, () -> converter.convert(null));
        assertEquals(AbcConversionException.Code.MISSING_INPUT, missing.code());
        assertEquals("", missing.path());
        var input = parse(request("G#", 1), noteBar("C", 16));
        var unsupported = assertThrows(AbcConversionException.class, () -> converter.convert(input));
        assertEquals(AbcConversionException.Code.UNSUPPORTED_KEY_SIGNATURE, unsupported.code());
        assertEquals("/context/key", unsupported.path());
    }
}
