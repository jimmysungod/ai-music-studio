package com.aimusic.backend.service;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.GenerationStats;
import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.LyricsResponse;
import com.aimusic.backend.dto.OllamaResponse;
import com.aimusic.backend.dto.TemplateRef;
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

    public record GeneratedLyrics(LyricsResponse result, TemplateRef template) {}

    public LyricsResponse generate(LyricsRequest request) {
        return generateWithTemplate(request).result();
    }

    public GeneratedLyrics generateWithTemplate(LyricsRequest request) {

        var prompt = promptBuilder.build(request);
        var options = LyricsOptionsMapper.from(request);
        OllamaResponse response = options == null
                ? ollamaClient.generate(prompt)
                : ollamaClient.generate(prompt, options);

        var result = new LyricsResponse(
                response.model(),
                response.response(),
                request.numPredict() != null || request.numCtx() != null || "length".equals(response.doneReason())
                        ? GenerationStats.from(response) : null
        );
        return new GeneratedLyrics(result, prompt.template());
    }
}

