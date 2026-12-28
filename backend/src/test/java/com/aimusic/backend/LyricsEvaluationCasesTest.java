package com.aimusic.backend;

import com.aimusic.backend.prompt.LyricsPromptBuilder;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LyricsEvaluationCasesTest {
    @Test
    void coversEveryScenarioAndLanguageOnceWithFixedOptions() {
        var builder = new LyricsPromptBuilder();
        var expected = new HashSet<String>();
        for (String scene : List.of("rain", "station", "stage")) {
            for (String language : List.of("zh-Hant", "en", "ja")) {
                expected.add(scene + "-" + language);
            }
        }
        var genres = new HashSet<String>();
        for (var example : LyricsEvaluationCases.examples().toList()) {
            assertTrue(expected.remove(example.id()), example.id());
            var request = example.request();
            genres.add(request.genre());
            var template = builder.build(request).template();
            assertEquals("lyrics-" + example.id().split("-", 2)[1], template.id());
            assertEquals(List.of(0.7, 20, 0.8, 42, 512, 4096), List.of(request.temperature(),
                    request.topK(), request.topP(), request.seed(), request.numPredict(), request.numCtx()));
        }
        assertTrue(expected.isEmpty(), expected::toString);
        assertEquals(Set.of("流行音樂", "民謠", "搖滾"), genres);
    }
}
