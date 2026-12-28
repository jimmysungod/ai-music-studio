package com.aimusic.backend.dto;

public record GenerationPrompt(String system, String user, TemplateRef template) {
    public GenerationPrompt(String system, String user) {
        this(system, user, null);
    }
}
