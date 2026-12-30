package com.aimusic.backend.validation;

import com.aimusic.backend.dto.ChordDiagnostic;
import com.aimusic.backend.dto.MelodyDiagnostic;
import com.aimusic.backend.music.*;
import com.aimusic.backend.validation.core.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.aimusic.backend.validation.V1DiagnosticMapper.*;
import static com.aimusic.backend.validation.core.Document.*;
import static org.junit.jupiter.api.Assertions.*;

class V1DiagnosticMapperTest {
    private final Location event = new Location(MELODY, "/measures/0/events/1");

    @ParameterizedTest
    @EnumSource
    void chordRoundTrip(ChordDiagnostic.Code code) {
        var dto = switch (code) {
            case MEASURE_COUNT_MISMATCH, MEASURE_UNDERFULL -> new ChordDiagnostic(code, "/measures", 6L, 5L);
            case MEASURE_OVERFLOW -> new ChordDiagnostic(code, "/units", 6L, 2147483648L);
            default -> new ChordDiagnostic(code, "");
        };
        var result = fromChord(dto, PROGRESSION);
        assertEquals(code.name(), result.code().name());
        assertEquals(dto, toChord(result));
        assertThrows(IllegalArgumentException.class, () -> toMelody(result));
        if (code == ChordDiagnostic.Code.OUT_OF_KEY) {
            assertThrows(IllegalArgumentException.class, () -> nestedChord("/progression", dto));
        } else {
            var nested = nestedChord("/progression", dto);
            assertEquals("/progression" + dto.path(), nested.path());
            assertEquals(dto.actual(), nested.actual());
            assertEquals(code.name(), nested.code().name());
            assertEquals(result.comparison(), fromMelody(nested, REQUEST).comparison());
        }
    }

    @ParameterizedTest
    @EnumSource
    void melodyRoundTrip(MelodyDiagnostic.Code code) {
        var dto = switch (code) {
            case MEASURE_COUNT_MISMATCH, MEASURE_UNDERFULL -> new MelodyDiagnostic(code, "/measures", 12L, 11L, null);
            case MEASURE_OVERFLOW -> new MelodyDiagnostic(code, "/steps", 12L, 13L, null);
            case PITCH_OUT_OF_RANGE -> new MelodyDiagnostic(code, event.pointer(), 60L, 59L, null);
            case ACCENT_NON_CHORD, HELD_NON_CHORD ->
                    new MelodyDiagnostic(code, event.pointer(), null, null, "/progression/measures/0/chords/1");
            default -> new MelodyDiagnostic(code, "");
        };
        var result = fromMelody(dto, MELODY);
        assertEquals(code.name(), result.code().name());
        assertEquals(dto, toMelody(result));
        assertThrows(IllegalArgumentException.class, () -> toChord(result));
    }

    @Test
    void pointerTokensAreEscapedOnce() {
        var root = new Location(REQUEST, "");
        var path = root.child("a~/").index(0).pointer();
        assertEquals("/a~0~1/0", path);
        assertEquals("/context/a~0~1/0", nestedChord("/context",
                new ChordDiagnostic(ChordDiagnostic.Code.INVALID_SCHEMA, path)).path());
        assertThrows(IllegalArgumentException.class, () -> root.index(-1));
        assertThrows(IllegalArgumentException.class, () -> new Location(REQUEST, "/~2"));
        assertThrows(IllegalArgumentException.class, () -> new Location(REQUEST, "relative"));
    }

    @Test
    void comparisonMustMatchDocumentAndCode() {
        assertEquals(Unit.CHORD_UNITS, Code.MEASURE_OVERFLOW.comparisonUnit(REQUEST).orElseThrow());
        assertEquals(Unit.SIXTEENTH_STEPS, Code.MEASURE_OVERFLOW.comparisonUnit(MELODY).orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> new Diagnostic(Code.MEASURE_OVERFLOW, event));
        assertThrows(IllegalArgumentException.class, () -> new Diagnostic(Code.MEASURE_OVERFLOW, event,
                Optional.empty(), Optional.of(new Comparison(Unit.CHORD_UNITS, 6, 7)), Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> fromChord(
                new ChordDiagnostic(ChordDiagnostic.Code.MEASURE_UNDERFULL, "", 6L, 7L), PROGRESSION));
        assertThrows(IllegalArgumentException.class, () -> fromChord(
                new ChordDiagnostic(ChordDiagnostic.Code.MEASURE_UNDERFULL, "", 6L, null), PROGRESSION));
        assertThrows(IllegalArgumentException.class, () -> new Comparison(Unit.MIDI, 127, 128));
        assertThrows(IllegalArgumentException.class, () -> new Diagnostic(Code.HELD_NON_CHORD, event));
    }

    @Test
    void resultsSeparateErrorsAndKeepFirstNoticePerKey() {
        var error = new Diagnostic(Code.INVALID_PITCH, event);
        var warning = new Diagnostic(Code.OUT_OF_KEY, event);
        var advice = suggestion(4);
        var first = held(1);
        var second = held(2);
        var notices = new ArrayList<>(List.of(advice, first, warning, first, second, suggestion(5)));
        var result = new Accepted<>("draft", notices);
        notices.clear();
        assertEquals(List.of(advice, first, warning, second), result.notices());
        assertThrows(UnsupportedOperationException.class, () -> result.notices().clear());
        assertEquals(Severity.SUGGESTION, advice.severity());
        assertThrows(IllegalArgumentException.class, () -> toMelody(advice));
        assertEquals(error, new Rejected<>(error).error());
        assertThrows(IllegalArgumentException.class, () -> new Rejected<>(warning));
        assertThrows(IllegalArgumentException.class, () -> new Accepted<>("draft", List.of(error)));
        assertThrows(NullPointerException.class, () -> new Accepted<>(null, List.of()));
    }

    private Diagnostic suggestion(int octave) {
        return new Diagnostic(Code.ENHARMONIC_SPELLING, event, Optional.empty(), Optional.empty(),
                Optional.of(new Pitch(NoteName.C, Accidental.NATURAL, octave)));
    }

    private Diagnostic held(int index) {
        var chord = new Location(REQUEST, "/progression/measures/0/chords").index(index);
        return new Diagnostic(Code.HELD_NON_CHORD, event, Optional.of(chord), Optional.empty(), Optional.empty());
    }
}
