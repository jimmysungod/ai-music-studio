package com.aimusic.backend.validation;

import com.networknt.schema.Schema;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

final class StrictMusicJson {
    static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private StrictMusicJson() {}

    static String firstInvalidPath(Schema schema, JsonNode root) {
        var errors = schema.validate(root);
        if (errors.isEmpty()) return null;
        var location = errors.getFirst().getInstanceLocation();
        var pointer = new StringBuilder();
        for (int i = 0; i < location.getNameCount(); i++) {
            pointer.append('/').append(location.getElement(i).toString()
                    .replace("~", "~0").replace("/", "~1"));
        }
        return pointer.toString();
    }

    static boolean isInteger(JsonNode node) {
        return node.isIntegralNumber() && node.canConvertToInt();
    }
}
