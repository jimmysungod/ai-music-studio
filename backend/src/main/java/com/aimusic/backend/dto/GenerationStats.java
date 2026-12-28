package com.aimusic.backend.dto;

public record GenerationStats(String doneReason, Boolean truncated, Integer evalCount,
                              Long evalDurationNs, Double tokensPerSecond) {

    public static GenerationStats from(OllamaResponse response) {
        String reason = response.doneReason();
        Boolean truncated = switch (reason) {
            case "length" -> true;
            case "stop" -> false;
            case null, default -> null;
        };
        Integer count = response.evalCount();
        Long duration = response.evalDurationNs();
        if (count != null && count < 0) count = null;
        if (duration != null && duration < 0) duration = null;
        Double speed = count != null && duration != null && duration > 0
                ? count * 1_000_000_000.0 / duration : null;
        return new GenerationStats(reason, truncated, count, duration, speed);
    }
}
