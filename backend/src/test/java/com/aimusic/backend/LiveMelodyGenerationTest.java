package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.dto.OllamaOptions;
import com.aimusic.backend.dto.OllamaResponse;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.MelodyMeter;
import com.aimusic.backend.validation.MelodyParser;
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

import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://127.0.0.1:11434",
        "ollama.model=qwen3:4b-instruct"
})
@EnabledIfEnvironmentVariable(named = "RUN_LIVE_MELODIES", matches = "true")
class LiveMelodyGenerationTest {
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
            "one,4,4,1,60,72",
            "two,3,4,2,57,76",
            "four,6,8,4,55,79",
            "eight,4,4,8,48,84",
            "limit,4,4,1,60,72",
            "recovery,4,4,1,60,72",
            "mixed,4,4,3,55,79"
    })
    void evaluate(String id, int n, int d, int count, int low, int high) {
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

        var input = JSON.createObjectNode();
        var context = input.putObject("context").put("measureCount", count);
        context.putObject("key").put("tonic", "C").put("mode", "MAJOR");
        context.putObject("meter").put("numerator", n).put("denominator", d);
        input.putObject("range").put("lowMidi", low).put("highMidi", high);
        var bars = input.putObject("progression").putArray("measures");
        for (int i = 0; i < count; i++) {
            var chords = bars.addObject().putArray("chords");
            int split = id.equals("mixed") ? i + 1 : n / 2;
            chords.addObject().put("root", "C").put("quality", "MAJOR").put("bass", "C").put("units", split);
            chords.addObject().put("root", "G").put("quality", "MAJOR").put("bass", "G").put("units", n - split);
        }
        var http = RestClient.create("http://127.0.0.1:" + port);
        long start = System.nanoTime();
        int status;
        JsonNode body;
        try {
            var entity = http.post().uri("/api/melodies/generate").body(input)
                    .retrieve().toEntity(JsonNode.class);
            status = entity.getStatusCode().value();
            body = entity.getBody();
        } catch (RestClientResponseException error) {
            status = error.getStatusCode().value();
            body = JSON.readTree(error.getResponseBodyAsByteArray());
        }
        var raw = observed.get();
        System.out.printf("MELODY %s status=%d ms=%d reason=%s tokens=%s/%s loadNs=%s warnings=%s error=%s path=%s expected=%s actual=%s%n",
                id, status, (System.nanoTime() - start) / 1_000_000,
                raw == null ? null : raw.doneReason(), raw == null ? null : raw.promptEvalCount(),
                raw == null ? null : raw.evalCount(), raw == null ? null : raw.loadDurationNs(),
                body.path("warnings").findValuesAsString("code"), body.path("code").asString(""),
                body.path("path").asString(""), body.get("expected"), body.get("actual"));
        assertNotNull(raw);
        assertEquals("qwen3:4b-instruct", raw.model());
        if (limit) {
            assertEquals("length", raw.doneReason());
            assertEquals(502, status);
            assertEquals("TRUNCATED", body.path("code").asString());
            assertFalse(body.has("melody"));
            return;
        }
        assertEquals(200, status);
        assertEquals("stop", raw.doneReason());
        var parser = new MelodyParser(new ChordProgressionParser());
        var request = parser.parseRequest(input.toString());
        var valid = parser.parse(raw.response(), request);
        assertEquals(JSON.valueToTree(valid.melody()), body.get("melody"));
        assertEquals(JSON.valueToTree(valid.warnings()), body.get("warnings"));
        var rhythms = new HashSet<List<Integer>>();
        int aligned = 0;
        int events = 0;
        int notes = 0;
        int accents = 0;
        for (int i = 0; i < count; i++) {
            var bar = valid.melody().measures().get(i);
            int boundary = request.progression().measures().get(i).chords().getFirst().units() * (16 / d);
            rhythms.add(bar.events().stream().map(event -> event.steps()).toList());
            int startStep = 0;
            for (var event : bar.events()) {
                if (startStep == boundary) aligned++;
                if (event instanceof Melody.NoteEvent) {
                    notes++;
                    if (MelodyMeter.accented(request.context().meter(), startStep)) accents++;
                }
                events++;
                startStep += event.steps();
            }
        }
        System.out.printf("METRIC %s aligned=%d distinct=%d events=%d notes=%d accents=%d%n",
                id, aligned, rhythms.size(), events, notes, accents);
        assertEquals(count, aligned);
    }
}
