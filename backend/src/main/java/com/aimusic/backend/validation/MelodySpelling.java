package com.aimusic.backend.validation;

import com.aimusic.backend.music.*;
import com.aimusic.backend.validation.core.Code;
import com.aimusic.backend.validation.core.Diagnostic;
import com.aimusic.backend.validation.core.Document;
import com.aimusic.backend.validation.core.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class MelodySpelling {
    private static final List<NoteName> LETTERS = List.of(
            NoteName.C, NoteName.D, NoteName.E, NoteName.F, NoteName.G, NoteName.A, NoteName.B);

    private final List<Integer> scale;
    private final int tonicIndex;

    MelodySpelling(MusicalKey key) {
        scale = key.scaleSemitones();
        tonicIndex = LETTERS.indexOf(key.tonic().name());
    }

    List<Diagnostic> suggestions(List<Measure> bars) {
        var notices = new ArrayList<Diagnostic>();
        for (int i = 0; i < bars.size(); i++) {
            var events = bars.get(i).events();
            for (int j = 0; j < events.size(); j++) {
                if (!(events.get(j) instanceof Note note)) continue;
                var candidate = suggest(note.pitch());
                if (candidate.isEmpty()) continue;
                var at = new Location(Document.MELODY, "/measures/" + i + "/events/" + j);
                notices.add(new Diagnostic(Code.ENHARMONIC_SPELLING, at,
                        Optional.empty(), Optional.empty(), candidate));
            }
        }
        return notices;
    }

    Optional<Pitch> suggest(Pitch original) {
        int midi = original.toMidiNumber();
        int semitone = midi % 12;
        int degree = scale.indexOf(semitone);
        if (degree < 0 || degree != scale.lastIndexOf(semitone)) return Optional.empty();

        var letter = LETTERS.get((tonicIndex + degree) % LETTERS.size());
        for (var accidental : Accidental.values()) {
            // Keep the signed offset: C-flat and B-sharp cross written octave boundaries.
            int offset = letter.semitones() + accidental.semitones();
            if (Math.floorMod(offset, 12) != semitone) continue;
            int octave = (midi - offset) / 12 - 1;
            var candidate = new Pitch(letter, accidental, octave);
            if (original.isEnharmonicWith(candidate)) return Optional.of(candidate);
        }
        return Optional.empty();
    }
}
