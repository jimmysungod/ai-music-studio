package com.aimusic.backend.prompt;

import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.music.DiatonicTriads;
import com.aimusic.backend.validation.MelodySchema;
import com.aimusic.backend.validation.MelodyHarmony;
import com.aimusic.backend.validation.MelodyMeter;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public final class MelodyPromptBuilder {
    private static final TemplateRef TEMPLATE = new TemplateRef("melody-structured", "1.2.0");
    private static final String SYSTEM = """
            依 key、meter 和各小節 chords 創作原創單聲部旋律。只輸出符合 Schema 的 JSON 物件。
            measures 恰有 measureCount 小節。每小節 events 從第 0 格連續排列，不跨小節。
            每格是十六分音符。每個 steps 是正整數，每小節 steps 總和恰為 stepsPerMeasure。
            NOTE 使用 pitchClass、octave、steps。所有音高都須在 lowMidi 至 highMidi 之間，含兩端，C4 為 60。
            REST 只有 type 和 steps。整段至少一個 NOTE。
            每小節從 allowedSteps 選一組節奏，依序為每個數字創作一個事件。適度變換節奏並保留樂句呼吸。
            每個和弦從 startStep 生效，到 endStep 前結束。換和弦時開始新事件。
            在 accentSteps 起音時優先從當時和弦的 tones 選音。弱拍可用經過音、鄰音，非和弦音宜接回和弦音。
            若 tones 為空，選音域內的調內音或休止。保持旋律流暢，避免機械重複。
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
        var accents = user.putArray("accentSteps");
        for (int step = 0; step < capacity; step++) {
            if (MelodyMeter.accented(context.meter(), step)) accents.add(step);
        }
        user.set("range", JsonMapper.shared().valueToTree(request.range()));
        var measures = user.putArray("measures");
        var patterns = new ArrayList<List<List<Integer>>>();
        for (var bar : request.progression().measures()) {
            int split = bar.chords().size() == 1 ? capacity / 2 : bar.chords().getFirst().units() * unit;
            var options = rhythms(split, capacity - split);
            patterns.add(options);
            var measure = measures.addObject();
            measure.set("allowedSteps", JsonMapper.shared().valueToTree(options));
            var chords = measure.putArray("chords");
            int start = 0;
            for (var chord : bar.chords()) {
                int end = start + chord.units() * unit;
                var range = request.range();
                var tones = DiatonicTriads.spellTones(MelodyHarmony.chord(chord)).stream()
                        .filter(tone -> range.lowMidi() + Math.floorMod(tone.semitone() - range.lowMidi(), 12)
                                <= range.highMidi())
                        .map(ChordPromptBuilder::spelling).toList();
                chords.addObject().put("root", chord.root()).put("quality", chord.quality().name())
                        .put("bass", chord.bass()).put("startStep", start).put("endStep", end)
                        .set("tones", JsonMapper.shared().valueToTree(tones));
                start = end;
            }
        }
        return new Prepared(new GenerationPrompt(SYSTEM, user.toString(), TEMPLATE),
                MelodySchema.forGeneration(request, patterns));
    }

    private static List<List<Integer>> rhythms(int left, int right) {
        int a = left / 2;
        int b = right / 2;
        return List.of(List.of(left, right), List.of(a, left - a, right),
                List.of(left, right - b, b), List.of(a, left - a, b, right - b));
    }

    public record Prepared(GenerationPrompt prompt, JsonNode format) {}
}
