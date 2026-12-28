package com.aimusic.backend;

import com.aimusic.backend.dto.OllamaOptions;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OllamaOptionsTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void omitsAllUnspecifiedOptions() {
        var options = new OllamaOptions(null, null, null, null, null, null);
        assertEquals("{}", mapper.writeValueAsString(options));
    }

    @Test
    void preservesExplicitZerosWhileOmittingMissingFields() {
        var options = new OllamaOptions(0.0, null, null, 0, null, null);
        assertEquals(mapper.readTree("""
                {"temperature": 0.0, "seed": 0}
                """), mapper.valueToTree(options));
    }

    @Test
    void mapsAllSixOptionsToOllamaFieldNames() {
        var options = new OllamaOptions(0.7, 40, 0.9, 42, 512, 4096);
        var expected = mapper.readTree("""
                {
                  "temperature": 0.7,
                  "top_k": 40,
                  "top_p": 0.9,
                  "seed": 42,
                  "num_predict": 512,
                  "num_ctx": 4096
                }
                """);
        assertEquals(expected, mapper.valueToTree(options));
    }
}
