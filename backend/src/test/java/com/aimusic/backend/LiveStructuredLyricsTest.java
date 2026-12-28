package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.GenerationStats;
import com.aimusic.backend.dto.OllamaResponse;
import com.aimusic.backend.dto.StructuredLyrics;
import com.aimusic.backend.dto.StructuredLyricsResponse;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.validation.InvalidLyricsException;
import com.aimusic.backend.validation.StructuredLyricsParser;
import com.aimusic.backend.validation.StructuredLyricsValidator;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://127.0.0.1:11434",
        "ollama.model=" + LyricsEvaluationCases.MODEL
})
@EnabledIfEnvironmentVariable(named = "RUN_STRUCTURED_EVALUATION", matches = "true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LiveStructuredLyricsTest {
    private final Path directory = Path.of("target", "structured-study", UUID.randomUUID().toString());
    private final JsonMapper json = JsonMapper.shared();
    private final StructuredLyricsParser parser = new StructuredLyricsParser(new StructuredLyricsValidator());

    @MockitoSpyBean
    private OllamaClient client;

    @Value("${local.server.port}")
    private int port;

    @ParameterizedTest
    @MethodSource("com.aimusic.backend.LyricsEvaluationCases#examples")
    void evaluate(LyricsEvaluationCases.Example example) throws IOException {
        // Observe the real call so a sanitized 502 can be classified without regenerating.
        var observed = new AtomicReference<OllamaResponse>();
        doAnswer(call -> {
            OllamaResponse response = (OllamaResponse) call.callRealMethod();
            observed.set(response);
            return response;
        }).when(client).generate(any(), any(), any());

        var row = new LinkedHashMap<String, Object>();
        row.put("suite", LyricsEvaluationCases.SUITE);
        row.put("id", example.id());
        row.put("request", example.request());
        var http = RestClient.create("http://127.0.0.1:" + port);
        long start = System.nanoTime();
        int status;
        StructuredLyricsResponse result = null;
        TemplateRef template = null;
        try {
            var entity = http.post().uri("/api/lyrics/generate/structured").body(example.request())
                    .retrieve().toEntity(StructuredLyricsResponse.class);
            status = entity.getStatusCode().value();
            result = entity.getBody();
            template = EvaluationSample.templateOf(entity);
        } catch (RestClientResponseException error) {
            status = error.getStatusCode().value();
        }
        row.put("ms", (System.nanoTime() - start) / 1_000_000);
        row.put("status", status);
        row.put("template", template);
        row.put("schemaVersion", result == null ? null : result.schemaVersion());
        var response = observed.get();
        var outcome = "UPSTREAM";
        StructuredLyrics song = null;
        if (response != null) {
            row.put("model", response.model());
            row.put("stats", GenerationStats.from(response));
            if ("length".equals(response.doneReason())) {
                outcome = "TRUNCATED";
            } else {
                try {
                    song = parser.parse(response.response());
                    outcome = "PASS";
                } catch (InvalidLyricsException error) {
                    outcome = error.reason().name();
                    if (error.reason() == InvalidLyricsException.Reason.CHORUS_MISMATCH) {
                        song = json.readValue(response.response(), StructuredLyrics.class);
                    }
                }
            }
        }
        row.put("outcome", outcome);
        if (song != null && example.id().endsWith("-zh-Hant")) {
            row.put("han", song.sections().stream().flatMap(section -> section.lines().stream())
                    .map(line -> line.codePoints().filter(cp -> Character.isLetter(cp)
                            && Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN).count()).toList());
        }
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(example.id() + ".json"), json.writeValueAsString(row));
        System.out.printf("STRUCTURED %s %s %s %s%n", example.id(), status, outcome, directory);
        assertNotNull(response, "No usable Ollama envelope");
        assertEquals(LyricsEvaluationCases.MODEL, response.model());
        if ("PASS".equals(outcome)) {
            assertEquals(200, status);
            assertEquals(new TemplateRef("lyrics-structured", "1.0.0"), template);
            assertEquals(new StructuredLyricsResponse(response.model(), "1.0.0", song,
                    GenerationStats.from(response)), result);
        } else {
            assertEquals(502, status);
        }
    }
}
