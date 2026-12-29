package com.aimusic.backend.validation;

import com.aimusic.backend.music.Chord;
import com.aimusic.backend.music.ChordQuality;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.List;

public final class ChordSchema {
    public static final String VERSION = "1.0.0";
    private static final JsonNode REQUEST = load("chord-request-v1");
    private static final JsonNode PROGRESSION = load("chord-progression-v1");
    private static final ObjectNode VOICINGS = voicings(PROGRESSION.at("/properties/measures/items/properties/chords/items"));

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
        var choices = properties.putObject("chords").putArray("anyOf");
        for (var pattern : patterns) {
            var array = choices.addObject().put("type", "array")
                    .put("minItems", pattern.size()).put("maxItems", pattern.size());
            var tuple = array.putArray("prefixItems");
            for (int units : pattern) {
                var options = VOICINGS.deepCopy();
                for (var variant : options.get("anyOf")) {
                    ((ObjectNode) variant.get("properties")).putObject("units").put("const", units);
                }
                tuple.add(options);
            }
        }
        return format;
    }

    // Link bass choices to the selected triad while keeping chromatic roots available.
    private static ObjectNode voicings(JsonNode entry) {
        var result = JsonMapper.shared().createObjectNode();
        var variants = result.putArray("anyOf");
        var names = entry.at("/properties/root/enum");
        for (var name : names) {
            var root = ChordProgressionValidator.pitch(name.asString());
            for (var quality : ChordQuality.values()) {
                var chord = new Chord(root, quality);
                var variant = variants.addObject();
                variant.put("type", "object").put("additionalProperties", false);
                variant.set("required", entry.get("required").deepCopy());
                var fields = variant.putObject("properties");
                fields.putObject("root").put("const", name.asString());
                fields.putObject("quality").put("const", quality.name());
                var bass = fields.putObject("bass").putArray("enum");
                for (var tone : names) {
                    if (chord.contains(ChordProgressionValidator.pitch(tone.asString()))) {
                        bass.add(tone.asString());
                    }
                }
            }
        }
        return result;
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
