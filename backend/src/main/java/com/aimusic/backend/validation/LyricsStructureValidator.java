package com.aimusic.backend.validation;

import com.aimusic.backend.dto.SongLanguage;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public final class LyricsStructureValidator {
    private static final Pattern EDGE_SPACE = Pattern.compile("^[\\s\\p{Z}\\uFEFF]+|[\\s\\p{Z}\\uFEFF]+$");

    public enum Problem { TITLE, UNEXPECTED_TEXT, HEADING, LINE_COUNT, CHORUS, HAN_LENGTH }

    // One-based positions. Section zero denotes the preamble. A missing final heading points to EOF + 1.
    public record Issue(Problem problem, int section, int line, String detail) {}
    public record HanCounts(int inRange, int total) {}
    public record Report(boolean title, boolean sections, List<Integer> lineCounts,
                         boolean chorus, HanCounts han, List<Issue> issues) {
        public Report {
            lineCounts = List.copyOf(lineCounts);
            issues = List.copyOf(issues);
        }
    }

    private record Line(int number, String text) {}
    private record Section(Line heading, List<Line> lines) {}
    private record Layout(String prefix, List<String> headings) {}

    private static Layout layout(SongLanguage language) {
        return switch (language) {
            case TRADITIONAL_CHINESE -> new Layout("歌名：", List.of("主歌一", "副歌", "主歌二", "副歌", "橋段"));
            case ENGLISH -> new Layout("Title:", List.of("Verse 1", "Chorus", "Verse 2", "Chorus", "Bridge"));
            case JAPANESE -> new Layout("曲名：", List.of("Aメロ1", "サビ", "Aメロ2", "サビ", "Cメロ"));
        };
    }

    public Report validate(SongLanguage language, String lyrics) {
        var layout = layout(Objects.requireNonNull(language, "language"));
        var issues = new ArrayList<Issue>();
        var sections = new ArrayList<Section>();
        var raw = lyrics == null ? new String[0] : lyrics.split("\\R");
        boolean first = true;
        boolean title = false;
        for (int i = 0; i < raw.length; i++) {
            String text = EDGE_SPACE.matcher(raw[i]).replaceAll("");
            if (text.isEmpty()) continue;
            if (first) {
                first = false;
                title = text.startsWith(layout.prefix()) && text.length() > layout.prefix().length();
                if (!title) issues.add(new Issue(Problem.TITLE, 0, i + 1, "缺少有效歌名，預期 " + layout.prefix()));
                if (!layout.headings().contains(text)) continue;
            }
            var line = new Line(i + 1, text);
            if (layout.headings().contains(text)) {
                sections.add(new Section(line, new ArrayList<>()));
            } else if (sections.isEmpty()) {
                issues.add(new Issue(Problem.UNEXPECTED_TEXT, 0, line.number(), "第一段標題前有額外內容"));
            } else {
                sections.getLast().lines().add(line);
            }
        }
        if (first) issues.add(new Issue(Problem.TITLE, 0, 1, "缺少歌名"));
        boolean ordered = checkSections(layout, sections, raw.length + 1, issues);
        boolean chorus = checkChorus(layout.headings().get(1), sections, issues);
        var han = language == SongLanguage.TRADITIONAL_CHINESE ? countHan(sections, issues) : null;
        return new Report(title, ordered, sections.stream().map(s -> s.lines().size()).toList(),
                chorus, han, issues);
    }

    private boolean checkSections(Layout layout, List<Section> sections, int eof, List<Issue> issues) {
        var expected = layout.headings();
        int next = 0;
        boolean ordered = true;
        for (int i = 0; i < sections.size(); i++) {
            var section = sections.get(i);
            var heading = section.heading();
            int remaining = expected.size() - next;
            if (remaining > sections.size() - i && remaining > 1
                    && expected.get(next + 1).equals(heading.text())) {
                issues.add(new Issue(Problem.HEADING, next + 1, heading.number(), "缺少 " + expected.get(next)));
                next++;
                ordered = false;
            }
            if (next < expected.size() && expected.get(next).equals(heading.text())) {
                next++;
            } else {
                String reason = next >= expected.size() ? "多出段落" : "預期 " + expected.get(next);
                issues.add(new Issue(Problem.HEADING, i + 1, heading.number(), reason + "，實際 " + heading.text()));
                ordered = false;
                if (expected.size() - next >= sections.size() - i) next++;
            }
            if (section.lines().size() != 4) {
                issues.add(new Issue(Problem.LINE_COUNT, i + 1, heading.number(),
                        heading.text() + " 應有 4 行，實際 " + section.lines().size()));
            }
        }
        for (int i = next; i < expected.size(); i++) {
            issues.add(new Issue(Problem.HEADING, i + 1, eof, "缺少 " + expected.get(i)));
            ordered = false;
        }
        return ordered;
    }

    private boolean checkChorus(String heading, List<Section> sections, List<Issue> issues) {
        if (sections.size() < 4) return false;
        var first = sections.get(1);
        var second = sections.get(3);
        if (!first.heading().text().equals(heading) || !second.heading().text().equals(heading)
                || first.lines().size() != 4 || second.lines().size() != 4) return false;
        boolean same = true;
        for (int i = 0; i < 4; i++) {
            var original = first.lines().get(i);
            var repeat = second.lines().get(i);
            if (!original.text().equals(repeat.text())) {
                same = false;
                issues.add(new Issue(Problem.CHORUS, 4, repeat.number(), "與原文第 " + original.number() + " 行不同"));
            }
        }
        return same;
    }

    private HanCounts countHan(List<Section> sections, List<Issue> issues) {
        int total = 0;
        int valid = 0;
        for (int i = 0; i < sections.size(); i++) {
            for (var line : sections.get(i).lines()) {
                total++;
                long count = line.text().codePoints()
                        .filter(cp -> Character.isLetter(cp) && Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN)
                        .count();
                if (count >= 8 && count <= 12) valid++;
                else issues.add(new Issue(Problem.HAN_LENGTH, i + 1, line.number(), count + " 個漢字"));
            }
        }
        return new HanCounts(valid, total);
    }
}
