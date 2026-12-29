package com.aimusic.backend.music;

import java.util.List;

public enum Mode {
    MAJOR(0, 2, 4, 5, 7, 9, 11),
    NATURAL_MINOR(0, 2, 3, 5, 7, 8, 10);

    private final List<Integer> semitoneOffsets;

    Mode(Integer... semitoneOffsets) {
        this.semitoneOffsets = List.of(semitoneOffsets);
    }

    /** Distances from the tonic, excluding its repetition one octave above. */
    public List<Integer> semitoneOffsets() {
        return semitoneOffsets;
    }
}
