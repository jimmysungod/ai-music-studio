package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.LyricsResponse;
import com.aimusic.backend.dto.OllamaResponse;
import com.aimusic.backend.prompt.LyricsPromptBuilder;
import com.aimusic.backend.service.LyricsService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class LyricsServiceTest {

    @Test
    void sendsSeparatePromptsToOllama() {
        var client = mock(OllamaClient.class);
        when(client.generate(any(GenerationPrompt.class))).thenReturn(new OllamaResponse("test", "歌詞", true));
        var service = new LyricsService(client, new LyricsPromptBuilder());
        var request = new LyricsRequest("雨後的希望", "流行音樂", "溫暖", "English");

        assertEquals(new LyricsResponse("test", "歌詞"), service.generate(request));
        var prompt = ArgumentCaptor.forClass(GenerationPrompt.class);
        verify(client).generate(prompt.capture());
        assertTrue(prompt.getValue().system().contains("Verse 1, Chorus, Verse 2, Chorus, Bridge"));
        assertEquals("""
                主題：雨後的希望
                曲風：流行音樂
                情緒：溫暖
                歌曲語言：English
                """, prompt.getValue().user());
    }
}
