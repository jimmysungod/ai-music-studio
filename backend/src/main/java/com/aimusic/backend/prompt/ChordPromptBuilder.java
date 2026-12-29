package com.aimusic.backend.prompt;

import com.aimusic.backend.dto.ChordRequest;
import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.music.DiatonicTriads;
import com.aimusic.backend.music.PitchClass;
import com.aimusic.backend.validation.ChordSchema;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Objects;

@Component
public final class ChordPromptBuilder {
    private static final TemplateRef TEMPLATE = new TemplateRef("chords-structured", "1.2.0");
    private static final String SYSTEM = """
            依 key 的主音 tonic、調式 mode 和拍號 meter 創作原創和弦進行，優先使用調內音。
            只輸出符合 Schema 的 JSON 物件，不加 Markdown、說明或額外欄位。
            measures 必須恰有 measureCount 個小節，每小節 chords 依序包含 1 至 2 個和弦。
            每小節獨立選取一組 allowedUnits，依序把組內每個整數填入一個和弦的 units。
            一個數字對應一個和弦，兩個數字對應兩個和弦。不得混用不同組合。每小節總和必須等於 numerator。
            root 和 bass 使用 A 至 G，可接單一 # 或 b，不含八度。quality 只用 MAJOR 或 MINOR。
            優先從下方調內三和弦逐列選用。沿用同一列的 root、quality，從該列選一個 bass。
            bass 三個選項依序是原位、第一轉位、第二轉位。開頭試用第二個選項（三音），中段試用第三個選項（五音），結尾回到原位。
            有意識地製造色彩變化時才選調外和弦，低音仍須為該和弦成員。
            """;

    public GenerationPrompt build(ChordRequest request) {
        Objects.requireNonNull(request, "request");
        return build(request, ChordUnitPatterns.examples(request.meter()));
    }

    private GenerationPrompt build(ChordRequest request, List<List<Integer>> patterns) {
        var key = request.key();
        var user = contextJson(request);
        var system = new StringBuilder(SYSTEM).append("root quality bass\n");
        for (var triad : DiatonicTriads.forKey(key)) {
            system.append(spelling(triad.root())).append(' ').append(triad.quality()).append(' ')
                    .append(List.of(spelling(triad.root()), spelling(triad.third()), spelling(triad.fifth())))
                    .append('\n');
        }
        system.append("allowedUnits = ").append(patterns);
        return new GenerationPrompt(system.toString(), user.toString(), TEMPLATE);
    }

    public Prepared prepare(ChordRequest request) {
        Objects.requireNonNull(request, "request");
        var patterns = ChordUnitPatterns.examples(request.meter());
        return new Prepared(build(request, patterns), ChordSchema.forGeneration(request.measureCount(), patterns));
    }

    public record Prepared(GenerationPrompt prompt, JsonNode format) {}

    static tools.jackson.databind.node.ObjectNode contextJson(ChordRequest request) {
        var key = request.key();
        var user = JsonMapper.shared().createObjectNode();
        user.putObject("key").put("tonic", spelling(key.tonic())).put("mode", key.mode().name());
        user.putObject("meter").put("numerator", request.meter().numerator())
                .put("denominator", request.meter().denominator());
        user.put("measureCount", request.measureCount());
        return user;
    }

    private static String spelling(PitchClass tonic) {
        return tonic.name().name() + switch (tonic.accidental()) {
            case NATURAL -> "";
            case FLAT -> "b";
            case SHARP -> "#";
        };
    }
}
