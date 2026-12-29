package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.controller.ChordController;
import com.aimusic.backend.prompt.ChordPromptBuilder;
import com.aimusic.backend.service.ChordGenerationService;
import com.aimusic.backend.validation.ChordProgressionParser;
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

class ChordApiTest {
    private static final String API = "/api/chords/generate";
    private static final String UPSTREAM = "http://localhost:11434/api/generate";
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String INPUT = """
            {"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":4,"denominator":4},"measureCount":1}
            """;
    private static final String OUTPUT = """
            {"measures":[{"chords":[{"root":"C","quality":"MAJOR","bass":"E","units":4}]}]}
            """;
    private final RestClient.Builder rest = RestClient.builder().baseUrl("http://localhost:11434");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(rest).build();
    private final ChordProgressionParser parser = new ChordProgressionParser();
    private final ChordGenerationService service = new ChordGenerationService(
            new OllamaClient(rest.build(), "requested"), new ChordPromptBuilder(), parser);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ChordController(parser, service)).build();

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
    void returnsModelVersionAndValidatedProgression() throws Exception {
        respond(OUTPUT, "stop");
        var result = send(INPUT, 200);
        assertEquals("actual", result.get("model").asString());
        assertEquals("1.0.0", result.get("schemaVersion").asString());
        assertEquals(JSON.readTree(OUTPUT), result.get("progression"));
        assertEquals(JSON.readTree("[]"), result.get("warnings"));
    }

    @Test
    void retainsBorrowedChordAndWarning() throws Exception {
        var borrowed = OUTPUT.replace("\"C\"", "\"D\"").replace("\"E\"", "\"D\"");
        respond(borrowed, "stop");
        var result = send(INPUT, 200);
        assertEquals(JSON.readTree(borrowed), result.get("progression"));
        assertEquals("OUT_OF_KEY", result.at("/warnings/0/code").asString());
        assertEquals("/measures/0/chords/0", result.at("/warnings/0/path").asString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "{", "{} {}"})
    void rejectsMalformedBodyBeforeCallingModel(String body) throws Exception {
        error(body, 400, "INVALID_JSON", "");
    }

    @Test
    void rejectsDuplicateKeysEvenWithValidLastValue() throws Exception {
        error(INPUT.replace("\"measureCount\":1", "\"measureCount\":2,\"measureCount\":1"),
                400, "INVALID_JSON", "");
    }

    @Test
    void rejectsInvalidConditionsBeforeCallingModel() throws Exception {
        error(INPUT.replace("Count\":1", "Count\":9"), 400, "INVALID_SCHEMA", "/measureCount");
        error(INPUT.replace("denominator\":4", "denominator\":3"), 400, "INVALID_METER", "/meter/denominator");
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
    void invalidGeneratedBassIsAnUnprefixedGatewayError() throws Exception {
        respond(OUTPUT.replace("\"E\"", "\"F\""), "stop");
        error(INPUT, 502, "INVALID_BASS", "/measures/0/chords/0/bass");
    }

    @Test
    void borrowedChordKeepsTheV1WarningShape() throws Exception {
        var borrowed = OUTPUT.replace("\"C\"", "\"D\"").replace("\"E\"", "\"D\"");
        respond(borrowed, "stop");
        assertEquals(JSON.readTree("""
                {"model":"actual","schemaVersion":"1.0.0","progression":%s,
                 "warnings":[{"code":"OUT_OF_KEY","path":"/measures/0/chords/0","expected":null,"actual":null}]}
                """.formatted(borrowed)), send(INPUT, 200));
    }

    @Test
    void preservesMusicDiagnosticsWithoutPartialProgression() throws Exception {
        respond(OUTPUT.replace("4}", "3}"), "stop");
        assertEquals(JSON.readTree("""
                {"code":"MEASURE_UNDERFULL","path":"/measures/0/chords","expected":4,"actual":3}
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
