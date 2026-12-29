package com.aimusic.backend.music;

import java.util.Objects;

public record Rest(NoteDuration duration) implements MusicalEvent {
    public Rest {
        Objects.requireNonNull(duration, "duration");
    }
}
