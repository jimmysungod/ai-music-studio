package com.aimusic.backend;

import com.aimusic.backend.validation.LyricsStructureValidator;
import com.aimusic.backend.validation.LyricsStructureValidator.HanCounts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.aimusic.backend.dto.SongLanguage.*;
import static com.aimusic.backend.validation.LyricsStructureValidator.Problem.*;
import static org.junit.jupiter.api.Assertions.*;

class LyricsStructureValidatorTest {
    private final LyricsStructureValidator validator = new LyricsStructureValidator();
    private static final String LINES = "one\ntwo\nthree\nfour\n";
    private static final String SONG = "Title: Sample\nVerse 1\n" + LINES + "Chorus\n" + LINES
            + "Verse 2\n" + LINES + "Chorus\n" + LINES + "Bridge\n" + LINES;

    @Test
    void acceptsWhitespaceAndWindowsLineEndings() {
        var report = validator.validate(ENGLISH, "\r\n\uFEFF" + SONG.replace("\n", "　\r\n\r\n "));
        assertTrue(report.issues().isEmpty());
        assertTrue(report.chorus());
        assertNull(report.han());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \n　", "Title:   ", "歌名：錯誤語言"})
    void rejectsEmptyOrWrongTitle(String lyrics) {
        var report = validator.validate(ENGLISH, lyrics);
        assertFalse(report.title());
        assertFalse(report.sections());
        assertFalse(report.chorus());
        assertTrue(report.lineCounts().isEmpty());
    }

    @Test
    void missingTitleDoesNotConsumeFirstHeading() {
        var report = validator.validate(ENGLISH, SONG.substring(SONG.indexOf("Verse 1")));
        assertFalse(report.title());
        assertTrue(report.sections());
        assertEquals(TITLE, report.issues().getFirst().problem());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "Verse 2\n", "[Bridge]\n", "Bridge\nBridge\n"})
    void reportsMissingWrongOrExtraHeadings(String replacement) {
        var report = validator.validate(ENGLISH, SONG.replace("Bridge\n", replacement));
        assertFalse(report.sections());
        assertTrue(report.issues().stream().anyMatch(issue -> issue.problem() == HEADING));
    }

    @Test
    void identifiesMissingMiddleSectionWithoutReportingBridgeMissing() {
        var report = validator.validate(ENGLISH, SONG.replace("Verse 2\n" + LINES, ""));
        assertFalse(report.sections());
        assertEquals(1, report.issues().size());
        var issue = report.issues().getFirst();
        assertEquals(3, issue.section());
        assertTrue(issue.detail().contains("Verse 2"));
    }

    @Test
    void reportsExtraTextAndEmptySection() {
        var report = validator.validate(ENGLISH, SONG.replace("Verse 1\n" + LINES, "noise\nVerse 1\n"));
        assertEquals(UNEXPECTED_TEXT, report.issues().getFirst().problem());
        assertEquals(LINE_COUNT, report.issues().getLast().problem());
        assertEquals(0, report.lineCounts().getFirst());
    }

    @Test
    void identicalShortChorusesStillFail() {
        var report = validator.validate(ENGLISH, SONG.replace("Chorus\none\n", "Chorus\n"));
        assertTrue(report.sections());
        assertFalse(report.chorus());
        assertEquals(2, report.issues().size());
    }

    @Test
    void preservesJapaneseChorusPunctuationAndInternalSpaces() {
        String song = "曲名：朝\nAメロ1\n" + LINES + "サビ\n" + LINES + "Aメロ2\n" + LINES
                + "サビ\n" + LINES + "Cメロ\n" + LINES;
        assertTrue(validator.validate(JAPANESE, song).issues().isEmpty());
        var report = validator.validate(JAPANESE, song.replaceFirst("サビ\none\ntwo", "サビ\no ne\ntwo！"));
        assertFalse(report.chorus());
        assertEquals(2, report.issues().size());
        var issue = report.issues().getFirst();
        assertEquals(CHORUS, issue.problem());
        assertEquals(4, issue.section());
        assertEquals(18, issue.line());
    }

    @Test
    void countsHanCodePointsIncludingRepeatedChorusAtBothBoundaries() {
        String lines = "一二三四五六七𠀀，ABC\n" + "字".repeat(12) + "\n"
                + "字".repeat(7) + "。！\n" + "字".repeat(13) + "\n";
        String song = "歌名：八\n主歌一\n" + lines + "副歌\n" + lines + "主歌二\n" + lines
                + "副歌\n" + lines + "橋段\n" + lines;
        var report = validator.validate(TRADITIONAL_CHINESE, song);
        assertEquals(new HanCounts(10, 20), report.han());
        assertEquals(10, report.issues().size());
        assertTrue(report.issues().stream().allMatch(issue -> issue.problem() == HAN_LENGTH));
    }
}
