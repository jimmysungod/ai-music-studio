package com.aimusic.backend.dto;

public record AbcScoreError(String code, String path, Long expected, Long actual) {
    public AbcScoreError(String code, String path) {
        this(code, path, null, null);
    }
}
