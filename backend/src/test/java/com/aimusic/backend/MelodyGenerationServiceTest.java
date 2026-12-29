package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.MelodyDiagnostic;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.prompt.MelodyPromptBuilder;
import com.aimusic.backend.service.MelodyGenerationException;
import com.aimusic.backend.service.MelodyGenerationService;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.MelodyParser;
import com.aimusic.backend.validation.InvalidMelodyException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.List;

import static com.aimusic.backend.dto.MelodyDiagnostic.Code.*;
import static com.aimusic.backend.service.MelodyGenerationException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class MelodyGenerationServiceTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String URL = "http://localhost:11434/api/generate";
    private static final String INPUT = """
            {"context":{"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":4,"denominator":4},"measureCount":1},
             "progression":{"measures":[{"chords":[{"root":"C","quality":"MAJOR","bass":"E","units":4}]}]},
             "range":{"lowMidi":60,"highMidi":72}}
            """;
    private static final String VALID = """
            {"measures":[{"events":[{"type":"NOTE","pitchClass":"C","octave":4,"steps":16}]}]}
            """;
    private final RestClient.Builder rest = RestClient.builder().baseUrl("http://localhost:11434");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(rest).build();
    private final MelodyParser parser = new MelodyParser(new ChordProgressionParser());
    private final MelodyRequest request = parser.parseRequest(INPUT);
    private final MelodyGenerationService service = new MelodyGenerationService(
            new OllamaClient(rest.build(), "requested-model"), new MelodyPromptBuilder(), parser);

    @AfterEach
    void verify() {
        server.verify();
    }

    private String envelope(String body, String reason) {
        return JSON.createObjectNode().put("model", "actual-model").put("done", true)
                .put("done_reason", reason).put("response", body).toString();
    }

    private void respond(String body) {
        server.expect(requestTo(URL)).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }

    private void failsWith(MelodyGenerationException.Reason reason) {
        var error = assertThrows(MelodyGenerationException.class, () -> service.generate(request));
        assertEquals(reason, error.reason());
        assertEquals(reason.name(), error.getMessage());
    }

    @Test
    void returnsValidatedMelodyWithUpstreamModelAndLocalVersion() {
        server.expect(requestTo(URL)).andExpect(http -> {
            var body = JSON.readTree(((MockClientHttpRequest) http).getBodyAsBytes());
            var prompt = JSON.readTree(body.get("prompt").asString());
            assertEquals(16, prompt.get("stepsPerMeasure").intValue());
            assertEquals(JSON.readTree(INPUT).get("range"), prompt.get("range"));
            assertTrue(body.at("/format/properties/measures").isObject());
        }).andRespond(withSuccess(envelope(VALID, "stop"), MediaType.APPLICATION_JSON));
        var result = service.generate(request);
        assertEquals("actual-model", result.model());
        assertEquals("1.0.0", result.schemaVersion());
        assertEquals(JSON.readTree(VALID), JSON.valueToTree(result.melody()));
        assertEquals(List.of(), result.warnings());
    }

    @Test
    void returnsNonChordToneWithBothLocations() {
        var passing = VALID.replace("\"C\"", "\"D\"");
        respond(envelope(passing, "stop"));
        var result = service.generate(request);
        assertEquals(JSON.readTree(passing), JSON.valueToTree(result.melody()));
        assertEquals(List.of(new MelodyDiagnostic(ACCENT_NON_CHORD, "/measures/0/events/0",
                null, null, "/progression/measures/0/chords/0")), result.warnings());
    }

    @Test
    void preservesValidationDiagnostics() {
        respond(envelope(VALID.replace("16}", "15}"), "stop"));
        var error = assertThrows(InvalidMelodyException.class, () -> service.generate(request));
        assertEquals(new MelodyDiagnostic(MEASURE_UNDERFULL, "/measures/0/events", 16L, 15L, null),
                error.diagnostic());
    }

    @Test
    void rejectsInvalidInnerJsonAndSchema() {
        respond(envelope("{", "stop"));
        respond(envelope("{}", "stop"));
        for (var code : List.of(INVALID_JSON, INVALID_SCHEMA)) {
            var error = assertThrows(InvalidMelodyException.class, () -> service.generate(request));
            assertEquals(code, error.diagnostic().code());
        }
    }

    @Test
    void rejectsTruncationBeforeParsingEvenForCompleteJson() {
        respond(envelope(VALID, "length"));
        respond(envelope("{", "length"));
        failsWith(TRUNCATED);
        failsWith(TRUNCATED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{}", "{", "{\"model\":\"m\",\"done\":false,\"response\":\"{}\"}",
            "{\"model\":\"m\",\"done\":true,\"response\":\" \"}",
            "{\"model\":\"m\",\"done\":true,\"response\":null}",
            "{\"model\":\"\",\"done\":true,\"response\":\"{}\"}"})
    void rejectsIncompleteEnvelopes(String body) {
        respond(body);
        failsWith(INVALID_RESPONSE);
    }

    @Test
    void recoversAfterTimeoutWithoutRetrying() {
        server.expect(requestTo(URL)).andRespond(withException(new SocketTimeoutException("read timeout")));
        respond(envelope(VALID, "stop"));
        failsWith(TIMEOUT);
        assertTrue(service.generate(request).warnings().isEmpty());
    }

    @Test
    void sanitizesConnectionAndHttpFailures() {
        server.expect(requestTo(URL)).andRespond(withException(new ConnectException("connection failed")));
        server.expect(requestTo(URL)).andRespond(withServerError().body("private response"));
        failsWith(UPSTREAM_FAILURE);
        failsWith(UPSTREAM_FAILURE);
    }

    @Test
    void rejectsMissingRequestBeforeHttp() {
        assertThrows(NullPointerException.class, () -> service.generate(null));
    }
}
