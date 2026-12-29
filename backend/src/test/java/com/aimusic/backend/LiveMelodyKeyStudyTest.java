package com.aimusic.backend;

import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.dto.MelodyDiagnostic;
import com.aimusic.backend.prompt.MelodyPromptBuilder;
import com.aimusic.backend.validation.MelodyMeter;
import com.aimusic.backend.validation.MelodyParser;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static com.aimusic.backend.dto.MelodyDiagnostic.Code.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://127.0.0.1:11434",
        "ollama.model=qwen3:4b-instruct"
})
@EnabledIfEnvironmentVariable(named = "RUN_LIVE_MELODY_KEYS", matches = "true|aliases|replace")
@Execution(ExecutionMode.SAME_THREAD)
class LiveMelodyKeyStudyTest {
    private record Key(String tonic, String dominant) {}

    private static final List<Key> KEYS = List.of(new Key("C", "G"), new Key("C#", "G#"),
            new Key("Db", "Ab"), new Key("F#", "C#"), new Key("Gb", "Db"));
    private static final JsonMapper JSON = JsonMapper.shared();

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private MelodyParser parser;

    @MockitoSpyBean
    private MelodyPromptBuilder builder;

    private static final String MODE = System.getenv("RUN_LIVE_MELODY_KEYS");

    // Each four-round block balances key position and which group goes first.
    private static Stream<Arguments> replacementTrials() {
        var keys = List.of(new Key("Db", "Ab"), new Key("Gb", "Db"));
        return IntStream.range(0, 8 * keys.size()).boxed().flatMap(i -> {
            int round = i / keys.size();
            int index = (i + round) % keys.size();
            var order = (round / 2 + index) % 2 == 0 ? List.of("A", "B") : List.of("B", "A");
            return order.stream().map(group -> Arguments.of(round + 1, keys.get(index), group));
        });
    }

    static Stream<Arguments> trials() {
        if ("replace".equals(MODE)) return replacementTrials();
        int size = KEYS.size();
        boolean paired = "aliases".equals(MODE);
        return IntStream.range(0, size * size).boxed().flatMap(i -> {
            int round = i / size;
            int index = (i % size + round) % size;
            var key = KEYS.get(index);
            if (!paired) return Stream.of(Arguments.of(round + 1, key, "baseline"));
            var order = (round + index) % 2 == 0 ? List.of("A", "B") : List.of("B", "A");
            return order.stream().map(group -> Arguments.of(round + 1, key, group));
        });
    }

    private static JsonNode input(Key key) {
        var input = JSON.createObjectNode();
        var context = input.putObject("context").put("measureCount", 4);
        context.putObject("key").put("tonic", key.tonic()).put("mode", "MAJOR");
        context.putObject("meter").put("numerator", 6).put("denominator", 8);
        input.putObject("range").put("lowMidi", 55).put("highMidi", 79);
        var bars = input.putObject("progression").putArray("measures");
        for (int i = 0; i < 4; i++) {
            var chords = bars.addObject().putArray("chords");
            for (String root : List.of(key.tonic(), key.dominant())) {
                chords.addObject().put("root", root).put("quality", "MAJOR").put("bass", root).put("units", 3);
            }
        }
        return input;
    }

    @ParameterizedTest
    @MethodSource("trials")
    void compare(int round, Key key, String group) {
        if (group.equals("B")) {
            doAnswer(call -> {
                MelodyPromptBuilder.Prepared original = (MelodyPromptBuilder.Prepared) call.callRealMethod();
                return "replace".equals(MODE) ? ToneAliases.replaceFlats(original) : ToneAliases.expand(original);
            }).when(builder).prepare(any());
        }
        var input = input(key);
        var request = parser.parseRequest(input.toString());
        assertTrue(request.chordWarnings().isEmpty());
        var client = RestClient.create("http://127.0.0.1:" + port);
        long start = System.nanoTime();
        JsonNode body;
        try {
            body = client.post().uri("/api/melodies/generate").body(input).retrieve().body(JsonNode.class);
        } catch (RestClientResponseException error) {
            System.out.printf("KEY_FAILURE round=%d key=%s group=%s status=%d%n", round, key.tonic(), group,
                    error.getStatusCode().value());
            fail("Generation failed for " + key.tonic() + " in round " + round);
            return;
        }
        long ms = (System.nanoTime() - start) / 1_000_000;
        verify(builder).prepare(request);
        assertNotNull(body);
        assertEquals("qwen3:4b-instruct", body.path("model").asString());
        assertEquals("1.0.0", body.path("schemaVersion").asString());
        var verified = parser.parse(body.path("melody").toString(), request);
        var warnings = verified.warnings();
        assertEquals(JSON.valueToTree(warnings), body.path("warnings"));

        int notes = 0, accents = 0, rests = 0, sharps = 0, flats = 0;
        for (var bar : verified.melody().measures()) {
            int startStep = 0;
            for (var event : bar.events()) {
                if (event instanceof Melody.NoteEvent note) {
                    notes++;
                    if (MelodyMeter.accented(request.context().meter(), startStep)) accents++;
                    if (note.pitchClass().endsWith("#")) sharps++;
                    if (note.pitchClass().endsWith("b")) flats++;
                } else {
                    rests++;
                }
                startStep += event.steps();
            }
        }
        String prefix = switch (MODE) {
            case "replace" -> "KEY_REPLACE," + group;
            case "aliases" -> "KEY_AB," + group;
            default -> "KEY_ROW";
        };
        System.out.printf("%s,%d,%s,%d,%d,%d,%d,%d,%d,%d,%d,%d%n",
                prefix, round, key.tonic(), notes, accents, rests, sharps, flats,
                count(warnings, OUT_OF_KEY), count(warnings, ACCENT_NON_CHORD), count(warnings, HELD_NON_CHORD), ms);
    }

    private static long count(List<MelodyDiagnostic> warnings, MelodyDiagnostic.Code code) {
        return warnings.stream().filter(warning -> warning.code() == code).count();
    }
}
