package com.aimusic.backend.abc;

import com.aimusic.backend.dto.ChordProgression;
import com.aimusic.backend.music.Chord;
import com.aimusic.backend.validation.MelodyHarmony;

final class AbcChordWriter {
    private AbcChordWriter() {}

    static String write(ChordProgression.Entry entry) {
        var chord = MelodyHarmony.chord(entry);
        String suffix = switch (entry.quality()) {
            case MAJOR -> "";
            case MINOR -> "m";
        };
        String bass = chord.inversion() == Chord.Inversion.ROOT_POSITION ? "" : "/" + entry.bass();
        return "\"" + entry.root() + suffix + bass + "\"";
    }
}
