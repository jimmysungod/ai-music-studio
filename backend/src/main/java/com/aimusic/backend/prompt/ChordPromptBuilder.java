package com.aimusic.backend.prompt;

import com.aimusic.backend.dto.ChordRequest;
import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.music.PitchClass;
import com.aimusic.backend.validation.ChordSchema;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Objects;

@Component
public final class ChordPromptBuilder {
    private static final TemplateRef TEMPLATE = new TemplateRef("chords-structured", "1.0.0");
    private static final String SYSTEM = """
            依 key 的主音 tonic、調式 mode 和拍號 meter 創作原創和弦進行，優先使用調內音。
            只輸出符合 Schema 的 JSON 物件，不加 Markdown、說明或額外欄位。
            measures 必須恰有 measureCount 個小節，每小節 chords 依序包含 1 至 2 個和弦。
            每個和弦的 units 為正整數，單位是全音符的 1/denominator，每小節 units 總和必須等於 numerator。
            root 和 bass 使用 A 至 G，可接單一 # 或 b，不含八度。quality 只用 MAJOR 或 MINOR。
            bass 必須是和弦成員，原位填 root，轉位填三音或五音。
            """;

    public GenerationPrompt build(ChordRequest request) {
        Objects.requireNonNull(request, "request");
        var key = request.key();
        var user = JsonMapper.shared().createObjectNode();
        user.putObject("key").put("tonic", spelling(key.tonic())).put("mode", key.mode().name());
        user.putObject("meter").put("numerator", request.meter().numerator())
                .put("denominator", request.meter().denominator());
        user.put("measureCount", request.measureCount());
        return new GenerationPrompt(SYSTEM, user.toString(), TEMPLATE);
    }

    public Prepared prepare(ChordRequest request) {
        return new Prepared(build(request), ChordSchema.progression());
    }

    public record Prepared(GenerationPrompt prompt, JsonNode format) {}

    private String spelling(PitchClass tonic) {
        return tonic.name().name() + switch (tonic.accidental()) {
            case NATURAL -> "";
            case FLAT -> "b";
            case SHARP -> "#";
        };
    }
}
