package com.aimusic.backend;

import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.prompt.LyricsPromptBuilder;

import java.util.List;

final class LyricsTemplateComparison {
    private static final TemplateRef BASE = new TemplateRef("lyrics-zh-Hant", "1.0.0");
    private static final TemplateRef CANDIDATE = new TemplateRef("lyrics-zh-Hant", "1.1.0");
    private static final String GUIDANCE = """
            每行用兩個短語合成一句，前半句五個漢字，後半句五個漢字，中間用全形逗號隔開。
            節奏示例「紙船穿過橋，星光落滿河」只示範字數，請另寫符合主題的意象。
            一行要寫完前後兩半，逗號後不要換行。不要輸出字數或檢查過程。
            """;

    record Trial(LyricsEvaluationCases.Example example, int round, int position, GenerationPrompt prompt) {}

    private LyricsTemplateComparison() {}

    static List<Trial> trials() {
        var builder = new LyricsPromptBuilder();
        return LyricsEvaluationCases.examples()
                .filter(example -> example.request().language().equals("繁體中文"))
                .flatMap(example -> {
                    var base = builder.build(example.request());
                    if (!BASE.equals(base.template())) {
                        throw new IllegalStateException("正式模板已變更，請重新確認比較基準");
                    }
                    var candidate = new GenerationPrompt(base.system() + GUIDANCE, base.user(), CANDIDATE);
                    return List.of(new Trial(example, 1, 1, base), new Trial(example, 1, 2, candidate),
                            new Trial(example, 2, 1, candidate), new Trial(example, 2, 2, base)).stream();
                }).toList();
    }
}
