package com.aimusic.backend.dto;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

public record LyricsRequest(
        String theme,
        String genre,
        String mood,
        String language,
        @JsonDeserialize(using = JsonNumber.class) Double temperature,
        @JsonDeserialize(using = JsonInteger.class) Integer topK,
        @JsonDeserialize(using = JsonNumber.class) Double topP,
        @JsonDeserialize(using = JsonInteger.class) Integer seed,
        @JsonDeserialize(using = JsonInteger.class) Integer numPredict,
        @JsonDeserialize(using = JsonInteger.class) Integer numCtx) {

    static final class JsonInteger extends ValueDeserializer<Integer> {
        @Override
        public Integer deserialize(JsonParser parser, DeserializationContext context) {
            if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT) {
                return context.reportInputMismatch(Integer.class, "此抽樣參數必須是 JSON 整數");
            }
            return parser.getIntValue();
        }
    }

    static final class JsonNumber extends ValueDeserializer<Double> {
        @Override
        public Double deserialize(JsonParser parser, DeserializationContext context) {
            if (!parser.currentToken().isNumeric()) {
                return context.reportInputMismatch(Double.class, "抽樣參數必須是 JSON 數字");
            }
            return parser.getDoubleValue();
        }
    }

    public LyricsRequest(String theme, String genre, String mood, String language) {
        this(theme, genre, mood, language, null);
    }

    public LyricsRequest(String theme, String genre, String mood, String language, Double temperature) {
        this(theme, genre, mood, language, temperature, null);
    }

    public LyricsRequest(String theme, String genre, String mood, String language, Double temperature, Integer topK) {
        this(theme, genre, mood, language, temperature, topK, null);
    }

    public LyricsRequest(String theme, String genre, String mood, String language,
                         Double temperature, Integer topK, Double topP) {
        this(theme, genre, mood, language, temperature, topK, topP, null);
    }

    public LyricsRequest(String theme, String genre, String mood, String language,
                         Double temperature, Integer topK, Double topP, Integer seed) {
        this(theme, genre, mood, language, temperature, topK, topP, seed, null);
    }

    public LyricsRequest(String theme, String genre, String mood, String language, Double temperature,
                         Integer topK, Double topP, Integer seed, Integer numPredict) {
        this(theme, genre, mood, language, temperature, topK, topP, seed, numPredict, null);
    }

    public LyricsRequest {
        theme = requiredText(theme, 200);
        genre = requiredText(genre, 50);
        mood = requiredText(mood, 100);
        language = normalize(language);
        SongLanguage.fromLabel(language);
        if (numCtx != null && (numCtx < 1024 || numCtx > 16384)) {
            throw new IllegalArgumentException("Context Window 必須介於 1024 與 16384 之間");
        }
        if (numPredict != null && (numPredict < 1 || numPredict > 1024)) {
            throw new IllegalArgumentException("Num Predict 必須介於 1 與 1024 之間");
        }
        if (seed != null && seed < 0) {
            throw new IllegalArgumentException("Seed 必須為非負整數");
        }
        if (temperature != null && (!Double.isFinite(temperature) || temperature < 0 || temperature > 2)) {
            throw new IllegalArgumentException("Temperature 必須介於 0 與 2 之間");
        }
        if (topK != null && (topK < 1 || topK > 100)) {
            throw new IllegalArgumentException("Top-K 必須介於 1 與 100 之間");
        }
        if (topP != null && (!Double.isFinite(topP) || topP <= 0 || topP > 1)) {
            throw new IllegalArgumentException("Top-P 必須大於 0 且不超過 1");
        }
    }

    private static String requiredText(String value, int limit) {
        String text = normalize(value);
        if (text.isEmpty() || text.codePointCount(0, text.length()) > limit) {
            throw new IllegalArgumentException("歌曲欄位不得空白或超過長度上限");
        }
        return text;
    }

    private static String normalize(String value) {
        if (value == null) return "";
        int start = 0;
        int end = value.length();
        while (start < end && isSpace(value.charAt(start))) start++;
        while (end > start && isSpace(value.charAt(end - 1))) end--;
        return value.substring(start, end);
    }

    private static boolean isSpace(char ch) {
        return Character.isWhitespace(ch) || Character.isSpaceChar(ch) || ch == '\uFEFF';
    }
}
