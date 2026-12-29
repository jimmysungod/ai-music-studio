package com.aimusic.backend.validation;

import tools.jackson.databind.JsonNode;
import java.io.IOException;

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

    private static JsonNode load(String name) {
        try (var stream = MelodySchema.class.getResourceAsStream("/schema/" + name + ".schema.json")) {
            if (stream == null) throw new IllegalStateException("Missing schema " + name);
            return StrictMusicJson.MAPPER.readTree(stream);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load schema " + name, e);
        }
    }
}
