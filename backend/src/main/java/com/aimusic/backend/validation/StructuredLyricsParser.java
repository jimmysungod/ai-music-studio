package com.aimusic.backend.validation;

import com.aimusic.backend.dto.StructuredLyrics;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import static com.aimusic.backend.validation.InvalidLyricsException.Reason.INVALID_JSON;

@Component
public final class StructuredLyricsParser {
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();
    private final StructuredLyricsValidator validator;

    public StructuredLyricsParser(StructuredLyricsValidator validator) {
        this.validator = validator;
    }

    public StructuredLyrics parse(String response) {
        if (response == null || response.isBlank()) {
            throw new InvalidLyricsException(INVALID_JSON);
        }
        try {
            var root = mapper.readTree(response);
            validator.validateShape(root);
            var song = mapper.treeToValue(root, StructuredLyrics.class);
            validator.validateSong(song);
            return song;
        } catch (JacksonException e) {
            // Parser messages may include excerpts from the user's lyrics.
            throw new InvalidLyricsException(INVALID_JSON);
        }
    }
}
