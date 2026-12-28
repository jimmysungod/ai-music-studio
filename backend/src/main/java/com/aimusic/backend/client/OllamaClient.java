package com.aimusic.backend.client;

import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.dto.OllamaOptions;
import com.aimusic.backend.dto.OllamaRequest;
import com.aimusic.backend.dto.OllamaResponse;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

@Component
public class OllamaClient {

    private final RestClient restClient;
    private final String model;

    public OllamaClient(
            @Qualifier("ollamaRestClient") RestClient restClient,
            @Value("${ollama.model}") String model) {

        this.restClient = restClient;
        this.model = model;
    }

    public OllamaResponse generate(GenerationPrompt prompt) {
        return generate(prompt, null);
    }

    public OllamaResponse generate(GenerationPrompt prompt, OllamaOptions options) {
        return generate(prompt, options, null);
    }

    public OllamaResponse generate(GenerationPrompt prompt, OllamaOptions options, JsonNode format) {
        OllamaRequest request = new OllamaRequest(
                model,
                prompt.system(),
                prompt.user(),
                false,
                options,
                format
        );

        OllamaResponse response = restClient.post()
                .uri("/api/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(OllamaResponse.class);

        if (response == null
                || !response.done()
                || isBlank(response.model())
                || isBlank(response.response())) {

            throw new IllegalStateException(
                    "Ollama 未回傳完整的生成結果"
            );
        }

        return response;
    }

    private static boolean isBlank(String value) {
        return value == null || value.codePoints().allMatch(cp ->
                Character.isWhitespace(cp) || Character.isSpaceChar(cp) || cp == 0xFEFF);
    }
}

