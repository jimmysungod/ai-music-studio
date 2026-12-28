package com.aimusic.backend;

import com.aimusic.backend.dto.LyricsResponse;
import com.sun.management.OperatingSystemMXBean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "RUN_CONTEXT_STUDY", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "ollama.base-url=http://127.0.0.1:11434",
        "ollama.model=qwen3:4b-instruct"
})
class LiveContextTest {
    private static final String MODEL = "qwen3:4b-instruct";

    private JsonNode loadedModel() {
        var status = RestClient.create("http://127.0.0.1:11434").get().uri("/api/ps")
                .retrieve().body(JsonNode.class);
        for (var model : status.get("models")) {
            if (MODEL.equals(model.get("name").asString())) return model;
        }
        throw new IllegalStateException("找不到已載入的測試模型");
    }

    private int gpuUsedMiB() throws IOException, InterruptedException {
        var process = new ProcessBuilder("nvidia-smi", "--id=0", "--query-gpu=memory.used",
                "--format=csv,noheader,nounits").start();
        String value = new String(process.getInputStream().readAllBytes()).trim();
        assertEquals(0, process.waitFor());
        return Integer.parseInt(value);
    }

    @Test
    void measureContext(@Value("${local.server.port}") int port) throws Exception {
        var client = RestClient.create("http://127.0.0.1:" + port);
        var os = ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);
        var output = Files.createDirectories(Path.of("target", "context-study"));
        var mapper = JsonMapper.builder().build();
        for (int context : new int[]{1024, 2048, 4096, 8192, 16384}) {
            var request = Map.of("theme", "雨後的希望", "genre", "流行音樂", "mood", "溫暖、充滿盼望",
                    "language", "繁體中文", "temperature", 1.0, "topK", 20, "topP", 0.5,
                    "seed", 42, "numPredict", 512, "numCtx", context);
            for (int run = 1; run <= 2; run++) {
                var entity = client.post().uri("/api/lyrics/generate").body(request)
                        .retrieve().toEntity(LyricsResponse.class);
                var result = entity.getBody();
                assertNotNull(result);
                assertEquals(MODEL, result.model());
                assertFalse(result.lyrics().isBlank());
                var model = loadedModel();
                var sample = Map.of("requested", context, "run", run, "result", result,
                        "actual", model.get("context_length").asInt(),
                        "modelBytes", model.get("size").asLong(), "vramBytes", model.get("size_vram").asLong(),
                        "ramUsedBytes", os.getTotalMemorySize() - os.getFreeMemorySize(), "gpuUsedMiB", gpuUsedMiB());
                EvaluationSample.write(output.resolve(context + "-" + run + ".json"),
                        mapper.writeValueAsString(sample), EvaluationSample.templateOf(entity));
                assertNotNull(result.generation().promptEvalCount());
                assertNotNull(result.generation().promptEvalDurationNs());
                assertNotNull(result.generation().loadDurationNs());
            }
        }
    }
}
