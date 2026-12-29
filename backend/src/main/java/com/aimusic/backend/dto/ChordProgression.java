package com.aimusic.backend.dto;

import com.aimusic.backend.music.ChordQuality;
import java.util.List;

public record ChordProgression(List<Bar> measures) {
    public ChordProgression {
        measures = List.copyOf(measures);
    }

    public record Bar(List<Entry> chords) {
        public Bar {
            chords = List.copyOf(chords);
        }
    }

    public record Entry(String root, ChordQuality quality, String bass, int units) {}
}
