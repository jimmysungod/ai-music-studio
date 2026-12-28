package com.aimusic.backend;

import com.aimusic.backend.dto.TemplateRef;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class EvaluationSample {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private EvaluationSample() {}

    static TemplateRef templateOf(ResponseEntity<?> response) {
        var headers = response.getHeaders();
        return new TemplateRef(headers.getFirst("X-Lyrics-Template-Id"),
                headers.getFirst("X-Lyrics-Template-Version"));
    }

    static void write(Path file, String content, TemplateRef template) throws IOException {
        if (template == null) throw new IllegalArgumentException("實驗樣本缺少模板版本");
        var metadata = Files.createDirectories(file.getParent().resolve("metadata"));
        Files.writeString(file, content);
        Files.writeString(metadata.resolve(file.getFileName() + ".json"), JSON.writeValueAsString(template));
    }
}
