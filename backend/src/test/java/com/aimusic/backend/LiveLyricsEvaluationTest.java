package com.aimusic.backend;

import com.aimusic.backend.dto.LyricsResponse;
import com.aimusic.backend.dto.SongLanguage;
import com.aimusic.backend.prompt.LyricsPromptTemplate;
import com.aimusic.backend.validation.LyricsStructureValidator;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://localhost:11434",
        "ollama.model=" + LyricsEvaluationCases.MODEL
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LiveLyricsEvaluationTest {
    private final String runId = UUID.randomUUID().toString();
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Value("${local.server.port}")
    private int port;

    @ParameterizedTest
    @EnabledIfEnvironmentVariable(named = "RUN_LYRICS_EVALUATION", matches = "true")
    @MethodSource("com.aimusic.backend.LyricsEvaluationCases#examples")
    void recordsSample(LyricsEvaluationCases.Example example) throws IOException {
        recordSample(example, Path.of("target", "lyrics-evaluation-study", runId), false);
    }

    @ParameterizedTest
    @EnabledIfEnvironmentVariable(named = "RUN_TEMPERATURE_COMPARISON", matches = "true")
    @MethodSource("com.aimusic.backend.LyricsEvaluationCases#temperatureComparison")
    void comparesTemperature(LyricsEvaluationCases.Example example) throws IOException {
        var directory = Path.of("target", "temperature-comparison-study",
                runId, example.request().temperature().toString());
        recordSample(example, directory, true);
    }

    private void recordSample(LyricsEvaluationCases.Example example, Path directory, boolean evaluate) throws IOException {
        var entity = RestClient.create("http://127.0.0.1:" + port)
                .post().uri("/api/lyrics/generate").body(example.request())
                .retrieve().toEntity(LyricsResponse.class);
        assertEquals(200, entity.getStatusCode().value());
        var result = entity.getBody();
        assertNotNull(result);
        assertEquals(LyricsEvaluationCases.MODEL, result.model());
        assertFalse(result.lyrics().isBlank());
        var template = EvaluationSample.templateOf(entity);
        var language = SongLanguage.fromLabel(example.request().language());
        assertEquals(LyricsPromptTemplate.forLanguage(language).reference(), template);
        var sample = new LinkedHashMap<String, Object>();
        sample.put("suite", LyricsEvaluationCases.SUITE);
        sample.put("caseId", example.id());
        sample.put("request", example.request());
        sample.put("template", template);
        sample.put("result", result);
        if (evaluate) sample.put("report", new LyricsStructureValidator().validate(language, result.lyrics()));
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(example.id() + ".json"), mapper.writeValueAsString(sample));
        System.out.printf("EVAL %s %s@%s %s%n", example.id(), template.id(), template.version(), directory);
    }
}
