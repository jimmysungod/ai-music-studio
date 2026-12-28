package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.OllamaOptions;
import com.aimusic.backend.prompt.LyricsPromptBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

@EnabledIfEnvironmentVariable(named = "RUN_TEMPERATURE_STUDY", matches = "true")
@SpringBootTest(properties = {"ollama.base-url=http://localhost:11434", "ollama.model=qwen3:4b-instruct"})
class LiveTemperatureTest {

    @Test
    void compareTemperatures(@Autowired OllamaClient client, @Autowired LyricsPromptBuilder builder)
            throws IOException {
        var prompt = builder.build(new LyricsRequest("雨後的希望", "流行音樂", "溫暖、充滿盼望", "繁體中文"));
        var output = Files.createDirectories(Path.of("target", "temperature-study"));
        client.generate(prompt, new OllamaOptions(0.7, 20, 0.8, 1, 32, 4096));
        for (int seed : new int[]{42, 123, 2026}) {
            for (double temperature : new double[]{0.0, 0.3, 0.7, 1.0, 1.3}) {
                var options = new OllamaOptions(temperature, 20, 0.8, seed, 512, 4096);
                var response = client.generate(prompt, options);
                assertEquals("qwen3:4b-instruct", response.model());
                EvaluationSample.write(output.resolve(temperature + "-" + seed + ".txt"),
                        response.response(), prompt.template());
            }
        }
    }
}
