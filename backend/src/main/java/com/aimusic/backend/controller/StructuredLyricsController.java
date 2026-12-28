package com.aimusic.backend.controller;

import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.StructuredLyricsResponse;
import com.aimusic.backend.service.StructuredLyricsService;
import com.aimusic.backend.validation.InvalidLyricsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class StructuredLyricsController {
    private final StructuredLyricsService service;

    public StructuredLyricsController(StructuredLyricsService service) {
        this.service = service;
    }

    @PostMapping("/api/lyrics/generate/structured")
    public ResponseEntity<StructuredLyricsResponse> generate(@RequestBody LyricsRequest request) {
        try {
            var generated = service.generateWithTemplate(request);
            return ResponseEntity.ok()
                    .header("X-Lyrics-Template-Id", generated.template().id())
                    .header("X-Lyrics-Template-Version", generated.template().version())
                    .body(generated.result());
        } catch (RestClientException | IllegalStateException | InvalidLyricsException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI 歌詞生成失敗");
        }
    }
}
