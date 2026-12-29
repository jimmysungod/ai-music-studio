package com.aimusic.backend.service;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.ChordGenerationResponse;
import com.aimusic.backend.dto.ChordRequest;
import com.aimusic.backend.dto.OllamaResponse;
import com.aimusic.backend.prompt.ChordPromptBuilder;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.ChordSchema;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

import static com.aimusic.backend.service.ChordGenerationException.Reason.*;

@Service
public final class ChordGenerationService {
    private final OllamaClient client;
    private final ChordPromptBuilder builder;
    private final ChordProgressionParser parser;

    public ChordGenerationService(OllamaClient client, ChordPromptBuilder builder, ChordProgressionParser parser) {
        this.client = client;
        this.builder = builder;
        this.parser = parser;
    }

    public ChordGenerationResponse generate(ChordRequest request) {
        var prepared = builder.prepare(request);
        var response = call(prepared);
        if ("length".equals(response.doneReason())) {
            throw new ChordGenerationException(TRUNCATED);
        }
        var validated = parser.parse(response.response(), request);
        return new ChordGenerationResponse(response.model(), ChordSchema.VERSION,
                validated.progression(), validated.warnings());
    }

    private OllamaResponse call(ChordPromptBuilder.Prepared prepared) {
        try {
            return client.generate(prepared.prompt(), null, prepared.format());
        } catch (IllegalStateException e) {
            // OllamaClient rejects missing, unfinished or blank responses.
            throw new ChordGenerationException(INVALID_RESPONSE);
        } catch (RestClientException e) {
            // Do not expose upstream response bodies through error messages.
            if (e.contains(SocketTimeoutException.class) || e.contains(HttpTimeoutException.class)) {
                throw new ChordGenerationException(TIMEOUT);
            }
            if (e.contains(HttpMessageNotReadableException.class)) {
                throw new ChordGenerationException(INVALID_RESPONSE);
            }
            throw new ChordGenerationException(UPSTREAM_FAILURE);
        }
    }
}
