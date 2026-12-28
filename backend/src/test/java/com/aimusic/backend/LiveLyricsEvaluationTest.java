package com.aimusic.backend;

import com.aimusic.backend.dto.LyricsResponse;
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
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "RUN_LYRICS_EVALUATION", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://localhost:11434",
        "ollama.model=" + LyricsEvaluationCases.MODEL
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LiveLyricsEvaluationTest {
    private final Path output = Path.of("target", "lyrics-evaluation-study", UUID.randomUUID().toString());
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Value("${local.server.port}")
    private int port;

    @ParameterizedTest
    @MethodSource("com.aimusic.backend.LyricsEvaluationCases#examples")
    void recordsSample(LyricsEvaluationCases.Example example) throws IOException {
        var entity = RestClient.create("http://127.0.0.1:" + port)
                .post().uri("/api/lyrics/generate").body(example.request())
                .retrieve().toEntity(LyricsResponse.class);
        assertEquals(200, entity.getStatusCode().value());
        var result = entity.getBody();
        assertNotNull(result);
        assertEquals(LyricsEvaluationCases.MODEL, result.model());
        assertFalse(result.lyrics().isBlank());
        var template = EvaluationSample.templateOf(entity);
        var sample = Map.of("suite", LyricsEvaluationCases.SUITE, "caseId", example.id(),
                "request", example.request(), "template", template, "result", result);
        Files.createDirectories(output);
        Files.writeString(output.resolve(example.id() + ".json"), mapper.writeValueAsString(sample));
        System.out.printf("EVAL %s %s@%s %s%n", example.id(), template.id(), template.version(), output);
    }
}
