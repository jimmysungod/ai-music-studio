package com.aimusic.backend.prompt;

import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.validation.MelodySchema;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Objects;

@Component
public final class MelodyPromptBuilder {
    private static final TemplateRef TEMPLATE = new TemplateRef("melody-structured", "1.1.0");
    private static final String SYSTEM = """
            依 key、meter 和各小節 chords 創作原創單聲部旋律。只輸出符合 Schema 的 JSON 物件。
            measures 恰有 measureCount 小節。每小節 events 從第 0 格連續排列，不跨小節。
            每格是十六分音符。每個 steps 是正整數，每小節 steps 總和恰為 stepsPerMeasure。
            NOTE 使用 pitchClass、octave、steps。所有音高都須在 lowMidi 至 highMidi 之間，含兩端，C4 為 60。
            REST 只有 type 和 steps。整段至少一個 NOTE。
            每小節從 allowedSteps 選一組節奏，依序為每個數字創作一個事件。適度變換節奏並保留樂句呼吸。
            每個和弦從 startStep 生效，到 endStep 前結束。優先使用調內音，強拍優先使用當時的和弦音。
            注意跨和弦延音與新和弦的關係。不要輸出和弦、時間位置、說明或 Markdown。
            """;

    /** Accept the validated snapshot from MelodyParser.parseRequest. */
    public Prepared prepare(MelodyRequest request) {
        Objects.requireNonNull(request, "request");
        var context = request.context();
        int unit = 16 / context.meter().denominator();
        int capacity = context.meter().numerator() * unit;
        var user = ChordPromptBuilder.contextJson(context);
        user.put("stepsPerMeasure", capacity);
        user.set("range", JsonMapper.shared().valueToTree(request.range()));
        var measures = user.putArray("measures");
        for (var bar : request.progression().measures()) {
            var chords = measures.addObject().putArray("chords");
            int start = 0;
            for (var chord : bar.chords()) {
                int end = start + chord.units() * unit;
                chords.addObject().put("root", chord.root()).put("quality", chord.quality().name())
                        .put("bass", chord.bass()).put("startStep", start).put("endStep", end);
                start = end;
            }
        }
        var patterns = rhythms(capacity);
        var system = SYSTEM + "allowedSteps = " + patterns;
        return new Prepared(new GenerationPrompt(system, user.toString(), TEMPLATE),
                MelodySchema.forGeneration(request, patterns));
    }

    private static List<List<Integer>> rhythms(int capacity) {
        // Split the two halves independently, preserving odd half lengths such as 7/8.
        int half = capacity / 2;
        int shortPart = half / 2;
        int longPart = half - shortPart;
        return List.of(List.of(half, half), List.of(shortPart, longPart, half),
                List.of(half, longPart, shortPart), List.of(shortPart, longPart, shortPart, longPart));
    }

    public record Prepared(GenerationPrompt prompt, JsonNode format) {}
}
