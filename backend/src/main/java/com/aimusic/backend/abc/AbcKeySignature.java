package com.aimusic.backend.abc;

import com.aimusic.backend.music.MusicalKey;

import java.util.List;

/** Fifth indices run from seven flats through natural to seven sharps. */
record AbcKeySignature(String symbol, int fifths) {
    private static final List<String> MAJOR = List.of(
            "Cb", "Gb", "Db", "Ab", "Eb", "Bb", "F", "C", "G", "D", "A", "E", "B", "F#", "C#");
    private static final List<String> MINOR = List.of(
            "Ab", "Eb", "Bb", "F", "C", "G", "D", "A", "E", "B", "F#", "C#", "G#", "D#", "A#");

    static AbcKeySignature from(MusicalKey key) {
        var tonic = key.tonic();
        String spelling = tonic.name().name() + switch (tonic.accidental()) {
            case FLAT -> "b";
            case NATURAL -> "";
            case SHARP -> "#";
        };
        return switch (key.mode()) {
            case MAJOR -> lookup(MAJOR, spelling, "");
            case NATURAL_MINOR -> lookup(MINOR, spelling, "m");
        };
    }

    private static AbcKeySignature lookup(List<String> circle, String spelling, String suffix) {
        int index = circle.indexOf(spelling);
        if (index < 0) {
            throw new AbcConversionException(AbcConversionException.Code.UNSUPPORTED_KEY_SIGNATURE, "/context/key");
        }
        return new AbcKeySignature(spelling + suffix, index - 7);
    }
}
