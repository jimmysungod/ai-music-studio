package com.aimusic.backend.music;

import java.util.List;
import java.util.Objects;

/** A triad with a specified bass, independent of octave and voicing. */
public record Chord(PitchClass root, ChordQuality quality, PitchClass bass) {
    public enum Inversion {
        ROOT_POSITION, FIRST, SECOND
    }

    public Chord(PitchClass root, ChordQuality quality) {
        this(root, quality, root);
    }

    public Chord {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(quality, "quality");
        Objects.requireNonNull(bass, "bass");
        if (!quality.semitoneOffsets().contains(offset(root, bass))) {
            throw new IllegalArgumentException("Bass must be a member of the triad");
        }
    }

    /** Positions relative to C, always in root, third, fifth order. */
    public List<Integer> chordSemitones() {
        int start = root.semitone();
        return quality.semitoneOffsets().stream().map(interval -> (start + interval) % 12).toList();
    }

    public boolean contains(PitchClass candidate) {
        Objects.requireNonNull(candidate, "candidate");
        return quality.semitoneOffsets().contains(offset(root, candidate));
    }

    public Inversion inversion() {
        return switch (quality.semitoneOffsets().indexOf(offset(root, bass))) {
            case 0 -> Inversion.ROOT_POSITION;
            case 1 -> Inversion.FIRST;
            case 2 -> Inversion.SECOND;
            default -> throw new IllegalStateException("Unexpected triad interval");
        };
    }

    private static int offset(PitchClass root, PitchClass tone) {
        return Math.floorMod(tone.semitone() - root.semitone(), 12);
    }
}
