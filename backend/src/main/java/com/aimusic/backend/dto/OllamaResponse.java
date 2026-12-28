package com.aimusic.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OllamaResponse(
        @JsonDeserialize(using = JsonText.class) String model,
        @JsonDeserialize(using = JsonText.class) String response,
        @JsonDeserialize(using = JsonBoolean.class) boolean done,
        @JsonProperty("done_reason") String doneReason,
        @JsonProperty("eval_count") Integer evalCount,
        @JsonProperty("eval_duration") Long evalDurationNs,
        @JsonProperty("prompt_eval_count") Integer promptEvalCount,
        @JsonProperty("prompt_eval_duration") Long promptEvalDurationNs,
        @JsonProperty("load_duration") Long loadDurationNs) {

    static final class JsonText extends ValueDeserializer<String> {
        @Override
        public String deserialize(JsonParser parser, DeserializationContext context) {
            if (parser.currentToken() != JsonToken.VALUE_STRING) {
                return context.reportInputMismatch(String.class, "Ollama model 和 response 必須是 JSON 字串");
            }
            return parser.getString();
        }
    }

    static final class JsonBoolean extends ValueDeserializer<Boolean> {
        @Override
        public Boolean deserialize(JsonParser parser, DeserializationContext context) {
            if (parser.currentToken() != JsonToken.VALUE_TRUE && parser.currentToken() != JsonToken.VALUE_FALSE) {
                return context.reportInputMismatch(Boolean.class, "Ollama done 必須是 JSON 布林值");
            }
            return parser.getBooleanValue();
        }
    }

    public OllamaResponse(String model, String response, boolean done) {
        this(model, response, done, null, null, null, null, null, null);
    }
}
