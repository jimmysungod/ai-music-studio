package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.GenerationStats;
import com.aimusic.backend.dto.OllamaOptions;
import com.aimusic.backend.dto.SongLanguage;
import com.aimusic.backend.validation.LyricsStructureValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "RUN_TEMPLATE_COMPARISON", matches = "true")
@SpringBootTest(properties = {"ollama.base-url=http://localhost:11434", "ollama.model=" + LyricsEvaluationCases.MODEL})
class LiveLyricsTemplateComparisonTest {
    @Test
    void compareTemplates(@Autowired OllamaClient client) throws IOException {
        var output = Files.createDirectories(Path.of("target", "template-comparison-study", UUID.randomUUID().toString()));
        var validator = new LyricsStructureValidator();
        var mapper = JsonMapper.builder().build();
        for (var trial : LyricsTemplateComparison.trials()) {
            var request = trial.example().request();
            var options = new OllamaOptions(request.temperature(), request.topK(), request.topP(),
                    request.seed(), request.numPredict(), request.numCtx());
            var result = client.generate(trial.prompt(), options);
            assertEquals(LyricsEvaluationCases.MODEL, result.model());
            assertFalse(result.response().isBlank());
            var report = validator.validate(SongLanguage.fromLabel(request.language()), result.response());
            var sample = Map.of("suite", LyricsEvaluationCases.SUITE, "trial", trial, "model", result.model(),
                    "lyrics", result.response(), "generation", GenerationStats.from(result), "report", report);
            var file = trial.example().id() + "-" + trial.round() + "-" + trial.prompt().template().version() + ".json";
            Files.writeString(output.resolve(file), mapper.writeValueAsString(sample));
            System.out.println("TEMPLATE " + file + " " + report.han());
        }
        System.out.println("REPORT " + output);
    }
}
