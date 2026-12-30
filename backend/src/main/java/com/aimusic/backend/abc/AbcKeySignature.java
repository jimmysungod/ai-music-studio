package com.aimusic.backend.abc;

import com.aimusic.backend.music.Accidental;
import com.aimusic.backend.music.MusicalKey;
import com.aimusic.backend.music.NoteName;

import java.util.List;

/** Fifth indices run from seven flats through natural to seven sharps. */
record AbcKeySignature(String symbol, int fifths) {
    private static final List<NoteName> SHARP_ORDER = List.of(
            NoteName.F, NoteName.C, NoteName.G, NoteName.D, NoteName.A, NoteName.E, NoteName.B);

    private static final List<String> MAJOR = List.of(
            "Cb", "Gb", "Db", "Ab", "Eb", "Bb", "F", "C", "G", "D", "A", "E", "B", "F#", "C#");
    private static final List<String> MINOR = List.of(
            "Ab", "Eb", "Bb", "F", "C", "G", "D", "A", "E", "B", "F#", "C#", "G#", "D#", "A#");

    Accidental accidentalFor(NoteName letter) {
        var order = fifths < 0 ? SHARP_ORDER.reversed() : SHARP_ORDER;
        if (order.indexOf(letter) >= Math.abs(fifths)) return Accidental.NATURAL;
        return fifths < 0 ? Accidental.FLAT : Accidental.SHARP;
    }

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
