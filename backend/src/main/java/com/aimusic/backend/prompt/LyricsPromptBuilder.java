package com.aimusic.backend.prompt;

import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.dto.SongLanguage;
import org.springframework.stereotype.Component;

@Component
public class LyricsPromptBuilder {

    public GenerationPrompt build(LyricsRequest request) {
        var template = LyricsPromptTemplate.forLanguage(SongLanguage.fromLabel(request.language()));
        return new GenerationPrompt(template.system(), userPrompt(request), template.reference());
    }

    static String userPrompt(LyricsRequest request) {
        return """
                主題：%s
                曲風：%s
                情緒：%s
                歌曲語言：%s
                """.formatted(request.theme(), request.genre(), request.mood(), request.language());
    }
}
