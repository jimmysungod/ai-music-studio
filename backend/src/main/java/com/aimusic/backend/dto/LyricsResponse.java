package com.aimusic.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

public record LyricsResponse(
        String model,
        String lyrics,
        @JsonInclude(JsonInclude.Include.NON_NULL) GenerationStats generation) {

    public LyricsResponse(String model, String lyrics) {
        this(model, lyrics, null);
    }
}
