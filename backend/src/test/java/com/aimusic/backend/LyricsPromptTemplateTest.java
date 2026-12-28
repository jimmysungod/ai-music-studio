package com.aimusic.backend;

import com.aimusic.backend.dto.SongLanguage;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.prompt.LyricsPromptTemplate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LyricsPromptTemplateTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "1", "1.0", "01.0.0", "1.0.-1", "1.0.0\ninvalid"})
    void rejectsInvalidVersion(String version) {
        assertThrows(IllegalArgumentException.class, () -> new TemplateRef("lyrics-en", version));
    }

    @ParameterizedTest
    @CsvSource({
            "TRADITIONAL_CHINESE, lyrics-zh-Hant",
            "ENGLISH, lyrics-en",
            "JAPANESE, lyrics-ja"
    })
    void selectsDefaultTemplate(SongLanguage language, String expectedId) {
        assertEquals(expectedId, LyricsPromptTemplate.forLanguage(language).id());
    }

    @ParameterizedTest
    @EnumSource(LyricsPromptTemplate.class)
    void resolvesEachTemplateByUniqueId(LyricsPromptTemplate template) {
        assertSame(template, LyricsPromptTemplate.fromId(template.id()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "unknown", "lyrics-EN", " lyrics-en ", "lyrics-en@1.0.0", "English"})
    void rejectsMissingOrUnknownId(String id) {
        assertThrows(IllegalArgumentException.class, () -> LyricsPromptTemplate.fromId(id));
    }
}
