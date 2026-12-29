package com.aimusic.backend.validation;

import com.aimusic.backend.dto.ChordDiagnostic;
import com.aimusic.backend.dto.ChordProgression;
import com.aimusic.backend.dto.ChordRequest;
import com.aimusic.backend.dto.ValidatedProgression;
import com.aimusic.backend.music.Mode;
import com.aimusic.backend.music.MusicalKey;
import com.aimusic.backend.music.TimeSignature;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

import static com.aimusic.backend.dto.ChordDiagnostic.Code.*;

public final class ChordProgressionParser {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();
    private static final Schema REQUEST = load("chord-request-v1");
    private static final Schema RESPONSE = load("chord-progression-v1");
    private final ChordProgressionValidator validator = new ChordProgressionValidator();

    private static Schema load(String name) {
        try (var input = ChordProgressionParser.class.getResourceAsStream("/schema/" + name + ".schema.json")) {
            if (input == null) {
                throw new IllegalStateException("Missing schema " + name);
            }
            return SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                    .getSchema(JSON.readTree(input));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load schema " + name, e);
        }
    }

    public ChordRequest parseRequest(String json) {
        var root = read(json, REQUEST);
        var key = root.get("key");
        var meter = root.get("meter");
        int numerator = integer(meter.get("numerator"), "/meter/numerator");
        int denominator = integer(meter.get("denominator"), "/meter/denominator");
        if (Integer.bitCount(denominator) != 1) {
            throw new InvalidChordException(new ChordDiagnostic(INVALID_METER, "/meter/denominator"));
        }
        var tonic = ChordProgressionValidator.pitch(key.get("tonic").asString());
        return new ChordRequest(new MusicalKey(tonic, Mode.valueOf(key.get("mode").asString())),
                new TimeSignature(numerator, denominator), integer(root.get("measureCount"), "/measureCount"));
    }

    public ValidatedProgression parse(String response, ChordRequest request) {
        var root = read(response, RESPONSE);
        var bars = root.get("measures");
        for (int i = 0; i < bars.size(); i++) {
            var chords = bars.get(i).get("chords");
            for (int j = 0; j < chords.size(); j++) {
                integer(chords.get(j).get("units"), "/measures/" + i + "/chords/" + j + "/units");
            }
        }
        return validator.validate(request, JSON.treeToValue(root, ChordProgression.class));
    }

    // Draft 2020-12 also accepts 2.0 as an integer. Require integer tokens on the wire.
    private int integer(JsonNode node, String path) {
        if (!node.isIntegralNumber() || !node.canConvertToInt()) {
            throw new InvalidChordException(new ChordDiagnostic(INVALID_SCHEMA, path));
        }
        return node.intValue();
    }

    private JsonNode read(String json, Schema schema) {
        if (json == null || json.isBlank()) {
            throw new InvalidChordException(new ChordDiagnostic(INVALID_JSON, ""));
        }
        try {
            var root = JSON.readTree(json);
            var errors = schema.validate(root);
            if (!errors.isEmpty()) {
                var location = errors.getFirst().getInstanceLocation();
                var pointer = new StringBuilder();
                for (int i = 0; i < location.getNameCount(); i++) {
                    pointer.append('/').append(location.getElement(i).toString()
                            .replace("~", "~0").replace("/", "~1"));
                }
                throw new InvalidChordException(new ChordDiagnostic(INVALID_SCHEMA, pointer.toString()));
            }
            return root;
        } catch (JacksonException e) {
            throw new InvalidChordException(new ChordDiagnostic(INVALID_JSON, ""));
        }
    }
}
