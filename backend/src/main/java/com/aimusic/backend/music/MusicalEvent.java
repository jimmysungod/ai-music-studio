package com.aimusic.backend.music;

/** A timed event in a single melodic voice. */
public sealed interface MusicalEvent permits Note, Rest {
    NoteDuration duration();
}
