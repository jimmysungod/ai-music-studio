package com.aimusic.backend.dto;

public record LyricsRequest(
        String theme,
        String genre,
        String mood,
        String language) {
}
