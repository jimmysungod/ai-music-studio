package com.aimusic.backend.music;

public enum NoteName {
    C(0), D(2), E(4), F(5), G(7), A(9), B(11);

    private final int semitones;

    NoteName(int semitones) {
        this.semitones = semitones;
    }

    public int semitones() {
        return semitones;
    }
}
