package com.aimusic.backend.dto;

import com.aimusic.backend.music.MusicalKey;
import com.aimusic.backend.music.TimeSignature;
import java.util.Objects;

public record ChordRequest(MusicalKey key, TimeSignature meter, int measureCount) {
    public ChordRequest {
        Objects.requireNonNull(key);
        Objects.requireNonNull(meter);
        if (measureCount < 1 || measureCount > 8) {
            throw new IllegalArgumentException("Expected 1 to 8 measures");
        }
    }
}
