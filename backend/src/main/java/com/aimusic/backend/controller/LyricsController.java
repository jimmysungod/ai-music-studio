package com.aimusic.backend.controller;

import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.LyricsResponse;
import com.aimusic.backend.service.LyricsService;

import org.springframework.http.HttpStatus;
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
    public LyricsResponse generate(
            @RequestBody LyricsRequest request) {

        if (isBlank(request.theme())
                || isBlank(request.genre())
                || isBlank(request.mood())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "主題、曲風及情緒不得為空"
            );
        }

        try {
            return lyricsService.generate(request);

        } catch (RestClientException | IllegalStateException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "AI 歌詞生成失敗",
                    ex
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

