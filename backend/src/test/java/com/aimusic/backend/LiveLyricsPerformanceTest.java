package com.aimusic.backend;

import com.aimusic.backend.dto.GenerationStats;
import com.aimusic.backend.dto.LyricsResponse;
import com.aimusic.backend.dto.TemplateRef;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "RUN_LYRICS_PERFORMANCE", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://localhost:11434",
        "ollama.model=" + LyricsEvaluationCases.MODEL
})
class LiveLyricsPerformanceTest {
    private final RestClient ollama = RestClient.create("http://localhost:11434");

    record Measurement(String phase, LyricsEvaluationCases.Example example, Instant startedAt,
                       Boolean loadedBefore, long apiDurationNs, String model, TemplateRef template,
                       GenerationStats generation) {}

    private Boolean loadedBefore() {
        try {
            var status = ollama.get().uri("/api/ps").retrieve().body(JsonNode.class);
            if (status == null || !status.path("models").isArray()) return null;
            for (var model : status.get("models")) {
                if (LyricsEvaluationCases.MODEL.equals(model.path("name").asString())) return true;
            }
            return false;
        } catch (RestClientException ex) {
            return null;
        }
    }

    private Measurement measure(RestClient client, String phase, LyricsEvaluationCases.Example example) {
        var loaded = loadedBefore();
        var started = Instant.now();
        long start = System.nanoTime();
        var entity = client.post().uri("/api/lyrics/generate").body(example.request())
                .retrieve().toEntity(LyricsResponse.class);
        long elapsed = System.nanoTime() - start;
        assertEquals(200, entity.getStatusCode().value());
        var result = entity.getBody();
        assertNotNull(result);
        assertEquals(LyricsEvaluationCases.MODEL, result.model());
        assertFalse(result.lyrics().isBlank());
        return new Measurement(phase, example, started, loaded, elapsed, result.model(),
                EvaluationSample.templateOf(entity), result.generation());
    }

    @Test
    void measureFirstBatchAndRepeat(@Value("${local.server.port}") int port) throws IOException {
        var client = RestClient.create("http://127.0.0.1:" + port);
        var cases = new ArrayList<>(LyricsEvaluationCases.examples().toList());
        // Separate the identical requests to reduce immediate prompt reuse.
        var probe = cases.removeFirst();
        cases.add(cases.size() / 2, probe);
        var rows = new ArrayList<Measurement>();
        rows.add(measure(client, "first", probe));
        for (var example : cases) rows.add(measure(client, "batch", example));
        rows.add(measure(client, "repeat", probe));

        var output = Files.createDirectories(Path.of("target", "lyrics-performance-study"));
        var file = output.resolve(UUID.randomUUID() + ".json");
        Files.writeString(file, JsonMapper.builder().build().writerWithDefaultPrettyPrinter()
                .writeValueAsString(rows));
        System.out.println("PERFORMANCE " + file);
    }
}
