package com.aimusic.backend.validation;

import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.music.Measure;
import com.aimusic.backend.music.MusicalEvent;
import com.aimusic.backend.music.Note;
import com.aimusic.backend.music.NoteDuration;
import com.aimusic.backend.music.Pitch;
import com.aimusic.backend.music.Rest;
import com.aimusic.backend.validation.core.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.aimusic.backend.validation.core.Code.*;

final class MelodyValidator {
    private static final MeasureRules RULES = new MeasureRules(Document.MELODY);
    private static final Location MEASURES = new Location(Document.MELODY, "/measures");

    ValidationResult<Melody> validate(MelodyRequest request, Melody melody) {
        int count = request.context().measureCount();
        var mismatch = RULES.checkCount(count, melody.measures().size());
        if (mismatch.isPresent()) return new Rejected<>(mismatch.get());

        var bars = new ArrayList<Measure>();
        for (int i = 0; i < count; i++) {
            switch (validateBar(request, melody.measures().get(i).events(), i)) {
                case Rejected<Measure> failure -> { return new Rejected<>(failure.error()); }
                case Accepted<Measure> success -> bars.add(success.value());
            }
        }
        if (bars.stream().flatMap(bar -> bar.events().stream()).noneMatch(Note.class::isInstance)) {
            return new Rejected<>(new Diagnostic(EMPTY_MELODY, MEASURES));
        }
        var notices = new ArrayList<>(MelodyHarmony.warnings(request, bars));
        notices.addAll(new MelodySpelling(request.context().key()).suggestions(bars));
        return new Accepted<>(melody, notices);
    }

    private ValidationResult<Measure> validateBar(MelodyRequest request, List<Melody.Event> events, int index) {
        var meter = request.context().meter();
        var capacity = RULES.startMeasure(index, meter.numerator() * (16 / meter.denominator()));
        var base = MEASURES.index(index).child("events");
        var voice = new ArrayList<MusicalEvent>();
        for (int i = 0; i < events.size(); i++) {
            var event = events.get(i);
            var duration = NoteDuration.of(event.steps(), 16);
            switch (event) {
                case Melody.NoteEvent note -> {
                    var at = base.index(i);
                    var spelling = ChordProgressionValidator.pitch(note.pitchClass());
                    Pitch pitch;
                    try {
                        pitch = spelling.atOctave(note.octave());
                    } catch (IllegalArgumentException e) {
                        return new Rejected<>(new Diagnostic(INVALID_PITCH, at));
                    }
                    var rangeError = checkRange(pitch, request.range(), at);
                    if (rangeError.isPresent()) return new Rejected<>(rangeError.get());
                    voice.add(new Note(pitch, duration));
                }
                case Melody.RestEvent rest -> voice.add(new Rest(duration));
            }
            var overflow = capacity.add(event.steps());
            if (overflow.isPresent()) return new Rejected<>(overflow.get());
        }
        var incomplete = capacity.finish();
        if (incomplete.isPresent()) return new Rejected<>(incomplete.get());
        return new Accepted<>(new Measure(meter, voice), List.of());
    }

    private Optional<Diagnostic> checkRange(Pitch pitch, MelodyRequest.Range range, Location at) {
        int midi = pitch.toMidiNumber();
        int nearest = Math.clamp(midi, range.lowMidi(), range.highMidi());
        if (nearest == midi) return Optional.empty();
        var comparison = new Comparison(Unit.MIDI, nearest, midi);
        return Optional.of(new Diagnostic(PITCH_OUT_OF_RANGE, at, Optional.empty(),
                Optional.of(comparison), Optional.empty()));
    }
}
