package com.aimusic.backend.music;

import java.util.Objects;

/** A pitch spelling independent of octave. */
public record PitchClass(NoteName name, Accidental accidental) {
    public PitchClass {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(accidental, "accidental");
    }

    /** A written letter with an optional single sharp or flat. */
    public static PitchClass fromSpelling(String name) {
        if (name == null || name.isEmpty()) throw new IllegalArgumentException("Missing pitch spelling");
        var accidental = switch (name.substring(1)) {
            case "" -> Accidental.NATURAL;
            case "#" -> Accidental.SHARP;
            case "b" -> Accidental.FLAT;
            default -> throw new IllegalArgumentException("Invalid accidental");
        };
        return new PitchClass(NoteName.valueOf(name.substring(0, 1)), accidental);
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
