package com.aimusic.backend;

import com.aimusic.backend.prompt.ChordPromptBuilder;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.ChordSchema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ChordGenerationSchemaTest {
    private final ChordProgressionParser parser = new ChordProgressionParser();
    private final ChordPromptBuilder builder = new ChordPromptBuilder();

    private ChordPromptBuilder.Prepared prepare(int numerator) {
        return builder.prepare(parser.parseRequest("""
                {"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":%d,"denominator":4},"measureCount":1}
                """.formatted(numerator)));
    }

    private JsonNode progression(int... units) {
        var json = JsonMapper.shared().createObjectNode();
        var chords = json.putArray("measures").addObject().putArray("chords");
        for (int value : units) {
            chords.addObject().put("root", "C").put("quality", "MAJOR").put("bass", "C").put("units", value);
        }
        return json;
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 4, 6, 16, 17, Integer.MAX_VALUE})
    void constrainsEveryOfferedPattern(int n) {
        var prepared = prepare(n);
        var choices = prepared.format().at("/properties/measures/items/properties/chords/anyOf");
        assertEquals(n <= 16 ? n : 4, choices.size());
        var schema = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(prepared.format());
        Set<Integer> firstUnits = new HashSet<>();
        for (var choice : choices) {
            var tuple = choice.get("prefixItems");
            int first = tuple.at("/0/anyOf/0/properties/units/const").intValue();
            assertTrue(firstUnits.add(first));
            assertTrue(first > 0 && first <= n);
            var sample = first == n ? progression(n) : progression(first, n - first);
            assertTrue(schema.validate(sample).isEmpty());
        }
        assertTrue(firstUnits.contains(n));
        assertFalse(schema.validate(progression(n, 1)).isEmpty());
        if (n > 1) {
            assertFalse(schema.validate(progression(n - 1)).isEmpty());
        }
        assertEquals(8, ChordSchema.progression().at("/properties/measures/maxItems").intValue());
    }

    @Test
    void tiesBassToRootAndQualityWithoutBanningChromaticChords() {
        var schema = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(prepare(4).format());
        String dMajor = """
                {"measures":[{"chords":[{"root":"D","quality":"MAJOR","bass":"F#","units":4}]}]}
                """;
        var json = JsonMapper.shared();
        assertTrue(schema.validate(json.readTree(dMajor)).isEmpty());
        assertTrue(schema.validate(json.readTree(dMajor.replace("F#", "Gb"))).isEmpty());
        assertFalse(schema.validate(json.readTree(dMajor.replace("MAJOR", "MINOR"))).isEmpty());
        assertFalse(schema.validate(json.readTree(dMajor.replace("F#", "E"))).isEmpty());
        assertTrue(schema.validate(json.readTree(dMajor.replace("MAJOR", "MINOR").replace("F#", "F"))).isEmpty());
    }

    @Test
    void enumeratesEveryPitchSpellingExactlyOnce() {
        var fields = ChordSchema.progression().at("/properties/measures/items/properties/chords/items/properties");
        var names = fields.at("/root/enum");
        assertEquals(names, fields.at("/bass/enum"));
        assertEquals(21, names.size());
        var unique = new HashSet<String>();
        for (var name : names) {
            assertTrue(name.asString().matches("[A-G][#b]?"));
            assertTrue(unique.add(name.asString()));
        }
    }
}
