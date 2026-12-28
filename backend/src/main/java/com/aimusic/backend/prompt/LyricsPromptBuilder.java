package com.aimusic.backend.prompt;

import com.aimusic.backend.dto.LyricsRequest;
import org.springframework.stereotype.Component;

@Component
public class LyricsPromptBuilder {

    public String build(LyricsRequest request) {
        return """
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
    }
}
