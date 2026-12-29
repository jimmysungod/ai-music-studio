package com.aimusic.backend.validation;

import com.aimusic.backend.dto.ChordDiagnostic;
import com.aimusic.backend.dto.ChordProgression;
import com.aimusic.backend.dto.ChordRequest;
import com.aimusic.backend.dto.ValidatedProgression;
import com.aimusic.backend.music.Accidental;
import com.aimusic.backend.music.Chord;
import com.aimusic.backend.music.NoteName;
import com.aimusic.backend.music.PitchClass;

import java.util.ArrayList;

import static com.aimusic.backend.dto.ChordDiagnostic.Code.*;

final class ChordProgressionValidator {
    // Only schema-checked spellings reach this conversion.
    static PitchClass pitch(String name) {
        var accidental = switch (name.substring(1)) {
            case "" -> Accidental.NATURAL;
            case "#" -> Accidental.SHARP;
            case "b" -> Accidental.FLAT;
            default -> throw new IllegalArgumentException("Invalid accidental");
        };
        return new PitchClass(NoteName.valueOf(name.substring(0, 1)), accidental);
    }

    ValidatedProgression validate(ChordRequest request, ChordProgression progression) {
        var bars = progression.measures();
        if (bars.size() != request.measureCount()) {
            throw new InvalidChordException(new ChordDiagnostic(MEASURE_COUNT_MISMATCH,
                    "/measures", (long) request.measureCount(), (long) bars.size()));
        }
        var warnings = new ArrayList<ChordDiagnostic>();
        var scale = request.key().scaleSemitones();
        long capacity = request.meter().numerator();
        for (int i = 0; i < bars.size(); i++) {
            String path = "/measures/" + i + "/chords";
            var entries = bars.get(i).chords();
            long total = 0;
            for (int j = 0; j < entries.size(); j++) {
                var entry = entries.get(j);
                String location = path + "/" + j;
                var chord = toChord(entry, location);
                total += entry.units();
                if (total > capacity) {
                    throw new InvalidChordException(new ChordDiagnostic(MEASURE_OVERFLOW,
                            location + "/units", capacity, total));
                }
                if (!scale.containsAll(chord.chordSemitones())) {
                    warnings.add(new ChordDiagnostic(OUT_OF_KEY, location));
                }
            }
            if (total < capacity) {
                throw new InvalidChordException(new ChordDiagnostic(MEASURE_UNDERFULL, path, capacity, total));
            }
        }
        return new ValidatedProgression(progression, warnings);
    }

    private Chord toChord(ChordProgression.Entry entry, String location) {
        var root = pitch(entry.root());
        var bass = pitch(entry.bass());
        try {
            return new Chord(root, entry.quality(), bass);
        } catch (IllegalArgumentException e) {
            throw new InvalidChordException(new ChordDiagnostic(INVALID_BASS, location + "/bass"));
        }
    }
}
