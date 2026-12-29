package com.aimusic.backend.music;

import java.util.Objects;

/** A pitch spelling independent of octave. */
public record PitchClass(NoteName name, Accidental accidental) {
    public PitchClass {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(accidental, "accidental");
    }

    /** Chromatic position from C (0) through B (11). */
    public int semitone() {
        return Math.floorMod(name.semitones() + accidental.semitones(), 12);
    }

    public boolean isEnharmonicWith(PitchClass other) {
        Objects.requireNonNull(other, "other");
        return !equals(other) && semitone() == other.semitone();
    }

    /** Uses the written octave, preserving the spelling even across an octave boundary. */
    public Pitch atOctave(int octave) {
        return new Pitch(name, accidental, octave);
    }
}
