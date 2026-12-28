package com.aimusic.backend;

import com.aimusic.backend.dto.GenerationStats;
import com.aimusic.backend.dto.OllamaResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GenerationStatsTest {
    @Test
    void missingOrInvalidCountersRemainUnknown() {
        for (var response : new OllamaResponse[]{
                new OllamaResponse("test", "sample", true),
                new OllamaResponse("test", "sample", true, "unknown", -1, -1L, -1, -1L, -1L)}) {
            var stats = GenerationStats.from(response);
            assertNull(stats.truncated());
            assertNull(stats.evalCount());
            assertNull(stats.evalDurationNs());
            assertNull(stats.tokensPerSecond());
            assertNull(stats.promptEvalCount());
            assertNull(stats.promptEvalDurationNs());
            assertNull(stats.loadDurationNs());
        }
    }

    @Test
    void distinguishesZeroFromMissingAndGuardsDivisionByZero() {
        var stats = GenerationStats.from(new OllamaResponse("test", "sample", true,
                "stop", 0, 0L, 0, 0L, 0L));
        assertEquals(0, stats.evalCount());
        assertEquals(0L, stats.evalDurationNs());
        assertEquals(0L, stats.loadDurationNs());
        assertEquals(0, stats.promptEvalCount());
        assertEquals(0L, stats.promptEvalDurationNs());
        assertNull(stats.tokensPerSecond());
    }

    @Test
    void calculatesSpeedFromGenerationTimeAlone() {
        var stats = GenerationStats.from(new OllamaResponse("test", "sample", true,
                "stop", 25, 500_000_000L, 200, 300_000_000L, 2_000_000_000L));
        assertEquals(50.0, stats.tokensPerSecond());
    }
}
