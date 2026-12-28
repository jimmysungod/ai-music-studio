package com.aimusic.backend.dto;

import java.util.List;

public record LyricSection(String type, List<String> lines) {
    public LyricSection {
        lines = List.copyOf(lines);
    }
}
