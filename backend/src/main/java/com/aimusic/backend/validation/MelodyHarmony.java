package com.aimusic.backend.validation;

import com.aimusic.backend.dto.ChordProgression;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.music.Chord;
import com.aimusic.backend.music.Measure;
import com.aimusic.backend.music.Note;
import com.aimusic.backend.music.NoteDuration;
import com.aimusic.backend.validation.core.Diagnostic;
import com.aimusic.backend.validation.core.Document;
import com.aimusic.backend.validation.core.Location;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.aimusic.backend.validation.core.Code.*;

public final class MelodyHarmony {
    private MelodyHarmony() {}

    static List<Diagnostic> warnings(MelodyRequest request, List<Measure> bars) {
        var warnings = new ArrayList<Diagnostic>();
        for (int i = 0; i < bars.size(); i++) {
            var bar = bars.get(i);
            var entries = request.progression().measures().get(i).chords();
            var chords = entries.stream().map(MelodyHarmony::chord).toList();
            int stepsPerUnit = 16 / bar.meter().denominator();
            int start = 0;
            for (int j = 0; j < bar.events().size(); j++) {
                var event = bar.events().get(j);
                int end = start + steps(event.duration());
                if (event instanceof Note note) {
                    var at = new Location(Document.MELODY, "/measures/" + i + "/events/" + j);
                    var pitch = note.pitch().toPitchClass();
                    if (!request.context().key().contains(pitch)) {
                        warnings.add(new Diagnostic(OUT_OF_KEY, at));
                    }
                    int change = 0;
                    for (int k = 0; k < chords.size() && change < end; k++) {
                        int next = change + entries.get(k).units() * stepsPerUnit;
                        // Half-open intervals: equality at the end belongs to the next chord.
                        if (start < next && !chords.get(k).contains(pitch)) {
                            boolean held = start < change;
                            if (held || MelodyMeter.accented(bar.meter(), start)) {
                                var chord = new Location(Document.REQUEST, "/progression/measures/" + i + "/chords/" + k);
                                warnings.add(new Diagnostic(held ? HELD_NON_CHORD : ACCENT_NON_CHORD, at,
                                        Optional.of(chord), Optional.empty(), Optional.empty()));
                            }
                        }
                        change = next;
                    }
                }
                start = end;
            }
        }
        return warnings;
    }

    private static int steps(NoteDuration duration) {
        return duration.numerator().multiply(BigInteger.valueOf(16)).divide(duration.denominator()).intValueExact();
    }

    public static Chord chord(ChordProgression.Entry entry) {
        return new Chord(ChordProgressionValidator.pitch(entry.root()), entry.quality(),
                ChordProgressionValidator.pitch(entry.bass()));
    }
}
