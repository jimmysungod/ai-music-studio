package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.controller.MelodyController;
import com.aimusic.backend.prompt.MelodyPromptBuilder;
import com.aimusic.backend.service.MelodyGenerationService;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.MelodyParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.SocketTimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class MelodyApiTest {
    private static final String API = "/api/melodies/generate";
    private static final String UPSTREAM = "http://localhost:11434/api/generate";
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String INPUT = """
            {"context":{"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":4,"denominator":4},"measureCount":1},
             "progression":{"measures":[{"chords":[{"root":"C","quality":"MAJOR","bass":"E","units":4}]}]},
             "range":{"lowMidi":60,"highMidi":72}}
            """;
    private static final String OUTPUT = """
            {"measures":[{"events":[{"type":"NOTE","pitchClass":"C","octave":4,"steps":16}]}]}
            """;
    private final RestClient.Builder rest = RestClient.builder().baseUrl("http://localhost:11434");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(rest).build();
    private final MelodyParser parser = new MelodyParser(new ChordProgressionParser());
    private final MelodyGenerationService service = new MelodyGenerationService(
            new OllamaClient(rest.build(), "requested"), new MelodyPromptBuilder(), parser);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new MelodyController(parser, service)).build();

    @AfterEach
    void verify() {
        server.verify();
    }

    private void respond(String inner, String reason) {
        var envelope = JSON.createObjectNode().put("model", "actual").put("response", inner)
                .put("done", true).put("done_reason", reason);
        server.expect(requestTo(UPSTREAM)).andRespond(withSuccess(envelope.toString(), MediaType.APPLICATION_JSON));
    }

    private JsonNode send(String body, int status) throws Exception {
        var result = mvc.perform(post(API).contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse();
        assertEquals(status, result.getStatus());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(result.getContentType())));
        return JSON.readTree(result.getContentAsByteArray());
    }

    private void error(String input, int status, String code, String path) throws Exception {
        var expected = JSON.createObjectNode().put("code", code).put("path", path)
                .putNull("expected").putNull("actual");
        assertEquals(expected, send(input, status));
    }

    @Test
    void returnsModelVersionAndValidatedMelody() throws Exception {
        respond(OUTPUT, "stop");
        var result = send(INPUT, 200);
        assertEquals("actual", result.get("model").asString());
        assertEquals("1.0.0", result.get("schemaVersion").asString());
        assertEquals(JSON.readTree(OUTPUT), result.get("melody"));
        assertEquals(JSON.readTree("[]"), result.get("warnings"));
    }

    @Test
    void retainsBothWarningLocations() throws Exception {
        var nonChordTone = OUTPUT.replace("\"C\"", "\"D\"");
        respond(nonChordTone, "stop");
        var result = send(INPUT, 200);
        assertEquals(JSON.readTree(nonChordTone), result.get("melody"));
        assertEquals("ACCENT_NON_CHORD", result.at("/warnings/0/code").asString());
        assertEquals("/measures/0/events/0", result.at("/warnings/0/path").asString());
        assertEquals("/progression/measures/0/chords/0", result.at("/warnings/0/chordPath").asString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "{", "{} {}"})
    void rejectsMalformedBodyBeforeCallingModel(String body) throws Exception {
        error(body, 400, "INVALID_JSON", "");
    }

    @Test
    void orderedWarningsRetainAllV1FieldsAndNoAdvice() throws Exception {
        var output = OUTPUT.replace("\"C\"", "\"F#\"");
        respond(output, "stop");
        assertEquals(JSON.readTree("""
                {"model":"actual","schemaVersion":"1.0.0","melody":%s,"warnings":[
                 {"code":"OUT_OF_KEY","path":"/measures/0/events/0","expected":null,"actual":null,"chordPath":null},
                 {"code":"ACCENT_NON_CHORD","path":"/measures/0/events/0","expected":null,"actual":null,
                  "chordPath":"/progression/measures/0/chords/0"}]}
                """.formatted(output)), send(INPUT, 200));
    }

    @ParameterizedTest
    @ValueSource(strings = {"C#", "Db"})
    void preservesWrittenPitchInFlatKey(String spelling) throws Exception {
        var input = INPUT.replace("\"C\"", "\"Db\"").replace("\"E\"", "\"F\"");
        var output = OUTPUT.replace("\"C\"", "\"" + spelling + "\"");
        respond(output, "stop");
        assertEquals(JSON.readTree("""
                {"model":"actual","schemaVersion":"1.0.0","melody":%s,"warnings":[]}
                """.formatted(output)), send(input, 200));
    }

    @Test
    void rejectsDuplicateKeysEvenWithValidLastValue() throws Exception {
        error(INPUT.replace("\"measureCount\":1", "\"measureCount\":2,\"measureCount\":1"),
                400, "INVALID_JSON", "");
    }

    @Test
    void rejectsInvalidConditionsBeforeCallingModel() throws Exception {
        error(INPUT.replace("Count\":1", "Count\":9"), 400, "INVALID_SCHEMA", "/context/measureCount");
        error(INPUT.replace("denominator\":4", "denominator\":3"), 400, "INVALID_METER", "/context/meter/denominator");
        error(INPUT.replace("\"E\"", "\"F\""), 400, "INVALID_BASS", "/progression/measures/0/chords/0/bass");
        error(INPUT.replace("60", "73"), 400, "INVALID_RANGE", "/range");
        error(INPUT.replace("60", "60.0"), 400, "INVALID_SCHEMA", "/range/lowMidi");
    }

    @Test
    void rejectsNonJsonContent() throws Exception {
        var result = mvc.perform(post(API).contentType(MediaType.TEXT_PLAIN).content(INPUT)).andReturn();
        assertEquals(415, result.getResponse().getStatus());
    }

    @Test
    void distinguishesBadModelJsonFromBadUserInput() throws Exception {
        respond("{", "stop");
        respond("{}", "stop");
        error(INPUT, 502, "INVALID_JSON", "");
        error(INPUT, 502, "INVALID_SCHEMA", "");
    }

    @Test
    void preservesMusicDiagnosticsWithoutPartialMelody() throws Exception {
        respond(OUTPUT.replace("16}", "15}"), "stop");
        assertEquals(JSON.readTree("""
                {"code":"MEASURE_UNDERFULL","path":"/measures/0/events","expected":16,"actual":15}
                """), send(INPUT, 502));
    }

    @Test
    void reportsTruncationAndIncompleteEnvelope() throws Exception {
        server.expect(requestTo(UPSTREAM)).andRespond(withSuccess("", MediaType.APPLICATION_JSON));
        respond(OUTPUT, "length");
        server.expect(requestTo(UPSTREAM)).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        error(INPUT, 502, "INVALID_RESPONSE", "");
        error(INPUT, 502, "TRUNCATED", "");
        error(INPUT, 502, "INVALID_RESPONSE", "");
    }

    @Test
    void sanitizesHttpFailuresAndMapsTimeoutSeparately() throws Exception {
        server.expect(requestTo(UPSTREAM)).andRespond(withServerError().body("private upstream details"));
        server.expect(requestTo(UPSTREAM)).andRespond(withException(new SocketTimeoutException("timed out")));
        error(INPUT, 502, "UPSTREAM_FAILURE", "");
        error(INPUT, 504, "TIMEOUT", "");
    }
}
