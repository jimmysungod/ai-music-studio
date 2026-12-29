package com.aimusic.backend.music;

import java.util.Objects;

/** A spelled pitch in the MIDI range, with middle C written as C4. */
public record Pitch(NoteName name, Accidental accidental, int octave) {
    public Pitch {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(accidental, "accidental");
        long number = midiNumber(name, accidental, octave);
        if (number < 0 || number > 127) {
            throw new IllegalArgumentException("Pitch outside MIDI range 0..127");
        }
    }

    private static long midiNumber(NoteName name, Accidental accidental, int octave) {
        return 12L * (octave + 1L) + name.semitones() + accidental.semitones();
    }

    public int toMidiNumber() {
        return (int) midiNumber(name, accidental, octave);
    }

    public PitchClass toPitchClass() {
        return new PitchClass(name, accidental);
    }

    /** Same sounding pitch with a different spelling. */
    public boolean isEnharmonicWith(Pitch other) {
        Objects.requireNonNull(other, "other");
        return !equals(other) && toMidiNumber() == other.toMidiNumber();
    }
}
