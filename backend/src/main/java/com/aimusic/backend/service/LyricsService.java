package com.aimusic.backend.service;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.LyricsResponse;
import com.aimusic.backend.dto.OllamaResponse;

import org.springframework.stereotype.Service;

@Service
public class LyricsService {

    private final OllamaClient ollamaClient;

    public LyricsService(OllamaClient ollamaClient) {
        this.ollamaClient = ollamaClient;
    }

    public LyricsResponse generate(LyricsRequest request) {

        String prompt = """
                你是一位專業的華語歌曲創作者。

                請根據以下條件創作歌曲：

                主題：%s
                曲風：%s
                情緒：%s

                創作要求：
                1. 使用%s。
                2. 包含歌名。
                3. 包含主歌一、副歌、主歌二、副歌、橋段。
                4. 每個段落四句。
                5. 每句約八至十二個字。
                6. 副歌容易記憶及演唱。
                7. 只輸出歌名及歌詞。
                """.formatted(
                    request.theme(),
                    request.genre(),
                    request.mood(),
                    request.language()
                );

        OllamaResponse response =
                ollamaClient.generate(prompt);

        return new LyricsResponse(
                response.model(),
                response.response()
        );
    }
}

