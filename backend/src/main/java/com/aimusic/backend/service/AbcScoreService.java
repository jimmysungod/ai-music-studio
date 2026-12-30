package com.aimusic.backend.service;

import com.aimusic.backend.abc.AbcConverter;
import com.aimusic.backend.abc.AbcScoreInput;
import com.aimusic.backend.dto.AbcScoreRequest;
import com.aimusic.backend.dto.AbcScoreResponse;
import com.aimusic.backend.validation.InvalidAbcScoreException;
import com.aimusic.backend.validation.MelodyParser;
import org.springframework.stereotype.Service;

@Service
public class AbcScoreService {
    private final MelodyParser parser;
    private final AbcConverter converter = new AbcConverter();

    public AbcScoreService(MelodyParser parser) {
        this.parser = parser;
    }

    public AbcScoreResponse convert(AbcScoreRequest request) {
        var input = AbcScoreInput.parse(parser, request.requestJson(), request.melodyJson(),
                request.tempo(), InvalidAbcScoreException::from);
        return new AbcScoreResponse("1.0.0", converter.convert(input));
    }
}
