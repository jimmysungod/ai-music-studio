package com.aimusic.backend;

import com.aimusic.backend.dto.LyricsRequest;

import java.util.List;
import java.util.stream.Stream;

final class LyricsEvaluationCases {
    static final String MODEL = "qwen3:4b-instruct";
    static final String SUITE = "lyrics-baseline-v1";

    record Scenario(String id, String theme, String genre, String mood) {}
    record Language(String code, String label) {}
    record Example(String id, LyricsRequest request) {}

    private static final List<Scenario> SCENARIOS = List.of(
            new Scenario("rain", "雨後的希望", "流行音樂", "溫暖、充滿盼望"),
            new Scenario("station", "在末班車站與老朋友道別", "民謠", "不捨、平靜"),
            new Scenario("stage", "演出失敗後再次走上舞台", "搖滾", "緊張、堅定")
    );
    private static final List<Language> LANGUAGES = List.of(
            new Language("zh-Hant", "繁體中文"),
            new Language("en", "English"),
            new Language("ja", "日本語")
    );

    private LyricsEvaluationCases() {}

    static Stream<Example> examples() {
        return examples(0.7);
    }

    static Stream<Example> temperatureComparison() {
        return Stream.of(0.3, 0.7, 1.0).flatMap(LyricsEvaluationCases::examples);
    }

    private static Stream<Example> examples(double temperature) {
        return SCENARIOS.stream().flatMap(scene -> LANGUAGES.stream().map(language ->
                new Example(scene.id() + "-" + language.code(), new LyricsRequest(
                        scene.theme(), scene.genre(), scene.mood(), language.label(),
                        temperature, 20, 0.8, 42, 512, 4096))));
    }
}
