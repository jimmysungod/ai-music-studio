package com.aimusic.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

public record StructuredLyricsResponse(
        String model,
        String schemaVersion,
        StructuredLyrics lyrics,
        @JsonInclude(JsonInclude.Include.NON_NULL) GenerationStats generation) {}
