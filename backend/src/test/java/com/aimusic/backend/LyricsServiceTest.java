package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.LyricsResponse;
import com.aimusic.backend.dto.OllamaResponse;
import com.aimusic.backend.prompt.LyricsPromptBuilder;
import com.aimusic.backend.service.LyricsService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class LyricsServiceTest {

    @Test
    void sendsOriginalPromptToOllama() {
        var client = mock(OllamaClient.class);
        when(client.generate(anyString())).thenReturn(new OllamaResponse("test", "歌詞", true));
        var service = new LyricsService(client, new LyricsPromptBuilder());
        var request = new LyricsRequest("雨後的希望", "流行音樂", "溫暖", "English");

        assertEquals(new LyricsResponse("test", "歌詞"), service.generate(request));
        verify(client).generate("""
                你是一位專業的華語歌曲創作者。

                請根據以下條件創作歌曲：

                主題：雨後的希望
                曲風：流行音樂
                情緒：溫暖

                創作要求：
                1. 使用English。
                2. 包含歌名。
                3. 包含主歌一、副歌、主歌二、副歌、橋段。
                4. 每個段落四句。
                5. 每句約八至十二個字。
                6. 副歌容易記憶及演唱。
                7. 只輸出歌名及歌詞。
                """);
    }
}
