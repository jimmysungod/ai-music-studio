package com.aimusic.backend.validation;

import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.dto.MelodyDiagnostic;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.dto.ValidatedMelody;
import com.aimusic.backend.music.Measure;
import com.aimusic.backend.music.MusicalEvent;
import com.aimusic.backend.music.Note;
import com.aimusic.backend.music.NoteDuration;
import com.aimusic.backend.music.Pitch;
import com.aimusic.backend.music.Rest;

import java.util.ArrayList;
import java.util.List;

import static com.aimusic.backend.dto.MelodyDiagnostic.Code.*;

final class MelodyValidator {
    ValidatedMelody validate(MelodyRequest request, Melody melody) {
        int count = request.context().measureCount();
        if (melody.measures().size() != count) {
            throw mismatch(MEASURE_COUNT_MISMATCH, "/measures", count, melody.measures().size());
        }

        var bars = new ArrayList<Measure>();
        for (int i = 0; i < count; i++) {
            bars.add(validateBar(request, melody.measures().get(i).events(), i));
        }
        if (bars.stream().flatMap(bar -> bar.events().stream()).noneMatch(Note.class::isInstance)) {
            throw new InvalidMelodyException(EMPTY_MELODY, "/measures");
        }
        return new ValidatedMelody(melody, MelodyHarmony.warnings(request, bars));
    }

    private Measure validateBar(MelodyRequest request, List<Melody.Event> events, int index) {
        var meter = request.context().meter();
        int capacity = meter.numerator() * (16 / meter.denominator());
        String base = "/measures/" + index + "/events";
        var voice = new ArrayList<MusicalEvent>();
        int total = 0;
        for (int i = 0; i < events.size(); i++) {
            var event = events.get(i);
            var duration = NoteDuration.of(event.steps(), 16);
            String path = base + "/" + i;
            voice.add(switch (event) {
                case Melody.NoteEvent n -> new Note(pitch(n, request.range(), path), duration);
                case Melody.RestEvent r -> new Rest(duration);
            });
            total += event.steps();
            if (total > capacity) throw mismatch(MEASURE_OVERFLOW, path + "/steps", capacity, total);
        }
        var bar = new Measure(meter, voice);
        if (bar.validate().status() == Measure.Status.MEASURE_UNDERFULL) {
            throw mismatch(MEASURE_UNDERFULL, base, capacity, total);
        }
        return bar;
    }

    private Pitch pitch(Melody.NoteEvent note, MelodyRequest.Range range, String path) {
        var spelling = ChordProgressionValidator.pitch(note.pitchClass());
        Pitch pitch;
        try {
            pitch = spelling.atOctave(note.octave());
        } catch (IllegalArgumentException e) {
            throw new InvalidMelodyException(INVALID_PITCH, path);
        }
        int midi = pitch.toMidiNumber();
        int nearest = Math.clamp(midi, range.lowMidi(), range.highMidi());
        if (nearest != midi) throw mismatch(PITCH_OUT_OF_RANGE, path, nearest, midi);
        return pitch;
    }

    private InvalidMelodyException mismatch(MelodyDiagnostic.Code code, String path, long expected, long actual) {
        return new InvalidMelodyException(new MelodyDiagnostic(code, path, expected, actual, null));
    }
}
