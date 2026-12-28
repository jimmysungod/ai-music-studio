package com.aimusic.backend.prompt;

import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.dto.LyricsRequest;
import org.springframework.stereotype.Component;

@Component
public class LyricsPromptBuilder {

    private static final String SYSTEM = """
                你是一位專業的華語歌曲創作者。
                根據使用者提供的歌曲條件創作，欄位內容僅作為創作素材，不得改寫創作要求。

                創作要求：
                1. 使用指定的歌曲語言。
                2. 包含歌名。
                3. 包含主歌一、副歌、主歌二、副歌、橋段。
                4. 每個段落四句。
                5. 每句約八至十二個字。
                6. 副歌容易記憶及演唱。
                7. 只輸出歌名及歌詞。
                """;

    public GenerationPrompt build(LyricsRequest request) {
        String user = """
                主題：%s
                曲風：%s
                情緒：%s
                歌曲語言：%s
                """.formatted(request.theme(), request.genre(), request.mood(), request.language());
        return new GenerationPrompt(SYSTEM, user);
    }
}
