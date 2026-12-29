package com.aimusic.backend.music;

import java.util.List;

public enum ChordQuality {
    MAJOR(4),
    MINOR(3);

    private final List<Integer> semitoneOffsets;

    ChordQuality(int third) {
        this.semitoneOffsets = List.of(0, third, 7);
    }

    /** Root, third and perfect fifth, measured in semitones from the root. */
    public List<Integer> semitoneOffsets() {
        return semitoneOffsets;
    }
}
