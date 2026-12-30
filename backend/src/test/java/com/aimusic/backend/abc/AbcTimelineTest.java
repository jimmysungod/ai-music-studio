package com.aimusic.backend.abc;

import com.aimusic.backend.dto.ChordProgression;
import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.music.ChordQuality;
import com.aimusic.backend.music.Tempo;
import com.aimusic.backend.music.TimeSignature;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.MelodyParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static com.aimusic.backend.music.ChordQuality.MAJOR;
import static org.junit.jupiter.api.Assertions.*;

class AbcTimelineTest {
    private static final MelodyParser PARSER = new MelodyParser(new ChordProgressionParser());
    private static final TimeSignature METER = new TimeSignature(6, 8);
    private static final ChordProgression.Entry CHORD = new ChordProgression.Entry("C", MAJOR, "C", 3);
    private static final ChordProgression.Bar PAIR = new ChordProgression.Bar(List.of(CHORD, CHORD));

    private Melody.NoteEvent note(int steps) {
        return new Melody.NoteEvent("C", 4, steps);
    }

    @ParameterizedTest
    @CsvSource({"1,1", "3,3", "5,4+1", "7,6+1", "13,12+1", "24,24"})
    void a06SplitsNotesAndRestsWithoutLosingTime(int steps, String expected) {
        var harmony = new ChordProgression.Bar(List.of(new ChordProgression.Entry("C", MAJOR, "C", 12)));
        for (Melody.Event event : List.of(note(steps), new Melody.RestEvent(steps))) {
            var bar = steps == 24 ? new Melody.Bar(List.of(event))
                    : new Melody.Bar(List.of(event, note(24 - steps)));
            var parts = AbcTimeline.split(0, new TimeSignature(12, 8), harmony, bar);
            int cursor = 0;
            var lengths = new java.util.StringJoiner("+");
            for (var part : parts) {
                assertEquals(cursor, part.start());
                assertTrue(part.steps() > 0);
                assertEquals(cursor == 0, part.chord().isPresent());
                cursor += part.steps();
                if (part.eventIndex() == 0) {
                    lengths.add(Integer.toString(part.steps()));
                    assertEquals(event instanceof Melody.NoteEvent && cursor < steps, part.tieToNext());
                }
            }
            assertEquals(expected, lengths.toString());
            assertEquals(24, cursor);
        }
    }

    @Test
    void a07PreservesOneAttackAndTwoIdenticalLabels() {
        var bar = new Melody.Bar(List.of(note(8), note(4)));
        var parts = AbcTimeline.split(0, METER, PAIR, bar);
        assertEquals(List.of(0, 6, 8), parts.stream().map(AbcTimeline.Fragment::start).toList());
        assertEquals(List.of(6, 2, 4), parts.stream().map(AbcTimeline.Fragment::steps).toList());
        assertEquals(List.of(0, 0, 1), parts.stream().map(AbcTimeline.Fragment::eventIndex).toList());
        assertEquals(List.of(true, false, false), parts.stream().map(AbcTimeline.Fragment::tieToNext).toList());
        assertEquals(List.of(0, 6), parts.stream().filter(p -> p.chord().isPresent())
                .map(AbcTimeline.Fragment::start).toList());
        assertThrows(UnsupportedOperationException.class, parts::clear);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "NOTE|8|\"C\"C6- \"Dm/F\"C2 C4",
            "NOTE|6|\"C\"C6 \"Dm/F\"C6",
            "REST|8|\"C\"z6 \"Dm/F\"z2 C4",
            "REST|5|\"C\"z4 z C- \"Dm/F\"C6",
            "NOTE|5|\"C\"C4- C C- \"Dm/F\"C6"
    })
    void a08WritesLabelsOnTheCorrectSideOfTheBoundary(String type, int steps, String expected) {
        String request = """
                {"context":{"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":6,"denominator":8},"measureCount":1},
                 "progression":{"measures":[{"chords":[
                   {"root":"C","quality":"MAJOR","bass":"C","units":3},
                   {"root":"D","quality":"MINOR","bass":"F","units":3}]}]},
                 "range":{"lowMidi":60,"highMidi":72}}
                """;
        String pitch = type.equals("NOTE") ? "\"pitchClass\":\"C\",\"octave\":4," : "";
        String melody = """
                {"measures":[{"events":[{"type":"%s",%s"steps":%d},
                  {"type":"NOTE","pitchClass":"C","octave":4,"steps":%d}]}]}
                """.formatted(type, pitch, steps, 12 - steps);
        var input = AbcScoreInput.parse(PARSER, request, melody, new Tempo(120));
        assertEquals(expected, new AbcMeasureWriter().write(input, 0));
    }

    @ParameterizedTest
    @CsvSource({"C,MAJOR,C,C", "C,MAJOR,E,C/E", "C,MAJOR,G,C/G", "C,MAJOR,B#,C",
            "D,MINOR,D,Dm", "D,MINOR,F,Dm/F", "D,MINOR,A,Dm/A", "Db,MAJOR,Ab,Db/Ab", "F#,MINOR,A,F#m/A"})
    void a09WritesOriginalSpellingAndOnlyInvertedBass(String root, ChordQuality quality, String bass, String label) {
        var entry = new ChordProgression.Entry(root, quality, bass, 1);
        assertEquals("\"" + label + "\"", AbcChordWriter.write(entry));
    }

    @Test
    void rejectsInconsistentTimelinesWithSourcePath() {
        var shortBar = new Melody.Bar(List.of(note(11)));
        var melody = assertThrows(AbcConversionException.class, () -> AbcTimeline.split(2, METER, PAIR, shortBar));
        assertEquals(AbcConversionException.Code.TIMELINE_MISMATCH, melody.code());
        assertEquals("/melody/measures/2", melody.path());
        var incomplete = new ChordProgression.Bar(List.of(CHORD));
        var harmony = assertThrows(AbcConversionException.class, () -> AbcTimeline.split(2, METER, incomplete, shortBar));
        assertEquals("/progression/measures/2", harmony.path());
    }
}
