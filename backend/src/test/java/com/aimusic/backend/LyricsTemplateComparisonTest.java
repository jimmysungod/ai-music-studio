package com.aimusic.backend;

import com.aimusic.backend.prompt.LyricsPromptBuilder;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class LyricsTemplateComparisonTest {
    @Test
    void pairsOnlyChineseCasesAndReversesOrderWithoutChangingProductionPrompts() {
        var builder = new LyricsPromptBuilder();
        var groups = LyricsTemplateComparison.trials().stream()
                .collect(Collectors.groupingBy(trial -> trial.example().id()));
        assertEquals(3, groups.size());
        for (var example : LyricsEvaluationCases.examples().toList()) {
            var base = builder.build(example.request());
            assertEquals("1.0.0", base.template().version());
            if (!example.id().endsWith("-zh-Hant")) {
                assertFalse(groups.containsKey(example.id()));
                continue;
            }
            var group = groups.get(example.id());
            assertEquals(List.of("1.0.0", "1.1.0", "1.1.0", "1.0.0"),
                    group.stream().map(t -> t.prompt().template().version()).toList());
            for (int i = 0; i < group.size(); i++) {
                var trial = group.get(i);
                assertEquals(i / 2 + 1, trial.round());
                assertEquals(i % 2 + 1, trial.position());
                assertEquals(example, trial.example());
                var prompt = trial.prompt();
                assertEquals(base.user(), prompt.user());
                assertEquals(base.template().id(), prompt.template().id());
                if (prompt.template().equals(base.template())) assertEquals(base, prompt);
                else {
                    assertTrue(prompt.system().startsWith(base.system()));
                    assertTrue(prompt.system().contains("全形逗號"));
                }
            }
            assertEquals(group.get(1).prompt(), group.get(2).prompt());
        }
    }
}
