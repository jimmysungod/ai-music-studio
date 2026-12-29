package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.prompt.MelodyPromptBuilder;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.MelodyParser;
import com.aimusic.backend.validation.MelodySchema;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MelodyPromptBuilderTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String INPUT = """
            {"context":{"key":{"tonic":"Bb","mode":"MAJOR"},"meter":{"numerator":6,"denominator":8},"measureCount":2},
             "progression":{"measures":[{"chords":[
               {"root":"Bb","quality":"MAJOR","bass":"D","units":2},
               {"root":"G","quality":"MINOR","bass":"G","units":4}]},
               {"chords":[{"root":"F","quality":"MAJOR","bass":"F","units":6}]}]},
             "range":{"lowMidi":55,"highMidi":70}}
            """;
    private final MelodyParser parser = new MelodyParser(new ChordProgressionParser());
    private final MelodyPromptBuilder builder = new MelodyPromptBuilder();

    @Test
    void keepsRulesSeparateAndResetsChordOffsetsAtEachBar() {
        var prompt = builder.prepare(parser.parseRequest(INPUT)).prompt();
        assertEquals(new TemplateRef("melody-structured", "1.0.0"), prompt.template());
        assertTrue(prompt.system().contains("NOTE"));
        assertTrue(prompt.system().contains("REST"));
        assertEquals(JSON.readTree("""
                {"key":{"tonic":"Bb","mode":"MAJOR"},"meter":{"numerator":6,"denominator":8},
                 "measureCount":2,"stepsPerMeasure":12,"range":{"lowMidi":55,"highMidi":70},
                 "measures":[{"chords":[
                 {"root":"Bb","quality":"MAJOR","bass":"D","startStep":0,"endStep":4},
                 {"root":"G","quality":"MINOR","bass":"G","startStep":4,"endStep":12}]},
                 {"chords":[{"root":"F","quality":"MAJOR","bass":"F","startStep":0,"endStep":12}]}]}
                """), JSON.readTree(prompt.user()));
    }

    @Test
    void constrainsBothEventTypesWithoutChangingOtherRequests() {
        var first = builder.prepare(parser.parseRequest(INPUT));
        var second = builder.prepare(parser.parseRequest(INPUT.replace("\"denominator\":8", "\"denominator\":4")
                .replace("\"numerator\":6", "\"numerator\":4").replace("\"units\":4", "\"units\":2")
                .replace("\"units\":6", "\"units\":4")));
        assertEquals(first.prompt().system(), second.prompt().system());
        var measures = first.format().at("/properties/measures");
        assertEquals(2, measures.get("minItems").intValue());
        assertEquals(2, measures.get("maxItems").intValue());
        String path = "/properties/measures/items/properties/events";
        assertEquals(12, first.format().at(path + "/maxItems").intValue());
        for (int i = 0; i < 2; i++) {
            String max = path + "/items/anyOf/" + i + "/properties/steps/maximum";
            assertEquals(12, first.format().at(max).intValue());
            assertEquals(16, second.format().at(max).intValue());
            assertEquals(24, MelodySchema.definition().at(max).intValue());
        }
    }

    @Test
    void sendsSchemaAsJsonObjectThroughExistingClient() {
        var rest = RestClient.builder().baseUrl("http://localhost:11434");
        var server = MockRestServiceServer.bindTo(rest).build();
        var prepared = builder.prepare(parser.parseRequest(INPUT));
        server.expect(requestTo("http://localhost:11434/api/generate")).andExpect(request -> {
            var body = JSON.readTree(((MockClientHttpRequest) request).getBodyAsBytes());
            assertEquals(prepared.prompt().system(), body.get("system").asString());
            assertEquals(prepared.prompt().user(), body.get("prompt").asString());
            assertEquals(prepared.format(), body.get("format"));
            assertFalse(body.get("stream").booleanValue());
            assertFalse(body.has("options"));
        }).andRespond(withSuccess("""
                {"model":"fixture","done":true,"response":"{}"}
                """, MediaType.APPLICATION_JSON));
        new OllamaClient(rest.build(), "fixture").generate(prepared.prompt(), null, prepared.format());
        server.verify();
    }
}
