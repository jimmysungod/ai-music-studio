package com.aimusic.backend.dto;

public record LyricsRequest(
        String theme,
        String genre,
        String mood,
        String language) {

    public LyricsRequest {
        theme = requiredText(theme, 200);
        genre = requiredText(genre, 50);
        mood = requiredText(mood, 100);
        language = normalize(language);
        SongLanguage.fromLabel(language);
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
