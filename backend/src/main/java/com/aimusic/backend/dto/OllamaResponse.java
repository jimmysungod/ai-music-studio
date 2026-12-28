package com.aimusic.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OllamaResponse(
        String model,
        String response,
        boolean done,
        @JsonProperty("done_reason") String doneReason,
        @JsonProperty("eval_count") Integer evalCount,
        @JsonProperty("eval_duration") Long evalDurationNs,
        @JsonProperty("prompt_eval_count") Integer promptEvalCount,
        @JsonProperty("prompt_eval_duration") Long promptEvalDurationNs,
        @JsonProperty("load_duration") Long loadDurationNs) {

    public OllamaResponse(String model, String response, boolean done) {
        this(model, response, done, null, null, null, null, null, null);
    }
}
