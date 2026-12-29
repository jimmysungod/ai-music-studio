package com.aimusic.backend.validation;

import com.aimusic.backend.dto.MelodyRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.util.List;

public final class MelodySchema {
    public static final String VERSION = "1.0.0";
    private static final JsonNode INPUT = load("melody-request-v1");
    private static final JsonNode OUTPUT = load("melody-v1");

    private MelodySchema() {}

    static JsonNode request() {
        return INPUT.deepCopy();
    }

    public static JsonNode definition() {
        return OUTPUT.deepCopy();
    }

    public static JsonNode forGeneration(MelodyRequest request, List<List<List<Integer>>> byMeasure) {
        int count = request.context().measureCount();
        var format = definition();
        var measures = (ObjectNode) format.at("/properties/measures");
        measures.put("minItems", count).put("maxItems", count);
        var bar = (ObjectNode) measures.get("items");
        var choices = pitchChoices(bar.at("/properties/events/items/anyOf"), request.range());
        if (byMeasure.stream().allMatch(byMeasure.getFirst()::equals)) {
            constrainBar(bar, choices, byMeasure.getFirst());
        } else {
            measures.remove("items");
            var tuple = measures.putArray("prefixItems");
            for (var patterns : byMeasure) {
                var copy = bar.deepCopy();
                constrainBar(copy, choices, patterns);
                tuple.add(copy);
            }
        }
        return format;
    }

    private static void constrainBar(ObjectNode bar, ObjectNode choices, List<List<Integer>> patterns) {
        var fields = (ObjectNode) bar.get("properties");
        var rhythms = fields.putObject("events").putArray("anyOf");
        for (var pattern : patterns) {
            var tuple = rhythms.addObject().put("type", "array")
                    .put("minItems", pattern.size()).put("maxItems", pattern.size()).putArray("prefixItems");
            for (int steps : pattern) {
                var event = choices.deepCopy();
                for (var option : event.get("anyOf")) {
                    ((ObjectNode) option.get("properties")).putObject("steps").put("const", steps);
                }
                tuple.add(event);
            }
        }
    }

    private static ObjectNode pitchChoices(JsonNode variants, MelodyRequest.Range range) {
        var result = JsonMapper.shared().createObjectNode();
        var options = result.putArray("anyOf");
        var note = variants.get(0);
        var octaves = note.at("/properties/octave");
        for (int octave = octaves.get("minimum").intValue(); octave <= octaves.get("maximum").intValue(); octave++) {
            var option = note.deepCopy();
            var properties = (ObjectNode) option.get("properties");
            var names = properties.putObject("pitchClass").put("type", "string").putArray("enum");
            for (var name : note.at("/properties/pitchClass/enum")) {
                var pitch = ChordProgressionValidator.pitch(name.asString());
                // Preserve written octave at B# and Cb instead of reducing modulo 12.
                int midi = 12 * (octave + 1) + pitch.name().semitones() + pitch.accidental().semitones();
                if (midi >= range.lowMidi() && midi <= range.highMidi()) names.add(name.asString());
            }
            if (!names.isEmpty()) {
                properties.putObject("octave").put("const", octave);
                options.add(option);
            }
        }
        options.add(variants.get(1).deepCopy());
        return result;
    }

    private static JsonNode load(String name) {
        try (var stream = MelodySchema.class.getResourceAsStream("/schema/" + name + ".schema.json")) {
            if (stream == null) throw new IllegalStateException("Missing schema " + name);
            return StrictMusicJson.MAPPER.readTree(stream);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load schema " + name, e);
        }
    }
}
