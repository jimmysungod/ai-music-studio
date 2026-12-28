package com.aimusic.backend.validation;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

public final class LyricsSchema {
    public static final String VERSION = "1.0.0";
    private static final JsonNode DEFINITION = load();

    private LyricsSchema() {}

    public static JsonNode definition() {
        return DEFINITION.deepCopy();
    }

    private static JsonNode load() {
        try (var input = LyricsSchema.class.getResourceAsStream("/schema/lyrics-v1.schema.json")) {
            if (input == null) {
                throw new IllegalStateException("Missing lyrics v1 schema");
            }
            return JsonMapper.shared().readTree(input);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load lyrics v1 schema", e);
        }
    }
}
