package com.aimusic.backend.dto;

public record GenerationStats(String doneReason, Boolean truncated, Integer evalCount,
                              Long evalDurationNs, Double tokensPerSecond, Integer promptEvalCount,
                              Long promptEvalDurationNs, Long loadDurationNs) {

    public static GenerationStats from(OllamaResponse response) {
        String reason = response.doneReason();
        Boolean truncated = switch (reason) {
            case "length" -> true;
            case "stop" -> false;
            case null, default -> null;
        };
        Integer count = response.evalCount();
        Long duration = validDuration(response.evalDurationNs());
        if (count != null && count < 0) count = null;
        Double speed = count != null && duration != null && duration > 0
                ? count * 1_000_000_000.0 / duration : null;
        Integer promptCount = response.promptEvalCount();
        return new GenerationStats(reason, truncated, count, duration, speed,
                promptCount != null && promptCount < 0 ? null : promptCount,
                validDuration(response.promptEvalDurationNs()), validDuration(response.loadDurationNs()));
    }

    private static Long validDuration(Long duration) {
        return duration != null && duration < 0 ? null : duration;
    }
}
