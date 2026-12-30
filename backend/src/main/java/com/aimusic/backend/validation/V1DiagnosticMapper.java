package com.aimusic.backend.validation;

import com.aimusic.backend.dto.ChordDiagnostic;
import com.aimusic.backend.dto.MelodyDiagnostic;
import com.aimusic.backend.validation.core.*;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

final class V1DiagnosticMapper {
    private V1DiagnosticMapper() {}

    private static final Map<Code, ChordDiagnostic.Code> CHORD =
            Arrays.stream(ChordDiagnostic.Code.values())
                    .collect(Collectors.toUnmodifiableMap(V1DiagnosticMapper::decode, Function.identity()));

    private static Code decode(ChordDiagnostic.Code code) {
        return switch (code) {
            case INVALID_JSON -> Code.INVALID_JSON;
            case INVALID_SCHEMA -> Code.INVALID_SCHEMA;
            case INVALID_METER -> Code.INVALID_METER;
            case MEASURE_COUNT_MISMATCH -> Code.MEASURE_COUNT_MISMATCH;
            case INVALID_BASS -> Code.INVALID_BASS;
            case MEASURE_OVERFLOW -> Code.MEASURE_OVERFLOW;
            case MEASURE_UNDERFULL -> Code.MEASURE_UNDERFULL;
            case OUT_OF_KEY -> Code.OUT_OF_KEY;
        };
    }

    static Diagnostic fromChord(ChordDiagnostic dto, Document source) {
        requireSource(source, Document.PROGRESSION);
        return diagnostic(decode(dto.code()), new Location(source, dto.path()),
                dto.expected(), dto.actual(), null);
    }

    static ChordDiagnostic toChord(Diagnostic diagnostic) {
        requireSource(diagnostic.at().document(), Document.PROGRESSION);
        var code = CHORD.get(diagnostic.code());
        if (code == null) throw new IllegalArgumentException("Unsupported v1 Chord diagnostic");
        return new ChordDiagnostic(code, diagnostic.at().pointer(),
                diagnostic.comparison().map(Comparison::expected).orElse(null),
                diagnostic.comparison().map(Comparison::actual).orElse(null));
    }

    private static final Map<Code, MelodyDiagnostic.Code> MELODY =
            Arrays.stream(MelodyDiagnostic.Code.values())
                    .collect(Collectors.toUnmodifiableMap(V1DiagnosticMapper::decode, Function.identity()));

    private static Code decode(MelodyDiagnostic.Code code) {
        return switch (code) {
            case INVALID_JSON -> Code.INVALID_JSON;
            case INVALID_SCHEMA -> Code.INVALID_SCHEMA;
            case INVALID_METER -> Code.INVALID_METER;
            case MEASURE_COUNT_MISMATCH -> Code.MEASURE_COUNT_MISMATCH;
            case INVALID_BASS -> Code.INVALID_BASS;
            case MEASURE_OVERFLOW -> Code.MEASURE_OVERFLOW;
            case MEASURE_UNDERFULL -> Code.MEASURE_UNDERFULL;
            case OUT_OF_KEY -> Code.OUT_OF_KEY;
            case UNSUPPORTED_METER -> Code.UNSUPPORTED_METER;
            case INVALID_RANGE -> Code.INVALID_RANGE;
            case INVALID_PITCH -> Code.INVALID_PITCH;
            case PITCH_OUT_OF_RANGE -> Code.PITCH_OUT_OF_RANGE;
            case EMPTY_MELODY -> Code.EMPTY_MELODY;
            case ACCENT_NON_CHORD -> Code.ACCENT_NON_CHORD;
            case HELD_NON_CHORD -> Code.HELD_NON_CHORD;
        };
    }

    static Diagnostic fromMelody(MelodyDiagnostic dto, Document source) {
        requireSource(source, Document.MELODY);
        return diagnostic(decode(dto.code()), new Location(source, dto.path()),
                dto.expected(), dto.actual(), dto.chordPath());
    }

    static MelodyDiagnostic toMelody(Diagnostic diagnostic) {
        requireSource(diagnostic.at().document(), Document.MELODY);
        var code = MELODY.get(diagnostic.code());
        if (code == null) throw new IllegalArgumentException("Unsupported v1 Melody diagnostic");
        return new MelodyDiagnostic(code, diagnostic.at().pointer(),
                diagnostic.comparison().map(Comparison::expected).orElse(null),
                diagnostic.comparison().map(Comparison::actual).orElse(null),
                diagnostic.related().map(Location::pointer).orElse(null));
    }

    private static void requireSource(Document source, Document output) {
        if (source != Document.REQUEST && source != output) {
            throw new IllegalArgumentException("Incompatible v1 document");
        }
    }

    private static Diagnostic diagnostic(Code code, Location at, Long expected, Long actual, String chordPath) {
        if ((expected == null) != (actual == null)) {
            throw new IllegalArgumentException("Incomplete comparison");
        }
        Optional<Comparison> comparison = expected == null ? Optional.empty() : Optional.of(
                new Comparison(code.comparisonUnit(at.document()).orElseThrow(IllegalArgumentException::new),
                        expected, actual));
        var related = Optional.ofNullable(chordPath).map(path -> new Location(Document.REQUEST, path));
        return new Diagnostic(code, at, related, comparison, Optional.empty());
    }

    static MelodyDiagnostic nestedChord(String prefix, ChordDiagnostic dto) {
        if (!"/context".equals(prefix) && !"/progression".equals(prefix)) {
            throw new IllegalArgumentException("Unknown request component");
        }
        var error = fromChord(dto, Document.REQUEST);
        if (error.severity() != Severity.ERROR) {
            throw new IllegalArgumentException("Progression notices stay on the original draft");
        }
        var at = new Location(Document.REQUEST, prefix + error.at().pointer());
        return toMelody(new Diagnostic(error.code(), at, error.related(), error.comparison(), error.suggestion()));
    }
}
