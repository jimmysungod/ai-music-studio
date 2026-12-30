package com.aimusic.backend.abc;

import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.dto.ValidatedMelody;
import com.aimusic.backend.music.Tempo;
import com.aimusic.backend.validation.InvalidMelodyException;
import com.aimusic.backend.validation.MelodyParser;

import java.util.Objects;
import java.util.function.BiFunction;

import static com.aimusic.backend.abc.AbcConversionException.requireInput;

/** Only the validation boundary can bind a melody to its checked context. */
public final class AbcScoreInput {
    private final MelodyRequest request;
    private final ValidatedMelody melody;
    private final Tempo tempo;

    private AbcScoreInput(MelodyRequest request, ValidatedMelody melody, Tempo tempo) {
        this.request = request;
        this.melody = melody;
        this.tempo = tempo;
    }

    public static AbcScoreInput parse(MelodyParser parser, String requestJson, String melodyJson, Tempo tempo) {
        return parse(parser, requestJson, melodyJson, tempo, (source, error) -> error);
    }

    /** Let an enclosing document attach the source before the two error paths converge. */
    public static AbcScoreInput parse(MelodyParser parser, String requestJson, String melodyJson, Tempo tempo,
                                      BiFunction<String, InvalidMelodyException, RuntimeException> mapError) {
        Objects.requireNonNull(parser, "parser");
        Objects.requireNonNull(mapError, "mapError");
        requireInput(requestJson, "/request");
        requireInput(melodyJson, "/melody");
        requireInput(tempo, "/tempo");
        MelodyRequest request;
        try {
            request = parser.parseRequest(requestJson);
        } catch (InvalidMelodyException e) {
            throw mapError.apply("/request", e);
        }
        try {
            return new AbcScoreInput(request, parser.parse(melodyJson, request), tempo);
        } catch (InvalidMelodyException e) {
            throw mapError.apply("/melody", e);
        }
    }

    public MelodyRequest request() {
        return request;
    }

    public ValidatedMelody melody() {
        return melody;
    }

    public Tempo tempo() {
        return tempo;
    }
}
