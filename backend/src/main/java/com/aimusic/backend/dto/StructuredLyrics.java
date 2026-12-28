package com.aimusic.backend.dto;

import java.util.List;

public record StructuredLyrics(String title, List<LyricSection> sections) {
    public StructuredLyrics {
        sections = List.copyOf(sections);
    }
}
