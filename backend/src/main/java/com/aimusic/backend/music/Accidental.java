package com.aimusic.backend.music;

public enum Accidental {
    FLAT(-1), NATURAL(0), SHARP(1);

    private final int semitones;

    Accidental(int semitones) {
        this.semitones = semitones;
    }

    public int semitones() {
        return semitones;
    }
}
