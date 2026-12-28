package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.prompt.LyricsPromptBuilder;
import com.aimusic.backend.prompt.StructuredLyricsPromptBuilder;
import com.aimusic.backend.service.LyricsService;
import com.aimusic.backend.service.StructuredLyricsService;
import com.aimusic.backend.validation.InvalidLyricsException;
import com.aimusic.backend.validation.StructuredLyricsParser;
import com.aimusic.backend.validation.StructuredLyricsValidator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.json.JsonMapper;

import java.net.SocketTimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class StructuredLyricsServiceTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final LyricsRequest BASIC = new LyricsRequest("Paper City", "folk", "happy", "English");
    private final RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:11434");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final OllamaClient client = new OllamaClient(builder.build(), "test");
    private final StructuredLyricsService service = new StructuredLyricsService(client,
            new StructuredLyricsPromptBuilder(), new StructuredLyricsParser(new StructuredLyricsValidator()));

    @AfterEach
    void verifyRequests() {
        server.verify();
    }

    private String song() {
        return JSON.readTree(getClass().getResourceAsStream("/lyrics-v1/en.json")).toString();
    }

    private String envelope(String text, String reason) {
        var body = JSON.createObjectNode().put("model", "actual").put("done", true)
                .put("response", text).put("eval_count", 21);
        if (reason != null) body.put("done_reason", reason);
        return body.toString();
    }

    private void respond(String body) {
        server.expect(requestTo("http://localhost:11434/api/generate"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }

    @Test
    void sendsSchemaAndOptionsAndParsesStats() {
        var input = new LyricsRequest("Paper City", "folk", "happy", "English", 0.7, 30, 0.9, 0, 512, 4096);
        server.expect(requestTo("http://localhost:11434/api/generate")).andExpect(method(HttpMethod.POST))
                .andExpect(request -> {
                    var body = JSON.readTree(((MockClientHttpRequest) request).getBodyAsBytes());
                    assertEquals(JSON.readTree(getClass().getResourceAsStream("/schema/lyrics-v1.schema.json")),
                            body.get("format"));
                    assertEquals("test", body.get("model").asString());
                    assertTrue(body.get("stream").isBoolean() && !body.get("stream").asBoolean());
                    assertTrue(body.get("system").asString().contains("JSON"));
                    assertFalse(body.get("system").asString().contains(input.theme()));
                    assertEquals(new LyricsPromptBuilder().build(input).user(), body.get("prompt").asString());
                    assertEquals(JSON.readTree("""
                            {"temperature":0.7,"top_k":30,"top_p":0.9,"seed":0,"num_predict":512,"num_ctx":4096}
                            """), body.get("options"));
                }).andRespond(withSuccess(envelope(song(), "stop"), MediaType.APPLICATION_JSON));
        var generated = service.generateWithTemplate(input);
        assertEquals("lyrics-structured", generated.template().id());
        var result = generated.result();
        assertEquals("actual", result.model());
        assertEquals("1.0.0", result.schemaVersion());
        assertEquals(JSON.readTree(song()), JSON.valueToTree(result.lyrics()));
        assertEquals(21, result.generation().evalCount());
        assertEquals(false, result.generation().truncated());
    }

    @Test
    void keepsPlainTextIsolatedOnSameClient() {
        server.expect(requestTo("http://localhost:11434/api/generate"))
                .andExpect(jsonPath("$.options").doesNotHaveJsonPath())
                .andRespond(withSuccess(envelope(song(), null), MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://localhost:11434/api/generate"))
                .andExpect(jsonPath("$.format").doesNotHaveJsonPath())
                .andRespond(withSuccess(envelope("fragment", "length"), MediaType.APPLICATION_JSON));
        var result = service.generateWithTemplate(BASIC).result();
        assertFalse(JSON.valueToTree(result).has("generation"));
        var plain = new LyricsService(client, new LyricsPromptBuilder()).generate(BASIC);
        assertEquals("fragment", plain.lyrics());
        assertTrue(plain.generation().truncated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"complete", "broken"})
    void rejectsLengthBeforeParsing(String kind) {
        respond(envelope(kind.equals("complete") ? song() : "{", "length"));
        assertThrows(IllegalStateException.class, () -> service.generateWithTemplate(BASIC));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{}", "order"})
    void validatesInnerResponseEvenForUnknownReason(String text) {
        respond(envelope(text.equals("order") ? song().replace("bridge", "verse") : text, "other"));
        assertThrows(InvalidLyricsException.class, () -> service.generateWithTemplate(BASIC));
    }

    @Test
    void rejectsMissingDoneDuringDeserialization() {
        respond("{\"model\":\"test\",\"response\":\"text\"}");
        assertThrows(RestClientException.class, () -> service.generateWithTemplate(BASIC));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"model\":\"test\",\"done\":false,\"response\":\"text\"}",
            "{\"model\":\"test\",\"done\":true,\"response\":\" \"}"})
    void rejectsIncompleteEnvelope(String body) {
        respond(body);
        assertThrows(IllegalStateException.class, () -> service.generateWithTemplate(BASIC));
    }

    @Test
    void propagatesFailuresWithoutRetryAndRecovers() {
        server.expect(anything()).andRespond(withServerError());
        server.expect(anything()).andRespond(withException(new SocketTimeoutException()));
        respond(envelope(song(), "stop"));
        assertThrows(RestClientException.class, () -> service.generateWithTemplate(BASIC));
        assertThrows(RestClientException.class, () -> service.generateWithTemplate(BASIC));
        assertNotNull(service.generateWithTemplate(BASIC).result().lyrics());
    }
}
