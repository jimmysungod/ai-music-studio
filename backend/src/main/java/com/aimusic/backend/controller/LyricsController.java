package com.aimusic.backend.controller;

import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.LyricsResponse;
import com.aimusic.backend.service.LyricsService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/lyrics")
public class LyricsController {

    private final LyricsService lyricsService;

    public LyricsController(LyricsService lyricsService) {
        this.lyricsService = lyricsService;
    }

    @PostMapping("/generate")
    public ResponseEntity<LyricsResponse> generate(
            @RequestBody LyricsRequest request) {

        try {
            var generated = lyricsService.generateWithTemplate(request);
            return ResponseEntity.ok()
                    .header("X-Lyrics-Template-Id", generated.template().id())
                    .header("X-Lyrics-Template-Version", generated.template().version())
                    .body(generated.result());

        } catch (RestClientException | IllegalStateException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "AI 歌詞生成失敗",
                    ex
            );
        }
    }

}

