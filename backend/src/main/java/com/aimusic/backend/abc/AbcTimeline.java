package com.aimusic.backend.abc;

import com.aimusic.backend.dto.ChordProgression;
import com.aimusic.backend.dto.Melody;
import com.aimusic.backend.music.TimeSignature;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

import static com.aimusic.backend.abc.AbcConversionException.Code.TIMELINE_MISMATCH;

/** One measure in sixteenth steps. Only chord starts carry labels. */
final class AbcTimeline {
    private static final List<Integer> LENGTHS = List.of(24, 16, 12, 8, 6, 4, 3, 2, 1);

    record Fragment(int eventIndex, int start, int steps, Melody.Event event,
                    Optional<ChordProgression.Entry> chord, boolean tieToNext) {}

    private AbcTimeline() {}

    static List<Fragment> split(int index, TimeSignature meter, ChordProgression.Bar harmony, Melody.Bar melody) {
        int unit = 16 / meter.denominator();
        if (unit == 0 || meter.numerator() > Integer.MAX_VALUE / unit) throw mismatch("progression", index);
        int capacity = meter.numerator() * unit;
        var starts = new TreeMap<Integer, ChordProgression.Entry>();
        int cursor = 0;
        for (var chord : harmony.chords()) {
            if (chord.units() <= 0 || chord.units() > (capacity - cursor) / unit) {
                throw mismatch("progression", index);
            }
            starts.put(cursor, chord);
            cursor += chord.units() * unit;
        }
        if (cursor != capacity) throw mismatch("progression", index);

        var fragments = new ArrayList<Fragment>();
        cursor = 0;
        for (int i = 0; i < melody.events().size(); i++) {
            var event = melody.events().get(i);
            if (event.steps() <= 0 || event.steps() > capacity - cursor) throw mismatch("melody", index);
            int end = cursor + event.steps();
            while (cursor < end) {
                var change = starts.higherKey(cursor);
                int boundary = change == null ? end : Math.min(change, end);
                int length = longestFit(boundary - cursor);
                boolean tie = event instanceof Melody.NoteEvent && cursor + length < end;
                fragments.add(new Fragment(i, cursor, length, event, Optional.ofNullable(starts.get(cursor)), tie));
                cursor += length;
            }
        }
        if (cursor != capacity) throw mismatch("melody", index);
        return List.copyOf(fragments);
    }

    private static int longestFit(int remaining) {
        for (int length : LENGTHS) {
            if (length <= remaining) return length;
        }
        throw new IllegalArgumentException("Expected a positive duration");
    }

    private static AbcConversionException mismatch(String source, int index) {
        return new AbcConversionException(TIMELINE_MISMATCH, "/" + source + "/measures/" + index);
    }
}
