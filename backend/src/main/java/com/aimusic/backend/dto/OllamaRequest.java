package com.aimusic.backend.dto;

public record OllamaRequest(
        String model,
        String prompt,
        boolean stream) {
}
