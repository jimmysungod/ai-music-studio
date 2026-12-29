package com.aimusic.backend.validation;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.List;

public final class ChordSchema {
    public static final String VERSION = "1.0.0";
    private static final JsonNode REQUEST = load("chord-request-v1");
    private static final JsonNode PROGRESSION = load("chord-progression-v1");

    private ChordSchema() {}

    static JsonNode request() {
        return REQUEST.deepCopy();
    }

    public static JsonNode progression() {
        return PROGRESSION.deepCopy();
    }

    /** Constrain only the outgoing copy. The parser checks the original contract and domain rules. */
    public static JsonNode forGeneration(int count, List<List<Integer>> patterns) {
        var format = progression();
        var bars = (ObjectNode) format.at("/properties/measures");
        bars.put("minItems", count).put("maxItems", count);
        var properties = (ObjectNode) bars.at("/items/properties");
        var entry = (ObjectNode) properties.at("/chords/items");
        var choices = properties.putObject("chords").putArray("anyOf");
        for (var pattern : patterns) {
            var array = choices.addObject().put("type", "array")
                    .put("minItems", pattern.size()).put("maxItems", pattern.size());
            var tuple = array.putArray("prefixItems");
            for (int units : pattern) {
                var chord = entry.deepCopy();
                ((ObjectNode) chord.get("properties")).putObject("units").put("const", units);
                tuple.add(chord);
            }
        }
        return format;
    }

    private static JsonNode load(String name) {
        try (var input = ChordSchema.class.getResourceAsStream("/schema/" + name + ".schema.json")) {
            if (input == null) {
                throw new IllegalStateException("Missing schema " + name);
            }
            return JsonMapper.shared().readTree(input);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load schema " + name, e);
        }
    }
}
