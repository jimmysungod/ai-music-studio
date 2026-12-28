package com.aimusic.backend.service;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.LyricsResponse;
import com.aimusic.backend.dto.OllamaOptions;
import com.aimusic.backend.dto.OllamaResponse;
import com.aimusic.backend.prompt.LyricsPromptBuilder;

import org.springframework.stereotype.Service;

@Service
public class LyricsService {

    private final OllamaClient ollamaClient;
    private final LyricsPromptBuilder promptBuilder;

    public LyricsService(OllamaClient ollamaClient, LyricsPromptBuilder promptBuilder) {
        this.ollamaClient = ollamaClient;
        this.promptBuilder = promptBuilder;
    }

    public LyricsResponse generate(LyricsRequest request) {

        var prompt = promptBuilder.build(request);
        OllamaResponse response = request.temperature() == null && request.topK() == null
                ? ollamaClient.generate(prompt)
                : ollamaClient.generate(prompt, new OllamaOptions(
                        request.temperature(), request.topK(), null, null, null, null));

        return new LyricsResponse(
                response.model(),
                response.response()
        );
    }
}

