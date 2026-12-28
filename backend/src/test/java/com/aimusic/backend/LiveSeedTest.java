package com.aimusic.backend;

import com.aimusic.backend.dto.LyricsResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "RUN_SEED_STUDY", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://localhost:11434",
        "ollama.model=qwen3:4b-instruct"
})
class LiveSeedTest {
    private record Sample(Integer seed, double temperature) {}

    @Test
    void compareSamplingThroughApi(@Value("${local.server.port}") int port) throws IOException {
        var client = RestClient.create("http://127.0.0.1:" + port);
        var output = Files.createDirectories(Path.of("target", "seed-study"));
        var fixed = new Sample(42, 1.0);
        var automatic = new Sample(null, 1.0);
        var zero = new Sample(0, 1.0);
        compare(client, output, "fixed", List.of(fixed, fixed, fixed));
        compare(client, output, "different", List.of(fixed, new Sample(123, 1.0), new Sample(2026, 1.0)));
        compare(client, output, "automatic", List.of(automatic, automatic, automatic));
        compare(client, output, "temperature", List.of(new Sample(42, 0.3), fixed, new Sample(42, 1.3)));
        compare(client, output, "zero", List.of(zero, zero, zero));
    }

    private void compare(RestClient client, Path output, String group, List<Sample> samples) throws IOException {
        var texts = new HashSet<String>();
        int index = 0;
        for (var sample : samples) {
            var request = new HashMap<String, Object>(Map.of(
                    "theme", "雨後的希望", "genre", "流行音樂", "mood", "溫暖、充滿盼望", "language", "繁體中文",
                    "temperature", sample.temperature(), "topK", 20, "topP", 0.5));
            if (sample.seed() != null) request.put("seed", sample.seed());
            var entity = client.post().uri("/api/lyrics/generate").body(request)
                    .retrieve().toEntity(LyricsResponse.class);
            var response = entity.getBody();
            assertNotNull(response);
            assertEquals("qwen3:4b-instruct", response.model());
            assertFalse(response.lyrics().isBlank());
            texts.add(response.lyrics());
            EvaluationSample.write(output.resolve(group + "-" + (++index) + ".txt"),
                    response.lyrics(), EvaluationSample.templateOf(entity));
        }
        System.out.printf("SEED %s distinct=%d/%d%n", group, texts.size(), samples.size());
    }
}
