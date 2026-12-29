package com.aimusic.backend;

import com.aimusic.backend.music.Accidental;
import com.aimusic.backend.music.Measure;
import com.aimusic.backend.music.Note;
import com.aimusic.backend.music.NoteDuration;
import com.aimusic.backend.music.NoteName;
import com.aimusic.backend.music.Pitch;
import com.aimusic.backend.music.Rest;
import com.aimusic.backend.music.TimeSignature;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.MelodyParser;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Check the published examples against both schemas and runtime validation. */
class MelodyContractExamplesTest {
    private static final Path DOCS = Path.of("../docs");
    private static final JsonMapper JSON = JsonMapper.shared();
    private static Schema envelope;
    private static Schema melody;
    private static ObjectNode input;
    private static ObjectNode output;

    @BeforeAll
    static void loadExamples() throws IOException {
        var registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
        envelope = registry.getSchema(JSON.readTree(MelodyContractExamplesTest.class
                .getResourceAsStream("/schema/melody-request-v1.schema.json")));
        melody = registry.getSchema(JSON.readTree(MelodyContractExamplesTest.class
                .getResourceAsStream("/schema/melody-v1.schema.json")));
        String fence = "```";
        var examples = Files.readString(DOCS.resolve("M07_MELODY_CONTRACT.md")).split(fence + "json");
        input = (ObjectNode) JSON.readTree(examples[1].split(fence)[0]);
        output = (ObjectNode) JSON.readTree(examples[2].split(fence)[0]);
    }

    @Test
    void requestUsesValidChordContextAndProgression() {
        assertTrue(envelope.validate(input).isEmpty());
        var parser = new ChordProgressionParser();
        var context = parser.parseRequest(input.get("context").toString());
        var validated = parser.parse(input.get("progression").toString(), context);
        assertTrue(validated.warnings().isEmpty());
        assertTrue(melody.validate(output).isEmpty());
        var melodies = new MelodyParser(parser);
        var result = melodies.parse(output.toString(), melodies.parseRequest(input.toString()));
        assertEquals(output, JSON.valueToTree(result.melody()));
        assertTrue(result.warnings().isEmpty());
        assertEquals(context.measureCount(), output.get("measures").size());

        var events = output.at("/measures/0/events");
        var chords = validated.progression().measures().getFirst().chords();
        int boundary = chords.getFirst().units() * (16 / context.meter().denominator());
        assertEquals(8, boundary);
        assertEquals(boundary, events.at("/0/steps").intValue() + events.at("/1/steps").intValue());
        assertEquals("REST", events.at("/1/type").asString());
        var first = new Note(new Pitch(NoteName.C, Accidental.NATURAL, 4), NoteDuration.QUARTER);
        var last = new Note(new Pitch(NoteName.G, Accidental.NATURAL, 4), NoteDuration.HALF);
        var bar = new Measure(context.meter(), List.of(first, new Rest(NoteDuration.QUARTER), last));
        assertEquals(bar.events().size(), events.size());
        assertEquals(Measure.Status.COMPLETE, bar.validate().status());
        for (int i = 0; i < bar.events().size(); i++) {
            var event = bar.events().get(i);
            var example = events.get(i);
            assertEquals(event.duration(), NoteDuration.of(example.get("steps").intValue(), 16));
            if (event instanceof Note note) {
                assertEquals(note.pitch().name().name(), example.get("pitchClass").asString());
                assertEquals(note.pitch().octave(), example.get("octave").intValue());
                assertTrue(note.pitch().toMidiNumber() >= input.at("/range/lowMidi").intValue());
                assertTrue(note.pitch().toMidiNumber() <= input.at("/range/highMidi").intValue());
            }
        }
    }

    @Test
    void compoundMeterAndSimpleMeterShareCapacityButNotChordUnitSize() {
        var compound = new TimeSignature(6, 8);
        var simple = new TimeSignature(3, 4);
        assertEquals(simple.capacity(), compound.capacity());
        assertEquals(2, 16 / compound.denominator());
        assertEquals(4, 16 / simple.denominator());
        var halfBar = NoteDuration.of(3L * (16 / compound.denominator()), 16);
        assertEquals(NoteDuration.of(6, 16), halfBar);
        var bar = new Measure(compound, List.of(new Rest(halfBar),
                new Note(new Pitch(NoteName.G, Accidental.NATURAL, 4), halfBar)));
        assertEquals(Measure.Status.COMPLETE, bar.validate().status());
    }

    @Test
    void shapeAloneCannotEnforceMeterCapacity() {
        for (int steps : List.of(15, 17)) {
            var candidate = output.deepCopy();
            var last = (ObjectNode) candidate.at("/measures/0/events/2");
            last.put("steps", steps - 8);
            assertTrue(melody.validate(candidate).isEmpty());
            var measure = new Measure(new TimeSignature(4, 4), List.of(
                    new Note(new Pitch(NoteName.C, Accidental.NATURAL, 4), NoteDuration.QUARTER),
                    new Rest(NoteDuration.QUARTER),
                    new Note(new Pitch(NoteName.G, Accidental.NATURAL, 4),
                            NoteDuration.of(last.get("steps").intValue(), 16))));
            var validation = measure.validate();
            assertEquals(steps < 16 ? Measure.Status.MEASURE_UNDERFULL : Measure.Status.MEASURE_OVERFLOW,
                    validation.status());
            assertEquals(NoteDuration.SIXTEENTH, validation.difference().orElseThrow());
            if (steps > 16) assertEquals(3, validation.firstOverflowEvent().orElseThrow());
        }
    }

    @Test
    void rejectsMalformedEnvelopeAndOutOfBoundsMidi() {
        var missing = input.deepCopy();
        missing.remove("progression");
        assertFalse(envelope.validate(missing).isEmpty());
        var copy = input.deepCopy();
        ((ObjectNode) copy.get("range")).put("highMidi", 128);
        assertFalse(envelope.validate(copy).isEmpty());
    }

    @Test
    void rejectsExtraFieldsAndMissingPitches() {
        var rest = output.deepCopy();
        ((ObjectNode) rest.at("/measures/0/events/1")).put("octave", 4);
        assertFalse(melody.validate(rest).isEmpty());
        var note = output.deepCopy();
        ((ObjectNode) note.at("/measures/0/events/0")).remove("pitchClass");
        assertFalse(melody.validate(note).isEmpty());
        assertFalse(melody.validate(output.deepCopy().put("tempo", 120)).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "25", "1.5", "\"4\"", "null"})
    void rejectsMalformedSteps(String token) {
        var copy = output.deepCopy();
        ((ObjectNode) copy.at("/measures/0/events/0")).set("steps", JSON.readTree(token));
        assertFalse(melody.validate(copy).isEmpty());
    }

    @Test
    void pitchChecksPhysicalRangeBeyondSchemaBounds() {
        assertEquals(0, new Pitch(NoteName.B, Accidental.SHARP, -2).toMidiNumber());
        assertEquals(127, new Pitch(NoteName.G, Accidental.NATURAL, 9).toMidiNumber());
        assertThrows(IllegalArgumentException.class, () -> new Pitch(NoteName.G, Accidental.SHARP, 9));
    }
}
