package com.aimusic.backend.dto;

import java.util.List;
import java.util.Objects;

/** Internal snapshot after the M06 context and harmony have been validated. */
public record MelodyRequest(ChordRequest context, ChordProgression progression, Range range,
                            List<ChordDiagnostic> chordWarnings) {
    public MelodyRequest {
        Objects.requireNonNull(context);
        Objects.requireNonNull(progression);
        Objects.requireNonNull(range);
        chordWarnings = List.copyOf(chordWarnings);
    }

    public record Range(int lowMidi, int highMidi) {
        public Range {
            if (lowMidi < 0 || highMidi > 127 || lowMidi > highMidi) {
                throw new IllegalArgumentException("Invalid MIDI range");
            }
        }
    }
}
