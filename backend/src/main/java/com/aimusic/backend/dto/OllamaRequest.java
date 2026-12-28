package com.aimusic.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.databind.JsonNode;

public record OllamaRequest(
        String model,
        String system,
        String prompt,
        boolean stream,
        @JsonInclude(JsonInclude.Include.NON_NULL) OllamaOptions options,
        @JsonInclude(JsonInclude.Include.NON_NULL) JsonNode format) {

    private static final OllamaOptions EMPTY_OPTIONS =
            new OllamaOptions(null, null, null, null, null, null);

    public OllamaRequest {
        if (EMPTY_OPTIONS.equals(options)) {
            options = null;
        }
    }

    public OllamaRequest(String model, String system, String prompt, boolean stream, OllamaOptions options) {
        this(model, system, prompt, stream, options, null);
    }

    public OllamaRequest(String model, String system, String prompt, boolean stream) {
        this(model, system, prompt, stream, null);
    }
}
