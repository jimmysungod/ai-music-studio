package com.aimusic.backend.abc;

import com.aimusic.backend.music.NoteName;
import com.aimusic.backend.music.Pitch;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;

/** Create one writer per measure and emit pitches in written order. */
final class AbcPitchWriter {
    private final AbcKeySignature signature;
    private final EnumSet<NoteName> explicit = EnumSet.noneOf(NoteName.class);

    AbcPitchWriter(AbcKeySignature signature) {
        this.signature = Objects.requireNonNull(signature);
    }

    String write(Pitch pitch) {
        var letter = pitch.name();
        // After a deviation, mark every occurrence of this letter across all octaves.
        if (pitch.accidental() != signature.accidentalFor(letter)) explicit.add(letter);
        String prefix = explicit.contains(letter) ? switch (pitch.accidental()) {
            case SHARP -> "^";
            case FLAT -> "_";
            case NATURAL -> "=";
        } : "";
        return prefix + writtenPitch(letter, pitch.octave());
    }

    private static String writtenPitch(NoteName letter, int octave) {
        if (octave <= 4) return letter.name() + ",".repeat(4 - octave);
        return letter.name().toLowerCase(Locale.ROOT) + "'".repeat(octave - 5);
    }
}
