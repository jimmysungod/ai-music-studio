package com.aimusic.backend.validation;

import com.aimusic.backend.dto.LyricSection;
import com.aimusic.backend.dto.StructuredLyrics;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static com.aimusic.backend.validation.InvalidLyricsException.Reason.*;

@Component
public final class StructuredLyricsValidator {
    private static final List<String> ORDER = List.of("verse", "chorus", "verse", "chorus", "bridge");
    private final Schema schema = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(LyricsSchema.definition());

    void validateShape(JsonNode root) {
        if (!schema.validate(root).isEmpty()) {
            throw new InvalidLyricsException(INVALID_SCHEMA);
        }
    }

    void validateSong(StructuredLyrics song) {
        var sections = song.sections();
        if (song.title().isBlank() || sections.stream().flatMap(s -> s.lines().stream()).anyMatch(String::isBlank)) {
            throw new InvalidLyricsException(BLANK_TEXT);
        }
        if (!ORDER.equals(sections.stream().map(LyricSection::type).toList())) {
            throw new InvalidLyricsException(INVALID_ORDER);
        }
        if (!strippedLines(sections.get(1)).equals(strippedLines(sections.get(3)))) {
            throw new InvalidLyricsException(CHORUS_MISMATCH);
        }
    }

    private static List<String> strippedLines(LyricSection section) {
        return section.lines().stream().map(String::strip).toList();
    }
}
