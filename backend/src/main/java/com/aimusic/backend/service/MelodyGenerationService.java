package com.aimusic.backend.service;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.MelodyGenerationResponse;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.dto.OllamaResponse;
import com.aimusic.backend.prompt.MelodyPromptBuilder;
import com.aimusic.backend.validation.MelodyParser;
import com.aimusic.backend.validation.MelodySchema;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

import static com.aimusic.backend.service.MelodyGenerationException.Reason.*;

@Service
public final class MelodyGenerationService {
    private final OllamaClient client;
    private final MelodyPromptBuilder builder;
    private final MelodyParser parser;

    public MelodyGenerationService(OllamaClient client, MelodyPromptBuilder builder, MelodyParser parser) {
        this.client = client;
        this.builder = builder;
        this.parser = parser;
    }

    public MelodyGenerationResponse generate(MelodyRequest request) {
        var prepared = builder.prepare(request);
        var response = call(prepared);
        if ("length".equals(response.doneReason())) {
            throw new MelodyGenerationException(TRUNCATED);
        }
        var validated = parser.parse(response.response(), request);
        return new MelodyGenerationResponse(response.model(), MelodySchema.VERSION,
                validated.melody(), validated.warnings());
    }

    private OllamaResponse call(MelodyPromptBuilder.Prepared prepared) {
        try {
            return client.generate(prepared.prompt(), null, prepared.format());
        } catch (IllegalStateException e) {
            // OllamaClient rejects missing, unfinished or blank responses.
            throw new MelodyGenerationException(INVALID_RESPONSE);
        } catch (RestClientException e) {
            // Do not expose upstream response bodies through error messages.
            if (e.contains(SocketTimeoutException.class) || e.contains(HttpTimeoutException.class)) {
                throw new MelodyGenerationException(TIMEOUT);
            }
            if (e.contains(HttpMessageNotReadableException.class)) {
                throw new MelodyGenerationException(INVALID_RESPONSE);
            }
            throw new MelodyGenerationException(UPSTREAM_FAILURE);
        }
    }
}
