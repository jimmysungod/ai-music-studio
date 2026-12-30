package com.aimusic.backend.validation;

import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.dto.ValidatedMelody;
import com.aimusic.backend.validation.core.Accepted;
import com.aimusic.backend.validation.core.Rejected;
import com.aimusic.backend.validation.core.Severity;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

import java.util.Objects;
import java.util.function.Supplier;

import static com.aimusic.backend.dto.MelodyDiagnostic.Code.*;
import static com.aimusic.backend.validation.StrictMusicJson.MAPPER;

@Component
public final class MelodyParser {
    private static final SchemaRegistry REGISTRY = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
    private static final Schema REQUEST = REGISTRY.getSchema(MelodySchema.request());
    private static final Schema OUTPUT = REGISTRY.getSchema(MelodySchema.definition());

    private final ChordProgressionParser chords;
    private final MelodyValidator validator = new MelodyValidator();

    public MelodyParser(ChordProgressionParser chords) {
        this.chords = chords;
    }

    public MelodyRequest parseRequest(String json) {
        var root = read(json, REQUEST);
        var context = nested("/context", () -> chords.parseRequest(root.get("context").toString()));
        if (!MelodyMeter.supported(context.meter())) {
            throw new InvalidMelodyException(UNSUPPORTED_METER, "/context/meter");
        }
        var harmony = nested("/progression", () -> chords.parse(root.get("progression").toString(), context));
        int low = integer(root.at("/range/lowMidi"), "/range/lowMidi");
        int high = integer(root.at("/range/highMidi"), "/range/highMidi");
        if (low > high) throw new InvalidMelodyException(INVALID_RANGE, "/range");
        return new MelodyRequest(context, harmony.progression(), new MelodyRequest.Range(low, high), harmony.warnings());
    }

    private <T> T nested(String prefix, Supplier<T> parse) {
        try {
            return parse.get();
        } catch (InvalidChordException e) {
            throw new InvalidMelodyException(V1DiagnosticMapper.nestedChord(prefix, e.diagnostic()));
        }
    }

    public ValidatedMelody parse(String json, MelodyRequest request) {
        Objects.requireNonNull(request, "request");
        var root = read(json, OUTPUT);
        var bars = root.get("measures");
        for (int i = 0; i < bars.size(); i++) {
            var events = bars.get(i).get("events");
            for (int j = 0; j < events.size(); j++) {
                var event = events.get(j);
                String path = "/measures/" + i + "/events/" + j;
                integer(event.get("steps"), path + "/steps");
                if (event.has("octave")) integer(event.get("octave"), path + "/octave");
            }
        }
        return switch (validator.validate(request, MAPPER.treeToValue(root, Melody.class))) {
            case Rejected<Melody> failure ->
                    throw new InvalidMelodyException(V1DiagnosticMapper.toMelody(failure.error()));
            case Accepted<Melody> success -> new ValidatedMelody(success.value(),
                    success.notices().stream()
                            .filter(notice -> notice.severity() != Severity.SUGGESTION)
                            .map(V1DiagnosticMapper::toMelody).toList());
        };
    }

    private int integer(JsonNode node, String path) {
        if (!StrictMusicJson.isInteger(node)) throw new InvalidMelodyException(INVALID_SCHEMA, path);
        return node.intValue();
    }

    private JsonNode read(String json, Schema schema) {
        if (json == null || json.isBlank()) throw new InvalidMelodyException(INVALID_JSON, "");
        try {
            var root = MAPPER.readTree(json);
            var path = StrictMusicJson.firstInvalidPath(schema, root);
            if (path != null) throw new InvalidMelodyException(INVALID_SCHEMA, path);
            return root;
        } catch (JacksonException e) {
            throw new InvalidMelodyException(INVALID_JSON, "");
        }
    }
}
