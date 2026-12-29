package com.aimusic.backend;

import com.aimusic.backend.dto.ChordDiagnostic;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.InvalidChordException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.aimusic.backend.dto.ChordDiagnostic.Code.*;
import static org.junit.jupiter.api.Assertions.*;

class ChordProgressionContractTest {
    private static final ChordProgressionParser PARSER = new ChordProgressionParser();
    private static final JsonMapper JSON = JsonMapper.shared();
    private static String request;
    private static String response;

    @BeforeAll
    static void loadContractExamples() throws IOException {
        var fence = "```";
        var blocks = Files.readString(Path.of("../docs/M06_CHORD_CONTRACT.md")).split(fence + "json");
        request = blocks[1].split(fence)[0].trim();
        response = JSON.readTree(blocks[2].split(fence)[0]).toString();
    }

    private String edit(String json, String parent, String field, Object value) {
        var tree = JSON.readTree(json);
        ((ObjectNode) tree.at(parent)).set(field, JSON.valueToTree(value));
        return tree.toString();
    }

    private ChordDiagnostic failure(String input) {
        var context = PARSER.parseRequest(request);
        return assertThrows(InvalidChordException.class, () -> PARSER.parse(input, context)).diagnostic();
    }

    @Test
    void roundTripsDocumentedProgression() {
        var result = PARSER.parse(response, PARSER.parseRequest(request));
        assertEquals(List.of(), result.warnings());
        assertEquals(JSON.readTree(response), JSON.valueToTree(result.progression()));
        assertThrows(UnsupportedOperationException.class, () -> result.progression().measures().clear());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "{", "{} {}", "{\"key\":1,\"key\":2}"})
    void rejectsMalformedInputWithoutEchoingContent(String input) {
        assertEquals(new ChordDiagnostic(INVALID_JSON, ""), failure(input));
        var error = assertThrows(InvalidChordException.class, () -> PARSER.parseRequest(input));
        assertEquals("INVALID_JSON", error.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "[]", "{}", "{\"measures\":[]}", "{\"measures\":[{\"chords\":[]}]}"})
    void rejectsWrongShape(String input) {
        assertEquals(INVALID_SCHEMA, failure(input).code());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "2147483648", "\"2\"", "2.0", "1.5", "null", "true"})
    void requiresPositiveIntegerTokens(String units) {
        assertEquals(new ChordDiagnostic(INVALID_SCHEMA, "/measures/0/chords/0/units"),
                failure(response.replaceFirst("\"units\":2", "\"units\":" + units)));
    }

    @Test
    void rejectsInvalidNamesExtraFieldsMissingBassAndUnsupportedQuality() {
        assertEquals("/measures/0/chords/0/quality", failure(response.replace("MAJOR", "DOMINANT7")).path());
        assertEquals(INVALID_SCHEMA, failure(response.replace("\"C\"", "\"C\\n\"")).code());
        assertEquals(INVALID_SCHEMA, failure(response.replace("\"C\"", "\"C##\"")).code());
        assertEquals(INVALID_SCHEMA, failure(response.replace("\"bass\":\"E\",", "")).code());
        assertEquals(INVALID_SCHEMA, failure(response.replace("\"units\":", "\"x\":0,\"units\":")).code());
        var bar = JSON.readTree(response).get("measures").get(0);
        var entry = bar.get("chords").get(0).toString();
        assertEquals("/measures/0/chords", failure(response.replace(entry, entry + "," + entry)).path());
    }

    @Test
    void validatesRequest() {
        for (String input : List.of(edit(request, "/key", "mode", "OTHER"), edit(request, "/key", "tonic", "H"),
                edit(request, "", "measureCount", 9), edit(request, "", "measureCount", 2.0),
                edit(request, "/meter", "numerator", 0))) {
            assertEquals(INVALID_SCHEMA, assertThrows(InvalidChordException.class,
                    () -> PARSER.parseRequest(input)).diagnostic().code());
        }
        assertEquals(new ChordDiagnostic(INVALID_METER, "/meter/denominator"),
                assertThrows(InvalidChordException.class, () -> PARSER.parseRequest(
                        edit(request, "/meter", "denominator", 3))).diagnostic());
    }

    @Test
    void reportsCountBassAndCapacityAtTheirSource() {
        var one = JSON.readTree(response).get("measures").get(0);
        assertEquals(new ChordDiagnostic(MEASURE_COUNT_MISMATCH, "/measures", 2L, 1L),
                failure("{\"measures\":[" + one + "]}"));
        assertEquals(new ChordDiagnostic(INVALID_BASS, "/measures/0/chords/0/bass"),
                failure(response.replace("\"E\"", "\"D\"")));
        assertEquals(new ChordDiagnostic(MEASURE_OVERFLOW, "/measures/0/chords/1/units", 4L, 5L),
                failure(edit(response, "/measures/0/chords/1", "units", 3)));
        assertEquals(new ChordDiagnostic(MEASURE_UNDERFULL, "/measures/1/chords", 4L, 3L),
                failure(response.replace("units\":4", "units\":3")));
        assertEquals(2147483649L, failure(edit(response, "/measures/0/chords/1", "units", Integer.MAX_VALUE)).actual());
    }

    @Test
    void rejectsNineMeasuresBeforeComparingWithRequest() {
        var bar = JSON.readTree(response).get("measures").get(0);
        var input = edit(response, "", "measures", java.util.Collections.nCopies(9, bar));
        assertEquals(new ChordDiagnostic(INVALID_SCHEMA, "/measures"), failure(input));
    }

    @Test
    void stopsAtFirstOverflow() {
        assertEquals(new ChordDiagnostic(MEASURE_OVERFLOW, "/measures/0/chords/0/units", 4L, 5L),
                failure(edit(response, "/measures/0/chords/0", "units", 5)));
    }

    @Test
    void warnsOnceForBorrowedChordEvenWhenRootIsDiatonic() {
        var borrowed = response.replace("\"G\"", "\"D\"");
        var result = PARSER.parse(borrowed, PARSER.parseRequest(request));
        assertEquals(List.of(new ChordDiagnostic(OUT_OF_KEY, "/measures/1/chords/0")), result.warnings());
        assertEquals(JSON.readTree(borrowed), JSON.valueToTree(result.progression()));
    }

    @Test
    void preservesEnharmonicSpellingInCompoundMeter() {
        var minor = edit(request, "/key", "mode", "NATURAL_MINOR");
        var sharp = edit(minor, "/key", "tonic", "C#");
        var context = PARSER.parseRequest(edit(edit(sharp, "/meter", "numerator", 6), "/meter", "denominator", 8));
        var input = response.replace("units\":2", "units\":3").replace("units\":4", "units\":6")
                .replace("\"C\"", "\"C#\"").replace("\"E\"", "\"Db\"");
        assertEquals(JSON.readTree(input), JSON.valueToTree(PARSER.parse(input, context).progression()));
    }
}
