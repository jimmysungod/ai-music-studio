package com.aimusic.backend.validation;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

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
