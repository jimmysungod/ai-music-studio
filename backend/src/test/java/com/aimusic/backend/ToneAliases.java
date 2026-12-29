package com.aimusic.backend;

import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.prompt.MelodyPromptBuilder.Prepared;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;

import java.util.Map;

/** Test-only alternate spellings for the five black-key pitch classes. */
final class ToneAliases {
    private static final Map<String, String> PAIRS = Map.of(
            "C#", "Db", "Db", "C#", "D#", "Eb", "Eb", "D#", "F#", "Gb", "Gb", "F#",
            "G#", "Ab", "Ab", "G#", "A#", "Bb", "Bb", "A#");

    private ToneAliases() {}

    static Prepared expand(Prepared original) {
        return transform(original, false);
    }

    static Prepared replaceFlats(Prepared original) {
        return transform(original, true);
    }

    private static Prepared transform(Prepared original, boolean replaceFlats) {
        var prompt = original.prompt();
        var user = JsonMapper.shared().readTree(prompt.user());
        boolean changed = false;
        for (var bar : user.get("measures")) {
            for (var chord : bar.get("chords")) {
                var tones = (ArrayNode) chord.get("tones");
                int size = tones.size();
                for (int i = 0; i < size; i++) {
                    String alias = PAIRS.get(tones.get(i).asString());
                    if (alias == null) continue;
                    if (replaceFlats) {
                        if (!alias.endsWith("#")) continue;
                        tones.set(i, JsonMapper.shared().getNodeFactory().stringNode(alias));
                    } else {
                        tones.add(alias);
                    }
                    changed = true;
                }
            }
        }
        if (!changed) return original;
        return new Prepared(new GenerationPrompt(prompt.system(), user.toString(), prompt.template()), original.format());
    }
}
