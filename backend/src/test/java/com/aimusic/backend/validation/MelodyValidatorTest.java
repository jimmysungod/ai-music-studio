package com.aimusic.backend.validation;

import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.validation.core.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Optional;

import static com.aimusic.backend.validation.core.Code.*;
import static org.junit.jupiter.api.Assertions.*;

class MelodyValidatorTest {
    private static final MelodyRequest REQUEST = new MelodyParser(new ChordProgressionParser()).parseRequest("""
            {"context":{"key":{"tonic":"C","mode":"MAJOR"},"meter":{"numerator":4,"denominator":4},"measureCount":1},
             "progression":{"measures":[{"chords":[
               {"root":"C","quality":"MAJOR","bass":"C","units":2},
               {"root":"F","quality":"MAJOR","bass":"F","units":2}]}]},
             "range":{"lowMidi":60,"highMidi":72}}
            """);
    private final MelodyValidator validator = new MelodyValidator();

    private Melody draft(Melody.Event... events) {
        return new Melody(List.of(new Melody.Bar(List.of(events))));
    }

    private Diagnostic error(Melody melody) {
        return assertInstanceOf(Rejected.class, validator.validate(REQUEST, melody)).error();
    }

    @Test
    void preservesEachRelatedChordInTimeOrder() {
        var melody = draft(new Melody.NoteEvent("C#", 4, 16));
        var result = validator.validate(REQUEST, melody);
        assertTrue(result instanceof Accepted<Melody>);
        var accepted = (Accepted<Melody>) result;
        assertSame(melody, accepted.value());
        var notices = accepted.notices();
        assertEquals(List.of(OUT_OF_KEY, ACCENT_NON_CHORD, HELD_NON_CHORD),
                notices.stream().map(Diagnostic::code).toList());
        assertTrue(notices.getFirst().related().isEmpty());
        for (int i = 0; i < 2; i++) {
            var notice = notices.get(i + 1);
            assertEquals(new Location(Document.MELODY, "/measures/0/events/0"), notice.at());
            assertEquals(new Location(Document.REQUEST, "/progression/measures/0/chords/" + i),
                    notice.related().orElseThrow());
        }
    }

    @ParameterizedTest
    @CsvSource({"Cb,4,60,59", "C#,5,72,73"})
    void rangeErrorPrecedesOverflowAndSuppressesEarlierNotices(String name, int octave, int bound, int actual) {
        var failure = error(draft(new Melody.NoteEvent("C#", 4, 12), new Melody.NoteEvent(name, octave, 8)));
        assertEquals(PITCH_OUT_OF_RANGE, failure.code());
        assertEquals("/measures/0/events/1", failure.at().pointer());
        assertEquals(Optional.of(new Comparison(Unit.MIDI, bound, actual)), failure.comparison());
    }

    @Test
    void invalidPitchHasNoMidiComparison() {
        var failure = error(draft(new Melody.NoteEvent("G#", 9, 16)));
        assertEquals(INVALID_PITCH, failure.code());
        assertTrue(failure.comparison().isEmpty());
    }

    @Test
    void restOnlyDraftMustFirstHaveValidCapacity() {
        var failure = error(draft(new Melody.RestEvent(15)));
        assertEquals(MEASURE_UNDERFULL, failure.code());
        assertEquals(new Comparison(Unit.SIXTEENTH_STEPS, 16, 15), failure.comparison().orElseThrow());
        assertEquals(EMPTY_MELODY, error(draft(new Melody.RestEvent(16))).code());
    }

    @Test
    void firstOverflowStopsBeforeInvalidPitch() {
        var failure = error(draft(new Melody.RestEvent(12), new Melody.RestEvent(8),
                new Melody.NoteEvent("G#", 9, 4)));
        assertEquals(MEASURE_OVERFLOW, failure.code());
        assertEquals("/measures/0/events/1/steps", failure.at().pointer());
        assertEquals(new Comparison(Unit.SIXTEENTH_STEPS, 16, 20), failure.comparison().orElseThrow());
    }
}
