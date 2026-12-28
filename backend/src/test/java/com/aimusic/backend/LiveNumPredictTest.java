package com.aimusic.backend;

import com.aimusic.backend.dto.LyricsResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "RUN_NUM_PREDICT_STUDY", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://localhost:11434",
        "ollama.model=qwen3:4b-instruct"
})
class LiveNumPredictTest {
    @Test
    void compareLimits(@Value("${local.server.port}") int port) throws IOException {
        var client = RestClient.create("http://127.0.0.1:" + port);
        var output = Files.createDirectories(Path.of("target", "num-predict-study"));
        var mapper = JsonMapper.builder().build();
        generate(client, 1, 32);
        for (int seed : new int[]{42, 123, 2026}) {
            for (int limit : new int[]{32, 64, 128, 256, 512, 1024}) {
                var entity = generate(client, seed, limit);
                var result = entity.getBody();
                EvaluationSample.write(output.resolve(limit + "-" + seed + ".json"),
                        mapper.writeValueAsString(result), EvaluationSample.templateOf(entity));
                var stats = result.generation();
                assertNotNull(stats);
                assertNotNull(stats.truncated());
                assertTrue(stats.evalCount() > 0 && stats.evalCount() <= limit);
                assertTrue(stats.tokensPerSecond() > 0);
            }
        }
    }

    private ResponseEntity<LyricsResponse> generate(RestClient client, int seed, int limit) {
        var request = Map.of("theme", "雨後的希望", "genre", "流行音樂", "mood", "溫暖、充滿盼望",
                "language", "繁體中文", "temperature", 1.0, "topK", 20, "topP", 0.5,
                "seed", seed, "numPredict", limit);
        var entity = client.post().uri("/api/lyrics/generate").body(request)
                .retrieve().toEntity(LyricsResponse.class);
        var result = entity.getBody();
        assertNotNull(result);
        assertEquals("qwen3:4b-instruct", result.model());
        assertFalse(result.lyrics().isBlank());
        return entity;
    }
}
