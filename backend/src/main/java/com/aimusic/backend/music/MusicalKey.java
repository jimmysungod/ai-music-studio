package com.aimusic.backend.music;

import java.util.List;
import java.util.Objects;

public record MusicalKey(PitchClass tonic, Mode mode) {
    public MusicalKey {
        Objects.requireNonNull(tonic, "tonic");
        Objects.requireNonNull(mode, "mode");
    }

    /** Positions relative to C, in scale degree order starting at the tonic. */
    public List<Integer> scaleSemitones() {
        int root = tonic.semitone();
        return mode.semitoneOffsets().stream()
                .map(offset -> (root + offset) % 12)
                .toList();
    }

    /** Membership by sound, independent of enharmonic spelling. */
    public boolean contains(PitchClass pitchClass) {
        Objects.requireNonNull(pitchClass, "pitchClass");
        int offset = Math.floorMod(pitchClass.semitone() - tonic.semitone(), 12);
        return mode.semitoneOffsets().contains(offset);
    }
}
