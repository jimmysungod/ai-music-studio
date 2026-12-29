package com.aimusic.backend.validation;

import com.aimusic.backend.dto.ChordProgression;
import com.aimusic.backend.dto.MelodyDiagnostic;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.music.Chord;
import com.aimusic.backend.music.Measure;
import com.aimusic.backend.music.Note;
import com.aimusic.backend.music.NoteDuration;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import static com.aimusic.backend.dto.MelodyDiagnostic.Code.*;

public final class MelodyHarmony {
    private MelodyHarmony() {}

    static List<MelodyDiagnostic> warnings(MelodyRequest request, List<Measure> bars) {
        var warnings = new ArrayList<MelodyDiagnostic>();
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
                    String path = "/measures/" + i + "/events/" + j;
                    var pitch = note.pitch().toPitchClass();
                    if (!request.context().key().contains(pitch)) {
                        warnings.add(new MelodyDiagnostic(OUT_OF_KEY, path));
                    }
                    int change = 0;
                    for (int k = 0; k < chords.size() && change < end; k++) {
                        int next = change + entries.get(k).units() * stepsPerUnit;
                        // Half-open intervals: equality at the end belongs to the next chord.
                        if (start < next && !chords.get(k).contains(pitch)) {
                            String chordPath = "/progression/measures/" + i + "/chords/" + k;
                            if (start < change) {
                                warnings.add(new MelodyDiagnostic(HELD_NON_CHORD, path, null, null, chordPath));
                            } else if (MelodyMeter.accented(bar.meter(), start)) {
                                warnings.add(new MelodyDiagnostic(ACCENT_NON_CHORD, path, null, null, chordPath));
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
