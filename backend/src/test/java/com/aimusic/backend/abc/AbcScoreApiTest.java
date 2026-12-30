package com.aimusic.backend.abc;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.controller.AbcScoreController;
import com.aimusic.backend.music.Tempo;
import com.aimusic.backend.service.AbcScoreService;
import com.aimusic.backend.validation.AbcScoreRequestParser;
import com.aimusic.backend.validation.MelodyParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
class AbcScoreApiTest {
    private static final String API = "/api/scores/abc";
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String REQUEST = """
            {"context":{"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":4,"denominator":4},"measureCount":1},
             "progression":{"measures":[{"chords":[{"root":"C","quality":"MAJOR","bass":"C","units":4}]}]},
             "range":{"lowMidi":60,"highMidi":72}}
            """;
    private static final String MELODY = """
            {"measures":[{"events":[{"type":"NOTE","pitchClass":"C#","octave":4,"steps":16}]}]}
            """;
    private static final String INPUT = "{\"request\":" + REQUEST + ",\"melody\":" + MELODY + ",\"qpm\":120}";

    @MockitoBean OllamaClient ollama;
    @Autowired MelodyParser parser;
    @Autowired WebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @AfterEach
    void noGeneration() {
        verifyNoInteractions(ollama);
    }

    private JsonNode send(String body, int status) throws Exception {
        var response = mvc.perform(post(API).contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse();
        assertEquals(status, response.getStatus());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(response.getContentType())));
        return JSON.readTree(response.getContentAsByteArray());
    }

    private void error(String body, int status, String code, String path) throws Exception {
        assertEquals(JSON.createObjectNode().put("code", code).put("path", path)
                .putNull("expected").putNull("actual"), send(body, status));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 120, Integer.MAX_VALUE})
    void b01MatchesConverterExactly(int qpm) throws Exception {
        var score = AbcScoreInput.parse(parser, REQUEST, MELODY, new Tempo(qpm));
        var expected = JSON.createObjectNode().put("schemaVersion", "1.0.0")
                .put("abc", new AbcConverter().convert(score));
        assertEquals(expected, send(INPUT.replace("120", Integer.toString(qpm)), 200));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "{", "{} {}", "{\"request\":{},\"request\":{}}"})
    void b02RejectsMalformedInput(String body) throws Exception {
        error(body, 400, "INVALID_JSON", "");
    }

    @Test
    void b02RejectsDuplicateKeysAtAnyDepth() throws Exception {
        error(INPUT.replace("\"steps\":16", "\"steps\":8,\"steps\":16"), 400, "INVALID_JSON", "");
        error(INPUT.replace("\"qpm\":120", "\"qpm\":60,\"qpm\":120"), 400, "INVALID_JSON", "");
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "true", "0", "-1", "120.0", "12e1", "\"120\"", "2147483648", "{}", "[]"})
    void b02RequiresPositiveIntegerToken(String token) throws Exception {
        error(INPUT.replace("120", token), 400, "INVALID_TEMPO", "/qpm");
    }

    @Test
    void b02ChecksEnvelopeBeforeNestedFields() throws Exception {
        error("null", 400, "INVALID_SCHEMA", "");
        error("[]", 400, "INVALID_SCHEMA", "");
        error("{}", 400, "INVALID_SCHEMA", "/request");
        error(INPUT.replace(MELODY, "null"), 400, "INVALID_SCHEMA", "/melody");
        error(INPUT.replace(",\"qpm\":120", ""), 400, "INVALID_TEMPO", "/qpm");
        error(INPUT.replace("120}", "120,\"abc\":\"untrusted\"}"), 400, "INVALID_SCHEMA", "");
        error(INPUT.replace(REQUEST, "{}").replace("120", "0"), 400, "INVALID_TEMPO", "/qpm");
    }

    @Test
    void b02NonJsonIsUnsupported() throws Exception {
        assertEquals(415, mvc.perform(post(API).contentType(MediaType.TEXT_PLAIN).content(INPUT))
                .andReturn().getResponse().getStatus());
    }

    @Test
    void b03LocatesSameCodeInEitherDocument() throws Exception {
        error(INPUT.replace("\"units\":4", "\"units\":4.0"), 400, "INVALID_SCHEMA",
                "/request/progression/measures/0/chords/0/units");
        error(INPUT.replace("\"steps\":16", "\"steps\":16.0"), 400, "INVALID_SCHEMA",
                "/melody/measures/0/events/0/steps");
        error(INPUT.replace("\"bass\":\"C\"", "\"bass\":\"F\""), 400, "INVALID_BASS",
                "/request/progression/measures/0/chords/0/bass");
    }

    @Test
    void b03PreservesComparisonValues() throws Exception {
        assertEquals(JSON.readTree("""
                {"code":"MEASURE_UNDERFULL","path":"/melody/measures/0/events","expected":16,"actual":15}
                """), send(INPUT.replace("\"steps\":16", "\"steps\":15"), 400));
    }

    @Test
    void b03UnsupportedWrittenKeyDoesNotTriggerRespelling() throws Exception {
        error(INPUT.replace("\"tonic\":\"C\"", "\"tonic\":\"G#\""), 422,
                "UNSUPPORTED_KEY_SIGNATURE", "/request/context/key");
    }

    @Test
    void b03SanitizesInternalFailures() throws Exception {
        var service = mock(AbcScoreService.class);
        when(service.convert(any())).thenThrow(
                new AbcConversionException(AbcConversionException.Code.TIMELINE_MISMATCH, "/melody/measures/0"),
                new IllegalStateException("internal detail"));
        mvc = MockMvcBuilders.standaloneSetup(new AbcScoreController(new AbcScoreRequestParser(), service)).build();
        error(INPUT, 500, "CONVERSION_FAILED", "");
        error(INPUT, 500, "CONVERSION_FAILED", "");
    }
}
