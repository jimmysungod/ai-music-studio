package com.aimusic.backend;

import com.aimusic.backend.dto.SongLanguage;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.validation.LyricsStructureValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "LYRICS_EVALUATION_RUN", matches = ".+")
class LyricsStructureReportTest {
    @Test
    void evaluateSavedRun() throws IOException {
        var runId = UUID.fromString(System.getenv("LYRICS_EVALUATION_RUN")).toString();
        var directory = Path.of("target", "lyrics-evaluation-study", runId);
        var mapper = JsonMapper.builder().build();
        var validator = new LyricsStructureValidator();
        var cases = new LinkedHashMap<String, Object>();
        for (var example : LyricsEvaluationCases.examples().toList()) {
            var file = directory.resolve(example.id() + ".json");
            var sample = mapper.readTree(Files.readString(file));
            assertEquals(LyricsEvaluationCases.SUITE, sample.path("suite").asString());
            assertEquals(example.id(), sample.path("caseId").asString());
            assertEquals(mapper.valueToTree(example.request()), sample.get("request"), example.id());
            var result = sample.path("result");
            assertEquals(LyricsEvaluationCases.MODEL, result.path("model").asString());
            var template = mapper.treeToValue(sample.get("template"), TemplateRef.class);
            var language = SongLanguage.fromLabel(example.request().language());
            var lyrics = result.path("lyrics");
            assertTrue(lyrics.isString(), example.id());
            var report = validator.validate(language, lyrics.asString());
            cases.put(example.id(), Map.of("template", template, "report", report,
                    "truncated", result.path("generation").path("truncated")));
        }
        var output = Map.of("runId", runId, "suite", LyricsEvaluationCases.SUITE, "cases", cases);
        var reports = Files.createDirectories(directory.resolve("reports"));
        Files.writeString(reports.resolve("structure.json"), mapper.writerWithDefaultPrettyPrinter()
                .writeValueAsString(output));
    }
}
