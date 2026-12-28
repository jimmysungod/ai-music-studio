package com.aimusic.backend.dto;

public record OllamaRequest(
        String model,
        String system,
        String prompt,
        boolean stream) {
}
