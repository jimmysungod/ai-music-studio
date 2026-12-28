package com.aimusic.backend.service;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.GenerationStats;
import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.StructuredLyricsResponse;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.prompt.StructuredLyricsPromptBuilder;
import com.aimusic.backend.validation.LyricsSchema;
import com.aimusic.backend.validation.StructuredLyricsParser;
import org.springframework.stereotype.Service;

@Service
public final class StructuredLyricsService {
    private final OllamaClient client;
    private final StructuredLyricsPromptBuilder builder;
    private final StructuredLyricsParser parser;

    public StructuredLyricsService(OllamaClient client, StructuredLyricsPromptBuilder builder,
                                   StructuredLyricsParser parser) {
        this.client = client;
        this.builder = builder;
        this.parser = parser;
    }

    public record GeneratedLyrics(StructuredLyricsResponse result, TemplateRef template) {}

    public GeneratedLyrics generateWithTemplate(LyricsRequest request) {
        var prompt = builder.build(request);
        var response = client.generate(prompt, LyricsOptionsMapper.from(request), LyricsSchema.definition());
        if ("length".equals(response.doneReason())) {
            throw new IllegalStateException("Ollama 結構化歌詞遭截斷");
        }
        var lyrics = parser.parse(response.response());
        var stats = request.numPredict() != null || request.numCtx() != null
                ? GenerationStats.from(response) : null;
        return new GeneratedLyrics(new StructuredLyricsResponse(
                response.model(), LyricsSchema.VERSION, lyrics, stats), prompt.template());
    }
}
