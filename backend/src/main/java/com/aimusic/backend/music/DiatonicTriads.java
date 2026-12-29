package com.aimusic.backend.music;

import java.util.ArrayList;
import java.util.List;

/** Supported triads in scale-degree order, with bass choices in inversion order. */
public final class DiatonicTriads {
    private DiatonicTriads() {}

    public record Candidate(PitchClass root, ChordQuality quality, PitchClass third, PitchClass fifth) {}

    public static List<Candidate> forKey(MusicalKey key) {
        var scale = key.scaleSemitones();
        var notes = new ArrayList<PitchClass>();
        for (int i = 0; i < scale.size(); i++) {
            notes.add(spell(key.tonic(), i, scale.get(i)));
        }
        var candidates = new ArrayList<Candidate>();
        for (int i = 0; i < notes.size(); i++) {
            var root = notes.get(i);
            var third = notes.get((i + 2) % notes.size());
            var fifth = notes.get((i + 4) % notes.size());
            var tones = List.of(root.semitone(), third.semitone(), fifth.semitone());
            for (var quality : ChordQuality.values()) {
                if (new Chord(root, quality).chordSemitones().equals(tones)) {
                    candidates.add(new Candidate(root, quality, third, fifth));
                }
            }
        }
        return List.copyOf(candidates);
    }

    public static List<PitchClass> spellTones(Chord chord) {
        var tones = chord.chordSemitones();
        return List.of(chord.root(), spell(chord.root(), 2, tones.get(1)), spell(chord.root(), 4, tones.get(2)));
    }

    private static PitchClass spell(PitchClass tonic, int degree, int semitone) {
        var letters = NoteName.values();
        var letter = letters[(tonic.name().ordinal() + degree) % letters.length];
        for (var accidental : Accidental.values()) {
            var pitch = new PitchClass(letter, accidental);
            if (pitch.semitone() == semitone) return pitch;
        }
        // A double sharp/flat cannot be represented by the v1 contract.
        for (var name : letters) {
            var natural = new PitchClass(name, Accidental.NATURAL);
            if (natural.semitone() == semitone) return natural;
            var alternative = new PitchClass(name, tonic.accidental());
            if (alternative.semitone() == semitone) return alternative;
        }
        throw new IllegalStateException("Unrepresentable scale degree");
    }
}
