package com.aimusic.backend;

import com.aimusic.backend.validation.InvalidLyricsException;
import com.aimusic.backend.validation.StructuredLyricsParser;
import com.aimusic.backend.validation.StructuredLyricsValidator;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.aimusic.backend.validation.InvalidLyricsException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;

class StructuredLyricsContractTest {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();
    private static final Path DOCS = Path.of("../docs");
    private static final StructuredLyricsParser PARSER = new StructuredLyricsParser(new StructuredLyricsValidator());
    private static Schema schema;

    @BeforeAll
    static void loadSchema() {
        var definition = JSON.readTree(StructuredLyricsContractTest.class.getResourceAsStream("/schema/lyrics-v1.schema.json"));
        assertEquals("https://json-schema.org/draft/2020-12/schema", definition.get("$schema").asString());
        schema = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(definition);
    }

    private static ObjectNode sample(String language) throws IOException {
        if ("zh-Hant".equals(language)) {
            String doc = Files.readString(DOCS.resolve("M04_LYRICS_CONTRACT.md"));
            String fence = "```";
            return (ObjectNode) JSON.readTree(doc.split(fence + "json", 2)[1].split(fence, 2)[0]);
        }
        try (var input = StructuredLyricsContractTest.class.getResourceAsStream("/lyrics-v1/" + language + ".json")) {
            return (ObjectNode) JSON.readTree(input);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"zh-Hant", "en", "ja"})
    void acceptsExamples(String language) throws IOException {
        var song = sample(language);
        assertEquals(List.of(), schema.validate(song));
        assertEquals(song, JSON.valueToTree(PARSER.parse(song.toString())));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "{\"title\":", "{\"title\":\"A\",\"title\":\"B\"}", "{} {}", "~~~json\n{}\n~~~"})
    void rejectsMalformedInputBeforeSchema(String input) {
        assertRejected(input, INVALID_JSON);
    }

    @ParameterizedTest
    @ValueSource(strings = {"required:title", "required:sections", "required:type", "required:lines",
            "additionalProperties:root", "additionalProperties:section", "type:null", "type:number",
            "type:lines", "enum:unknown", "minLength:title", "minLength:line", "pattern:title",
            "pattern:line", "pattern:trailing", "minItems:sections", "maxItems:sections",
            "minItems:lines", "maxItems:lines"})
    void rejectsSingleViolation(String testCase) throws IOException {
        var song = sample("en");
        var sections = song.withArray("sections");
        var section = (ObjectNode) sections.get(0);
        var lines = section.withArray("lines");
        switch (testCase) {
            case "required:title" -> song.remove("title");
            case "required:sections" -> song.remove("sections");
            case "required:type" -> section.remove("type");
            case "required:lines" -> section.remove("lines");
            case "additionalProperties:root" -> song.put("model", "unexpected");
            case "additionalProperties:section" -> section.put("extra", true);
            case "type:null" -> song.putNull("title");
            case "type:number" -> lines.set(0, JSON.valueToTree(42));
            case "type:lines" -> section.put("lines", "text");
            case "enum:unknown" -> section.put("type", "intro");
            case "minLength:title" -> song.put("title", "");
            case "minLength:line" -> lines.set(0, JSON.valueToTree(""));
            case "pattern:title" -> song.put("title", "a\rb");
            case "pattern:line" -> lines.set(0, JSON.valueToTree("a\u2028b"));
            case "pattern:trailing" -> song.put("title", "a\n");
            case "minItems:sections" -> sections.remove(0);
            case "maxItems:sections" -> sections.add(section.deepCopy());
            case "minItems:lines" -> lines.remove(0);
            case "maxItems:lines" -> lines.add("extra");
            default -> throw new AssertionError(testCase);
        }
        var errors = schema.validate(song);
        assertTrue(errors.stream().anyMatch(e -> e.getKeyword().equals(testCase.split(":")[0])), errors::toString);
        assertRejected(song.toString(), INVALID_SCHEMA);
    }

    @ParameterizedTest
    @ValueSource(strings = {"blankTitle", "blankLine", "order", "chorus"})
    void schemaAloneCannotEnforceSongRules(String violation) throws IOException {
        var song = sample("ja");
        var sections = song.withArray("sections");
        switch (violation) {
            case "blankTitle" -> song.put("title", " ");
            case "blankLine" -> sections.get(0).withArray("lines").set(0, JSON.valueToTree("　"));
            case "order" -> sections.add(sections.remove(0));
            case "chorus" -> sections.get(3).withArray("lines").set(0, JSON.valueToTree("別の歌詞"));
        }
        assertEquals(List.of(), schema.validate(song));
        assertRejected(song.toString(), switch (violation) {
            case "order" -> INVALID_ORDER;
            case "chorus" -> CHORUS_MISMATCH;
            default -> BLANK_TEXT;
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "[]", "42"})
    void rejectsNonObjectRoots(String input) {
        assertRejected(input, INVALID_SCHEMA);
    }

    @Test
    void comparesStrippedChorusWithoutEditingOrExposingMutableLists() throws IOException {
        var song = sample("en");
        var lines = song.get("sections").get(3).withArray("lines");
        String original = "  " + lines.get(0).asString() + "　";
        lines.set(0, JSON.valueToTree(original));
        var result = PARSER.parse(song.toString());
        assertEquals(original, result.sections().get(3).lines().getFirst());
        assertThrows(UnsupportedOperationException.class, () -> result.sections().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.sections().getFirst().lines().clear());
    }

    private static void assertRejected(String input, InvalidLyricsException.Reason reason) {
        var failure = assertThrows(InvalidLyricsException.class, () -> PARSER.parse(input));
        assertEquals(reason, failure.reason());
        assertEquals(reason.name(), failure.getMessage());
        assertNull(failure.getCause());
    }
}
