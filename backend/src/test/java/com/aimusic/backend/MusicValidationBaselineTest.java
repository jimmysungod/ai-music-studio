package com.aimusic.backend;

import com.aimusic.backend.dto.ChordDiagnostic;
import com.aimusic.backend.dto.MelodyDiagnostic;
import com.aimusic.backend.music.Measure;
import com.aimusic.backend.music.Note;
import com.aimusic.backend.music.NoteDuration;
import com.aimusic.backend.music.Rest;
import com.aimusic.backend.music.TimeSignature;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.InvalidChordException;
import com.aimusic.backend.validation.InvalidMelodyException;
import com.aimusic.backend.validation.MelodyParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static com.aimusic.backend.dto.MelodyDiagnostic.Code.*;
import static org.junit.jupiter.api.Assertions.*;

/** Cross-layer behavior before extracting the M08 rules. */
class MusicValidationBaselineTest {
    private final ChordProgressionParser chords = new ChordProgressionParser();
    private final MelodyParser melodies = new MelodyParser(chords);

    private String context(int numerator, int denominator) {
        return """
                {"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":%d,"denominator":%d},"measureCount":1}
                """.formatted(numerator, denominator);
    }

    private String progression(int first, int second) {
        return """
                {"measures":[{"chords":[{"root":"C","quality":"MAJOR","bass":"C","units":%d},
                                        {"root":"G","quality":"MAJOR","bass":"G","units":%d}]}]}
                """.formatted(first, second);
    }

    private String request(String context, String progression) {
        return """
                {"context":%s,"progression":%s,"range":{"lowMidi":60,"highMidi":72}}
                """.formatted(context, progression);
    }

    @Test
    void draftCountsAllEventsButGenerationStopsBeforeLaterPitchError() {
        var meter = new TimeSignature(4, 4);
        var tonic = chords.parseRequest(context(4, 4)).key().tonic();
        var draft = new Measure(meter, List.of(new Rest(NoteDuration.of(12, 16)),
                new Rest(NoteDuration.of(8, 16)), new Note(tonic.atOctave(3), NoteDuration.of(4, 16))));
        var report = draft.validate();
        assertEquals(Measure.Status.MEASURE_OVERFLOW, report.status());
        assertEquals(2, report.firstOverflowEvent().orElseThrow());
        assertEquals(NoteDuration.of(24, 16), report.totalDuration().orElseThrow());
        assertEquals(NoteDuration.of(8, 16), report.difference().orElseThrow());

        var input = melodies.parseRequest(request(context(4, 4), progression(2, 2)));
        var output = """
                {"measures":[{"events":[{"type":"REST","steps":12},{"type":"REST","steps":8},
                    {"type":"NOTE","pitchClass":"C","octave":3,"steps":4}]}]}
                """;
        var error = assertThrows(InvalidMelodyException.class, () -> melodies.parse(output, input));
        assertEquals(new MelodyDiagnostic(MEASURE_OVERFLOW, "/measures/0/events/1/steps", 16L, 20L, null),
                error.diagnostic());
    }

    @Test
    void pitchErrorPrecedesOverflowOnTheSameEvent() {
        var input = melodies.parseRequest(request(context(4, 4), progression(2, 2)));
        var output = """
                {"measures":[{"events":[{"type":"REST","steps":12},
                    {"type":"NOTE","pitchClass":"C","octave":3,"steps":8}]}]}
                """;
        var error = assertThrows(InvalidMelodyException.class, () -> melodies.parse(output, input));
        assertEquals(new MelodyDiagnostic(PITCH_OUT_OF_RANGE, "/measures/0/events/1", 60L, 48L, null),
                error.diagnostic());
    }

    @Test
    void compoundMeterKeepsChordUnitsAndMelodyStepsSeparate() {
        var context = context(6, 8);
        var settings = chords.parseRequest(context);
        var overflow = assertThrows(InvalidChordException.class, () -> chords.parse(progression(3, 4), settings));
        assertEquals(new ChordDiagnostic(ChordDiagnostic.Code.MEASURE_OVERFLOW,
                "/measures/0/chords/1/units", 6L, 7L), overflow.diagnostic());
        var nested = assertThrows(InvalidMelodyException.class,
                () -> melodies.parseRequest(request(context, progression(3, 4))));
        assertEquals(new MelodyDiagnostic(MEASURE_OVERFLOW,
                "/progression/measures/0/chords/1/units", 6L, 7L, null), nested.diagnostic());

        var input = melodies.parseRequest(request(context, progression(3, 3)));
        var output = """
                {"measures":[{"events":[{"type":"NOTE","pitchClass":"C","octave":4,"steps":6},
                                        {"type":"REST","steps":5}]}]}
                """;
        var underfill = assertThrows(InvalidMelodyException.class, () -> melodies.parse(output, input));
        assertEquals(new MelodyDiagnostic(MEASURE_UNDERFULL, "/measures/0/events", 12L, 11L, null),
                underfill.diagnostic());
    }

    @Test
    void invalidBassPrecedesOverflowAtTheSameChord() {
        var settings = chords.parseRequest(context(4, 4));
        var output = progression(2, 3).replace("\"bass\":\"G\"", "\"bass\":\"F\"");
        var error = assertThrows(InvalidChordException.class, () -> chords.parse(output, settings));
        assertEquals(new ChordDiagnostic(ChordDiagnostic.Code.INVALID_BASS, "/measures/0/chords/1/bass"),
                error.diagnostic());
    }

    @ParameterizedTest
    @CsvSource({"2,4,1,false", "3,4,2,false", "4,4,2,true", "5,4,3,true",
            "6,8,3,true", "7,8,2,true", "9,8,6,true", "12,8,9,true"})
    void chordBoundarySeparatesReleaseOnsetAndSustain(int n, int d, int split, boolean accented) {
        var input = melodies.parseRequest(request(context(n, d), progression(split, n - split)));
        int left = split * (16 / d);
        int right = (n - split) * (16 / d);
        String chord = "/progression/measures/0/chords/1";
        // C belongs to the first triad only. A change on a weak beat does not create an accent.
        String release = """
                {"measures":[{"events":[{"type":"NOTE","pitchClass":"C","octave":4,"steps":%d},
                                        {"type":"REST","steps":%d}]}]}
                """;
        String onset = """
                {"measures":[{"events":[{"type":"REST","steps":%d},
                                        {"type":"NOTE","pitchClass":"C","octave":4,"steps":%d}]}]}
                """;
        assertTrue(melodies.parse(release.formatted(left, right), input).warnings().isEmpty());
        var accent = new MelodyDiagnostic(ACCENT_NON_CHORD, "/measures/0/events/1", null, null, chord);
        assertEquals(accented ? List.of(accent) : List.of(),
                melodies.parse(onset.formatted(left, right), input).warnings());
        var held = new MelodyDiagnostic(HELD_NON_CHORD, "/measures/0/events/0", null, null, chord);
        assertEquals(List.of(held), melodies.parse(release.formatted(left + 1, right - 1), input).warnings());
    }

    @Test
    void equalCapacityDoesNotMakeCutTimeASupportedMelodyMeter() {
        var context = context(2, 2);
        var settings = chords.parseRequest(context);
        assertEquals(new TimeSignature(4, 4).capacity(), settings.meter().capacity());
        assertEquals(new TimeSignature(2, 2), settings.meter());
        assertTrue(chords.parse(progression(1, 1), settings).warnings().isEmpty());
        var error = assertThrows(InvalidMelodyException.class,
                () -> melodies.parseRequest(request(context, progression(1, 1))));
        assertEquals(new MelodyDiagnostic(UNSUPPORTED_METER, "/context/meter"), error.diagnostic());
    }
}
