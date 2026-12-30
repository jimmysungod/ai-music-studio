package com.aimusic.backend.validation;

import com.aimusic.backend.dto.ChordDiagnostic;
import com.aimusic.backend.dto.ChordProgression;
import com.aimusic.backend.dto.ChordRequest;
import com.aimusic.backend.dto.ValidatedProgression;
import com.aimusic.backend.music.Accidental;
import com.aimusic.backend.music.Chord;
import com.aimusic.backend.music.NoteName;
import com.aimusic.backend.music.PitchClass;
import com.aimusic.backend.validation.core.Diagnostic;
import com.aimusic.backend.validation.core.Document;
import com.aimusic.backend.validation.core.MeasureRules;

import java.util.ArrayList;

import static com.aimusic.backend.dto.ChordDiagnostic.Code.*;

final class ChordProgressionValidator {
    private static final MeasureRules MEASURES = new MeasureRules(Document.PROGRESSION);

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
        MEASURES.checkCount(request.measureCount(), bars.size()).ifPresent(this::reject);
        var warnings = new ArrayList<ChordDiagnostic>();
        var scale = request.key().scaleSemitones();
        for (int i = 0; i < bars.size(); i++) {
            String path = "/measures/" + i + "/chords";
            var entries = bars.get(i).chords();
            var capacity = MEASURES.startMeasure(i, request.meter().numerator());
            for (int j = 0; j < entries.size(); j++) {
                var entry = entries.get(j);
                String location = path + "/" + j;
                var chord = toChord(entry, location);
                capacity.add(entry.units()).ifPresent(this::reject);
                if (!scale.containsAll(chord.chordSemitones())) {
                    warnings.add(new ChordDiagnostic(OUT_OF_KEY, location));
                }
            }
            capacity.finish().ifPresent(this::reject);
        }
        return new ValidatedProgression(progression, warnings);
    }

    private void reject(Diagnostic diagnostic) {
        throw new InvalidChordException(V1DiagnosticMapper.toChord(diagnostic));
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
