package com.aimusic.backend.service;

import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.OllamaOptions;

final class LyricsOptionsMapper {
    private LyricsOptionsMapper() {
    }

    static OllamaOptions from(LyricsRequest request) {
        if (request.temperature() == null && request.topK() == null
                && request.topP() == null && request.seed() == null
                && request.numPredict() == null && request.numCtx() == null) {
            return null;
        }
        return new OllamaOptions(request.temperature(), request.topK(), request.topP(),
                request.seed(), request.numPredict(), request.numCtx());
    }
}
