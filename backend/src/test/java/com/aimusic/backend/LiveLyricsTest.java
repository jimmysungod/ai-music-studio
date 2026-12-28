package com.aimusic.backend;

import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.LyricsResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "RUN_LIVE_LYRICS", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://localhost:11434",
        "ollama.model=qwen3:4b-instruct"
})
class LiveLyricsTest {

    @Test
    void generateInThreeLanguages(@Value("${local.server.port}") int port) {
        var client = RestClient.create("http://127.0.0.1:" + port);
        for (String language : new String[]{"繁體中文", "English", "日本語"}) {
            var request = new LyricsRequest("雨後的希望", "流行音樂", "溫暖、充滿盼望", language);
            long start = System.nanoTime();
            var result = client.post().uri("/api/lyrics/generate").body(request)
                    .retrieve().toEntity(LyricsResponse.class);
            long millis = (System.nanoTime() - start) / 1_000_000;
            assertEquals(200, result.getStatusCode().value());
            var body = result.getBody();
            assertNotNull(body);
            assertEquals("qwen3:4b-instruct", body.model());
            assertFalse(body.lyrics().isBlank());
            var template = EvaluationSample.templateOf(result);
            System.out.printf("LIVE %s %d ms %s@%s%n%s%n", language, millis,
                    template.id(), template.version(), body.lyrics());
        }
    }
}
