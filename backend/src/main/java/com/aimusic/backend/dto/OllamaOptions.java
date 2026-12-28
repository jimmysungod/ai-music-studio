package com.aimusic.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OllamaOptions(
        Double temperature,
        @JsonProperty("top_k") Integer topK,
        @JsonProperty("top_p") Double topP,
        Integer seed,
        @JsonProperty("num_predict") Integer numPredict,
        @JsonProperty("num_ctx") Integer numCtx) {
}
