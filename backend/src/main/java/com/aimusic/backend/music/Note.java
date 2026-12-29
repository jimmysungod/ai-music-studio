package com.aimusic.backend.music;

import java.util.Objects;

public record Note(Pitch pitch, NoteDuration duration) implements MusicalEvent {
    public Note {
        Objects.requireNonNull(pitch, "pitch");
        Objects.requireNonNull(duration, "duration");
    }
}
