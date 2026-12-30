package com.aimusic.backend.validation;

import com.aimusic.backend.dto.AbcScoreRequest;
import com.aimusic.backend.music.Tempo;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

import java.util.Set;

@Component
public final class AbcScoreRequestParser {
    private static final Set<String> FIELDS = Set.of("request", "melody", "qpm");

    public AbcScoreRequest parse(String body) {
        if (body == null || body.isBlank()) throw new InvalidAbcScoreException("INVALID_JSON", "");
        JsonNode root;
        try {
            root = StrictMusicJson.MAPPER.readTree(body);
        } catch (JacksonException e) {
            throw new InvalidAbcScoreException("INVALID_JSON", "");
        }
        if (!root.isObject()) throw new InvalidAbcScoreException("INVALID_SCHEMA", "");
        if (!root.path("request").isObject()) throw new InvalidAbcScoreException("INVALID_SCHEMA", "/request");
        if (!root.path("melody").isObject()) throw new InvalidAbcScoreException("INVALID_SCHEMA", "/melody");
        if (!FIELDS.containsAll(root.propertyNames())) throw new InvalidAbcScoreException("INVALID_SCHEMA", "");

        var qpm = root.path("qpm");
        if (!StrictMusicJson.isInteger(qpm) || qpm.intValue() < 1) {
            throw new InvalidAbcScoreException("INVALID_TEMPO", "/qpm");
        }
        return new AbcScoreRequest(root.get("request").toString(), root.get("melody").toString(),
                new Tempo(qpm.intValue()));
    }
}
