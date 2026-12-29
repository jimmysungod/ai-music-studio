package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.prompt.ChordPromptBuilder;
import com.aimusic.backend.validation.ChordProgressionParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ChordPromptBuilderTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String INPUT = """
            {"key":{"tonic":"Db","mode":"MAJOR"},"meter":{"numerator":6,"denominator":8},"measureCount":1}
            """;
    private final ChordProgressionParser parser = new ChordProgressionParser();
    private final ChordPromptBuilder builder = new ChordPromptBuilder();

    @ParameterizedTest
    @CsvSource({"C,MAJOR,4,4,1", "C#,NATURAL_MINOR,3,4,8", "Db,MAJOR,6,8,2"})
    void preservesUserConditionsAndKeepsInstructionsFixed(String tonic, String mode, int n, int d, int count) {
        String input = """
                {"key":{"tonic":"%s","mode":"%s"},"meter":{"numerator":%d,"denominator":%d},"measureCount":%d}
                """.formatted(tonic, mode, n, d, count);
        var request = parser.parseRequest(input);
        var prompt = builder.build(request);
        assertEquals(new TemplateRef("chords-structured", "1.1.0"), prompt.template());
        assertTrue(prompt.system().contains("allowedUnits = [[" + n + "]"));
        var bars = builder.prepare(request).format().at("/properties/measures");
        assertEquals(count, bars.get("minItems").intValue());
        assertEquals(count, bars.get("maxItems").intValue());
        assertTrue(prompt.system().contains("measureCount"));
        assertTrue(prompt.system().contains("units"));
        assertTrue(prompt.system().contains("bass"));
        assertEquals(JSON.readTree(input), JSON.readTree(prompt.user()));
        assertEquals(request, parser.parseRequest(prompt.user()));
    }

    @Test
    void isolatesFormatAcrossRequests() {
        var request = parser.parseRequest(INPUT);
        var first = builder.prepare(request);
        ((ObjectNode) first.format().get("properties")).remove("measures");
        assertTrue(builder.prepare(request).format().get("properties").has("measures"));
        assertThrows(NullPointerException.class, () -> builder.prepare(null));
    }

    @Test
    void sendsProgressionSchemaAndParsesFixedResponse() throws Exception {
        var rest = RestClient.builder().baseUrl("http://localhost:11434");
        var server = MockRestServiceServer.bindTo(rest).build();
        var client = new OllamaClient(rest.build(), "test-model");
        var request = parser.parseRequest(INPUT);
        var prepared = builder.prepare(request);
        var expected = JSON.createObjectNode().put("model", "test-model")
                .put("system", prepared.prompt().system()).put("prompt", prepared.prompt().user())
                .put("stream", false);
        expected.set("format", prepared.format());
        String progression = """
                {"measures":[{"chords":[{"root":"Db","quality":"MAJOR","bass":"F","units":6}]}]}
                """;
        var reply = JSON.createObjectNode().put("model", "test-model").put("done", true)
                .put("response", progression);
        server.expect(http -> {
            assertEquals(HttpMethod.POST, http.getMethod());
            assertEquals("/api/generate", http.getURI().getPath());
            assertEquals(expected, JSON.readTree(((MockClientHttpRequest) http).getBodyAsBytes()));
        }).andRespond(withSuccess(reply.toString(), MediaType.APPLICATION_JSON));
        var response = client.generate(prepared.prompt(), null, prepared.format());
        server.verify();
        assertTrue(parser.parse(response.response(), request).warnings().isEmpty());
    }
}
