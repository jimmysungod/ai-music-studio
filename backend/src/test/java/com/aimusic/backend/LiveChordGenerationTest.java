package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.OllamaOptions;
import com.aimusic.backend.dto.OllamaResponse;
import com.aimusic.backend.validation.ChordProgressionParser;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://127.0.0.1:11434",
        "ollama.model=qwen3:4b-instruct"
})
@EnabledIfEnvironmentVariable(named = "RUN_LIVE_CHORDS", matches = "true")
class LiveChordGenerationTest {
    private static final JsonMapper JSON = JsonMapper.shared();

    @MockitoSpyBean
    private OllamaClient client;

    @Autowired
    @Qualifier("ollamaRestClient")
    private RestClient upstream;

    @Value("${local.server.port}")
    private int port;

    @ParameterizedTest
    @CsvSource({
            "one,C,MAJOR,4,4,1",
            "two,A,NATURAL_MINOR,3,4,2",
            "four,Db,MAJOR,6,8,4",
            "eight,F#,NATURAL_MINOR,4,4,8",
            "limit,C,MAJOR,4,4,1",
            "recovery,C,MAJOR,4,4,1"
    })
    void evaluate(String id, String tonic, String mode, int n, int d, int count) {
        boolean limit = id.equals("limit");
        var observed = new AtomicReference<OllamaResponse>();
        doAnswer(call -> {
            // Only the deliberate truncation probe overrides the production options.
            OllamaResponse result = limit
                    ? new OllamaClient(upstream, "qwen3:4b-instruct").generate(call.getArgument(0),
                            new OllamaOptions(null, null, null, null, 8, null), call.getArgument(2))
                    : (OllamaResponse) call.callRealMethod();
            observed.set(result);
            return result;
        }).when(client).generate(any(), any(), any());

        String input = """
                {"key":{"tonic":"%s","mode":"%s"},"meter":{"numerator":%d,"denominator":%d},"measureCount":%d}
                """.formatted(tonic, mode, n, d, count);
        var http = RestClient.create("http://127.0.0.1:" + port);
        long start = System.nanoTime();
        int status;
        JsonNode body;
        try {
            var entity = http.post().uri("/api/chords/generate").body(JSON.readTree(input))
                    .retrieve().toEntity(JsonNode.class);
            status = entity.getStatusCode().value();
            body = entity.getBody();
        } catch (RestClientResponseException error) {
            status = error.getStatusCode().value();
            body = JSON.readTree(error.getResponseBodyAsByteArray());
        }
        var raw = observed.get();
        System.out.printf("CHORD %s status=%d ms=%d reason=%s tokens=%s/%s loadNs=%s warnings=%d error=%s path=%s%n",
                id, status, (System.nanoTime() - start) / 1_000_000,
                raw == null ? null : raw.doneReason(), raw == null ? null : raw.promptEvalCount(),
                raw == null ? null : raw.evalCount(), raw == null ? null : raw.loadDurationNs(),
                body.path("warnings").size(), body.path("code").asString(""), body.path("path").asString(""));
        assertNotNull(raw);
        assertEquals("qwen3:4b-instruct", raw.model());
        if (limit) {
            assertEquals("length", raw.doneReason());
            assertEquals(502, status);
            assertEquals("TRUNCATED", body.path("code").asString());
            assertFalse(body.has("progression"));
            return;
        }
        assertEquals(200, status);
        var parser = new ChordProgressionParser();
        var valid = parser.parse(raw.response(), parser.parseRequest(input));
        assertEquals(JSON.valueToTree(valid.progression()), body.get("progression"));
        assertEquals(JSON.valueToTree(valid.warnings()), body.get("warnings"));
    }
}
