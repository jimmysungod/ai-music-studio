package com.aimusic.backend.abc;

import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.music.PitchClass;

import java.util.StringJoiner;

/** Writes the measure contents. The score converter chooses the closing barline. */
final class AbcMeasureWriter {
    String write(AbcScoreInput input, int index) {
        var request = input.request();
        var fragments = AbcTimeline.split(index, request.context().meter(),
                request.progression().measures().get(index), input.melody().melody().measures().get(index));
        var pitches = new AbcPitchWriter(AbcKeySignature.from(request.context().key()));
        var tokens = new StringJoiner(" ");
        for (var fragment : fragments) {
            String label = fragment.chord().map(AbcChordWriter::write).orElse("");
            String symbol = switch (fragment.event()) {
                case Melody.RestEvent rest -> "z";
                case Melody.NoteEvent note ->
                        pitches.write(PitchClass.fromSpelling(note.pitchClass()).atOctave(note.octave()));
            };
            String length = fragment.steps() == 1 ? "" : Integer.toString(fragment.steps());
            tokens.add(label + symbol + length + (fragment.tieToNext() ? "-" : ""));
        }
        return tokens.toString();
    }
}
