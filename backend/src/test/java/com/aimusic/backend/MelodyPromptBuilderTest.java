package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.prompt.MelodyPromptBuilder;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.MelodyParser;
import com.aimusic.backend.validation.MelodySchema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
        assertEquals(new TemplateRef("melody-structured", "1.2.0"), prompt.template());
        assertTrue(prompt.system().contains("NOTE"));
        assertTrue(prompt.system().contains("REST"));
        assertEquals(JSON.readTree("""
                {"key":{"tonic":"Bb","mode":"MAJOR"},"meter":{"numerator":6,"denominator":8},
                 "measureCount":2,"stepsPerMeasure":12,"range":{"lowMidi":55,"highMidi":70},
                 "accentSteps":[0,6],
                 "measures":[{"allowedSteps":[[4,8],[2,2,8],[4,4,4],[2,2,4,4]],"chords":[
                 {"root":"Bb","quality":"MAJOR","bass":"D","startStep":0,"endStep":4,"tones":["Bb","D","F"]},
                 {"root":"G","quality":"MINOR","bass":"G","startStep":4,"endStep":12,"tones":["G","Bb","D"]}]},
                 {"allowedSteps":[[6,6],[3,3,6],[6,3,3],[3,3,3,3]],"chords":[
                 {"root":"F","quality":"MAJOR","bass":"F","startStep":0,"endStep":12,"tones":["F","A","C"]}]}]}
                """), JSON.readTree(prompt.user()));
    }

    @Test
    void allowsNonChordTonesWhenNoChordToneFits() {
        var request = parser.parseRequest(INPUT.replace("55", "60").replace("70", "60"));
        var user = JSON.readTree(builder.prepare(request).prompt().user());
        assertEquals(JSON.readTree("[]"), user.at("/measures/0/chords/0/tones"));
        assertEquals(JSON.readTree("[\"C\"]"), user.at("/measures/1/chords/0/tones"));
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
        assertEquals(24, MelodySchema.definition().at(path + "/maxItems").intValue());
        for (var format : java.util.List.of(first, second)) {
            int capacity = JSON.readTree(format.prompt().user()).get("stepsPerMeasure").intValue();
            var patterns = format == first
                    ? format.format().at("/properties/measures/prefixItems/0/properties/events/anyOf")
                    : format.format().at(path + "/anyOf");
            assertTrue(patterns.size() >= 2);
            for (var pattern : patterns) {
                int total = 0;
                var events = pattern.get("prefixItems");
                assertEquals(events.size(), pattern.get("minItems").intValue());
                assertEquals(events.size(), pattern.get("maxItems").intValue());
                for (var event : events) {
                    int steps = event.at("/anyOf/0/properties/steps/const").intValue();
                    assertTrue(steps > 0);
                    for (var option : event.get("anyOf")) {
                        assertEquals(steps, option.at("/properties/steps/const").intValue());
                    }
                    total += steps;
                }
                assertEquals(capacity, total);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"2,4", "3,4", "4,4", "5,4", "6,8", "7,8", "9,8", "12,8"})
    void allPatternsFillTheMeter(int numerator, int denominator) {
        String input = """
                {"context":{"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":%d,"denominator":%d},
                 "measureCount":1},"progression":{"measures":[{"chords":[
                 {"root":"C","quality":"MAJOR","bass":"C","units":%d}]}]},"range":{"lowMidi":0,"highMidi":127}}
                """.formatted(numerator, denominator, numerator);
        var prepared = builder.prepare(parser.parseRequest(input));
        var rhythms = prepared.format().at("/properties/measures/items/properties/events/anyOf");
        assertFalse(rhythms.isEmpty());
        for (var rhythm : rhythms) {
            int total = 0;
            for (var slot : rhythm.get("prefixItems")) {
                total += slot.at("/anyOf/0/properties/steps/const").intValue();
            }
            assertEquals(numerator * 16 / denominator, total);
        }
    }

    @ParameterizedTest
    @CsvSource({"0,C,-1,true", "0,B#,-2,true", "60,B#,3,true", "60,B#,4,false",
            "59,Cb,4,true", "59,Cb,3,false", "127,G,9,true", "127,G#,9,false"})
    void constrainsWrittenPitchAndExactDurations(int midi, String name, int octave, boolean allowed) {
        var request = parser.parseRequest(INPUT.replace("55", Integer.toString(midi))
                .replace("70", Integer.toString(midi)));
        var schema = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(builder.prepare(request).format());
        String bar = """
                {"events":[{"type":"NOTE","pitchClass":"%s","octave":%d,"steps":6},{"type":"REST","steps":6}]}
                """.formatted(name, octave);
        String aligned = bar.replace("\"steps\":6}", "\"steps\":4}").replace("\"REST\",\"steps\":4", "\"REST\",\"steps\":8");
        String output = "{\"measures\":[" + aligned + "," + bar + "]}";
        assertEquals(allowed, schema.validate(JSON.readTree(output)).isEmpty());
        assertFalse(schema.validate(JSON.readTree(output.replace(aligned, bar))).isEmpty());
        assertFalse(schema.validate(JSON.readTree(output.replace(bar, aligned))).isEmpty());
        assertFalse(schema.validate(JSON.readTree(output.replace("6}", "7}"))).isEmpty());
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
