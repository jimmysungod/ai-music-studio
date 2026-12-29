package com.aimusic.backend;

import com.aimusic.backend.dto.GenerationPrompt;
import com.aimusic.backend.dto.TemplateRef;
import com.aimusic.backend.prompt.MelodyPromptBuilder.Prepared;
import com.aimusic.backend.validation.MelodySchema;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class ToneAliasesTest {
    @Test
    void replacementPreservesOrderCardinalityAndAllOtherFields() {
        var original = sample("""
                {"key":{"tonic":"Gb"},"measures":[{"chords":[
                  {"root":"Gb","bass":"Bb","tones":["Gb","Bb","Db"]},
                  {"root":"Db","bass":"Db","tones":["Db","F","Ab"]}]},
                  {"chords":[{"tones":["Eb","D#","Cb","G","B#"]},{"tones":[]}]}]}
                """);
        var result = ToneAliases.replaceFlats(original);
        var json = JsonMapper.shared();
        assertEquals(json.readTree("""
                {"key":{"tonic":"Gb"},"measures":[{"chords":[
                  {"root":"Gb","bass":"Bb","tones":["F#","A#","C#"]},
                  {"root":"Db","bass":"Db","tones":["C#","F","G#"]}]},
                  {"chords":[{"tones":["D#","D#","Cb","G","B#"]},{"tones":[]}]}]}
                """), json.readTree(result.prompt().user()));
        assertSame(original.format(), result.format());
        assertEquals(original.prompt().system(), result.prompt().system());
        assertEquals(original.prompt().template(), result.prompt().template());
        assertSame(result, ToneAliases.replaceFlats(result));
    }

    private static Prepared sample(String user) {
        var prompt = new GenerationPrompt("fixed", user, new TemplateRef("melody-structured", "1.2.0"));
        return new Prepared(prompt, MelodySchema.definition());
    }

    @Test
    void preservesControlByteForByte() {
        var control = sample("""
                {"measures":[{"chords":[{"tones":["C","E","G"]},{"tones":[]}]}]}
                """);
        assertSame(control, ToneAliases.expand(control));
    }

    @Test
    void appendsOnlyAlternateSpellingsWithoutChangingSchemaOrOriginal() {
        String user = """
                {"key":{"tonic":"Db"},"measures":[{"chords":[{"root":"Db","bass":"Db","tones":["Db","F","Ab"]}]},
                {"chords":[{"tones":["F#","A#","C#"]},{"tones":["Eb","Gb","Bb"]},{"tones":["E#","Cb","D#","G#"]}]}]}
                """.strip();
        var control = sample(user);
        var variant = ToneAliases.expand(control);
        assertSame(control.format(), variant.format());
        assertEquals(control.prompt().system(), variant.prompt().system());
        assertEquals(control.prompt().template(), variant.prompt().template());
        assertEquals(user, control.prompt().user());
        var json = JsonMapper.shared();
        assertEquals(json.readTree("""
                {"key":{"tonic":"Db"},"measures":[
                  {"chords":[{"root":"Db","bass":"Db","tones":["Db","F","Ab","C#","G#"]}]},
                  {"chords":[{"tones":["F#","A#","C#","Gb","Bb","Db"]},
                             {"tones":["Eb","Gb","Bb","D#","F#","A#"]},
                             {"tones":["E#","Cb","D#","G#","Eb","Ab"]}]}]}
                """), json.readTree(variant.prompt().user()));
    }
}
