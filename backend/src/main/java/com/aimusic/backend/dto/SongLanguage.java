package com.aimusic.backend.dto;

public enum SongLanguage {
    TRADITIONAL_CHINESE("繁體中文"),
    ENGLISH("English"),
    JAPANESE("日本語");

    private final String label;

    SongLanguage(String label) {
        this.label = label;
    }

    public static SongLanguage fromLabel(String label) {
        for (SongLanguage language : values()) {
            if (language.label.equals(label)) return language;
        }
        throw new IllegalArgumentException("不支援的歌曲語言");
    }
}
