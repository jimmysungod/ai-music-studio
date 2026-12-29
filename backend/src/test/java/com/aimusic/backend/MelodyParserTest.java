package com.aimusic.backend;

import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.dto.MelodyDiagnostic;
import com.aimusic.backend.dto.MelodyGenerationResponse;
import com.aimusic.backend.dto.ValidatedMelody;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.InvalidMelodyException;
import com.aimusic.backend.validation.MelodyParser;
import com.aimusic.backend.validation.MelodySchema;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

import static com.aimusic.backend.dto.MelodyDiagnostic.Code.*;
import static org.junit.jupiter.api.Assertions.*;

class MelodyParserTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final MelodyParser PARSER = new MelodyParser(new ChordProgressionParser());
    private static final String INPUT = """
            {"context":{"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":4,"denominator":4},"measureCount":1},
             "progression":{"measures":[{"chords":[
               {"root":"C","quality":"MAJOR","bass":"E","units":2},
               {"root":"G","quality":"MAJOR","bass":"G","units":2}]}]},
             "range":{"lowMidi":60,"highMidi":72}}
            """;
    private static final String FIRST = "/measures/0/events/0";
    private static final String CHORD = "/progression/measures/0/chords/";

    private String note(String name, int steps) {
        return JSON.createObjectNode().put("type", "NOTE").put("pitchClass", name)
                .put("octave", 4).put("steps", steps).toString();
    }

    private String rest(int steps) {
        return "{\"type\":\"REST\",\"steps\":" + steps + "}";
    }

    private String bar(String... events) {
        return "{\"measures\":[{\"events\":[" + String.join(",", events) + "]}]}";
    }

    private ValidatedMelody parse(String... events) {
        return PARSER.parse(bar(events), PARSER.parseRequest(INPUT));
    }

    private MelodyDiagnostic rejected(String... events) {
        return assertThrows(InvalidMelodyException.class, () -> parse(events)).diagnostic();
    }

    private MelodyDiagnostic badRequest(String input) {
        return assertThrows(InvalidMelodyException.class, () -> PARSER.parseRequest(input)).diagnostic();
    }

    @Test
    void serializesTheDocumentedEventTypesAndKeepsListsImmutable() {
        var raw = bar(note("C", 4), rest(4), note("G", 8));
        var result = PARSER.parse(raw, PARSER.parseRequest(INPUT));
        var response = new MelodyGenerationResponse("test", MelodySchema.VERSION, result.melody(), result.warnings());
        assertEquals(JSON.readTree(raw), JSON.valueToTree(response).get("melody"));
        assertTrue(response.warnings().isEmpty());
        var events = result.melody().measures().getFirst().events();
        assertInstanceOf(Melody.RestEvent.class, events.get(1));
        assertThrows(UnsupportedOperationException.class, events::clear);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "{", "{} {}", "{\"x\":1,\"x\":2}"})
    void rejectsInvalidJsonOnBothBoundaries(String input) {
        assertEquals(INVALID_JSON, badRequest(input).code());
        var request = PARSER.parseRequest(INPUT);
        assertEquals(INVALID_JSON, assertThrows(InvalidMelodyException.class,
                () -> PARSER.parse(input, request)).diagnostic().code());
    }

    @Test
    void preservesNestedChordLocations() {
        assertEquals(new MelodyDiagnostic(INVALID_BASS, CHORD + "0/bass"),
                badRequest(INPUT.replace("\"E\"", "\"D\"")));
        assertEquals("/context/meter/denominator", badRequest(INPUT.replace("denominator\":4", "denominator\":3")).path());
        assertEquals(new MelodyDiagnostic(UNSUPPORTED_METER, "/context/meter"),
                badRequest(INPUT.replace("denominator\":4", "denominator\":16")));
        assertEquals(new MelodyDiagnostic(MEASURE_UNDERFULL, "/progression/measures/0/chords", 4L, 2L, null),
                badRequest(INPUT.replace("units\":2", "units\":1")));
        assertEquals(INVALID_RANGE, badRequest(INPUT.replace("60", "73")).code());
    }

    @Test
    void rejectsCoercionsAndIllegalFields() {
        assertEquals("/range/lowMidi", badRequest(INPUT.replace("60", "60.0")).path());
        assertEquals(CHORD + "0/units", badRequest(INPUT.replace("units\":2", "units\":2.0")).path());
        assertEquals(FIRST + "/octave", rejected(note("C", 16).replace("octave\":4", "octave\":4.0")).path());
        assertEquals(FIRST + "/steps", rejected(rest(16).replace("16", "16.0")).path());
        assertEquals(INVALID_SCHEMA, rejected(rest(0)).code());
        assertEquals(INVALID_SCHEMA, rejected(note("H", 16)).code());
        assertEquals(INVALID_SCHEMA, rejected(note("C", 16).replace("NOTE", "REST")).code());
        assertEquals(INVALID_SCHEMA, rejected(rest(16).replace("REST", "NOTE")).code());
    }

    @Test
    void distinguishesMidiAndRequestedBounds() {
        assertEquals(INVALID_PITCH, rejected(note("G#", 16).replace("octave\":4", "octave\":9")).code());
        assertEquals(new MelodyDiagnostic(PITCH_OUT_OF_RANGE, FIRST, 60L, 59L, null), rejected(note("Cb", 16)));
        var input = PARSER.parseRequest(INPUT.replace("72", "60"));
        assertDoesNotThrow(() -> PARSER.parse(bar(note("C", 16)), input));
        var high = assertThrows(InvalidMelodyException.class,
                () -> PARSER.parse(bar(note("G", 16)), input));
        assertEquals(new MelodyDiagnostic(PITCH_OUT_OF_RANGE, FIRST, 60L, 67L, null), high.diagnostic());
        assertTrue(parse(note("B#", 8), rest(8)).warnings().isEmpty());
    }

    @Test
    void reportsFirstOverflowUnderfillAndSilence() {
        assertEquals(new MelodyDiagnostic(MEASURE_OVERFLOW, "/measures/0/events/1/steps", 16L, 17L, null),
                rejected(note("C", 8), rest(9), rest(1)));
        assertEquals(new MelodyDiagnostic(MEASURE_UNDERFULL, "/measures/0/events", 16L, 15L, null),
                rejected(rest(15)));
        assertEquals(new MelodyDiagnostic(EMPTY_MELODY, "/measures"), rejected(rest(16)));
    }

    @Test
    void resetsOffsetsAndAllowsAnEntireSilentMeasure() {
        var input = (ObjectNode) JSON.readTree(INPUT);
        ((ObjectNode) input.get("context")).put("measureCount", 2);
        var first = input.at("/progression/measures/0");
        ((ObjectNode) input.get("progression")).set("measures", JSON.valueToTree(List.of(first, first)));
        var request = PARSER.parseRequest(input.toString());
        var mismatch = assertThrows(InvalidMelodyException.class, () -> PARSER.parse(bar(rest(16)), request));
        assertEquals(new MelodyDiagnostic(MEASURE_COUNT_MISMATCH, "/measures", 2L, 1L, null), mismatch.diagnostic());
        var output = JSON.createObjectNode();
        output.putArray("measures").add(JSON.readTree(bar(rest(16))).at("/measures/0"))
                .add(JSON.readTree(bar(rest(16))).at("/measures/0"));
        var silent = assertThrows(InvalidMelodyException.class, () -> PARSER.parse(output.toString(), request));
        assertEquals(new MelodyDiagnostic(EMPTY_MELODY, "/measures"), silent.diagnostic());
        output.putArray("measures").add(JSON.readTree(bar(rest(16))).at("/measures/0"))
                .add(JSON.readTree(bar(note("D", 8), rest(8))).at("/measures/0"));
        assertEquals(List.of(new MelodyDiagnostic(ACCENT_NON_CHORD, "/measures/1/events/0", null, null,
                "/progression/measures/1/chords/0")), PARSER.parse(output.toString(), request).warnings());
    }

    @Test
    void usesHalfOpenChordIntervalsAndSkipsRests() {
        assertTrue(parse(note("C", 8), note("D", 8)).warnings().isEmpty());
        assertTrue(parse(rest(4), note("D", 4), rest(8)).warnings().isEmpty());
        assertEquals(List.of(new MelodyDiagnostic(HELD_NON_CHORD, FIRST, null, null, CHORD + "1")),
                parse(note("C", 12), rest(4)).warnings());
        assertTrue(parse(note("G", 16)).warnings().isEmpty());
        String path = "/measures/0/events/1";
        assertEquals(List.of(new MelodyDiagnostic(OUT_OF_KEY, path),
                        new MelodyDiagnostic(ACCENT_NON_CHORD, path, null, null, CHORD + "1")),
                parse(rest(8), note("F#", 8)).warnings());
    }

    @Test
    void repeatsTheSameSnapshotWithoutLeakingOrReorderingWarnings() {
        var request = PARSER.parseRequest(INPUT);
        var raw = bar(note("F#", 8), rest(8));
        var first = PARSER.parse(raw, request);
        var expected = List.of(new MelodyDiagnostic(OUT_OF_KEY, FIRST),
                new MelodyDiagnostic(ACCENT_NON_CHORD, FIRST, null, null, CHORD + "0"));
        assertEquals(expected, first.warnings());
        assertThrows(UnsupportedOperationException.class, first.warnings()::clear);
        assertTrue(PARSER.parse(bar(note("C", 8), rest(8)), request).warnings().isEmpty());
        assertEquals(first, PARSER.parse(raw, request));
        assertEquals(expected, first.warnings());
    }

    @Test
    void keepsWrittenOctavesAtTheRangeBoundary() {
        var raw = bar(note("B#", 8).replace("\"octave\":4", "\"octave\":3"), rest(8));
        var result = PARSER.parse(raw, PARSER.parseRequest(INPUT.replace("72", "60")));
        assertTrue(result.warnings().isEmpty());
        assertEquals(JSON.readTree(raw), JSON.valueToTree(result.melody()));
        assertEquals(new MelodyDiagnostic(INVALID_PITCH, FIRST),
                rejected(note("G#", 16).replace("\"octave\":4", "\"octave\":9")));
    }

    @Test
    void doesNotCopyChordWarningsIntoMelody() {
        var request = PARSER.parseRequest(INPUT.replace("\"G\"", "\"D\""));
        assertEquals(1, request.chordWarnings().size());
        assertTrue(PARSER.parse(bar(rest(8), note("D", 8)), request).warnings().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"2,4,0", "3,4,0", "4,4,0:8", "5,4,0:12", "6,8,0:6", "7,8,0:4:8",
            "9,8,0:6:12", "12,8,0:6:12:18"})
    void checksEveryPossibleOnset(int n, int d, String positions) {
        var input = (ObjectNode) JSON.readTree(INPUT);
        ((ObjectNode) input.at("/context/meter")).put("numerator", n).put("denominator", d);
        var first = (ObjectNode) input.at(CHORD + "0");
        first.put("units", n);
        ((ObjectNode) input.at("/progression/measures/0")).putArray("chords").add(first);
        var request = PARSER.parseRequest(input.toString());
        var accents = List.of(positions.split(":"));
        int capacity = n * (16 / d);
        for (int step = 0; step < capacity; step++) {
            var sound = note("D", capacity - step);
            var json = step == 0 ? bar(sound) : bar(rest(step), sound);
            var warnings = PARSER.parse(json, request).warnings();
            assertEquals(accents.contains(String.valueOf(step)) ? List.of(ACCENT_NON_CHORD) : List.of(),
                    warnings.stream().map(MelodyDiagnostic::code).toList(), "step " + step);
        }
    }
}
