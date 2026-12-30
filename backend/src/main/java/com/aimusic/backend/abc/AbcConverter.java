package com.aimusic.backend.abc;

/** Converts one validated snapshot to a complete ABC tune with LF line endings. */
public final class AbcConverter {
    private final AbcHeaderWriter header = new AbcHeaderWriter();
    private final AbcMeasureWriter measures = new AbcMeasureWriter();

    public String convert(AbcScoreInput input) {
        var score = new StringBuilder(header.write(input));
        int count = input.request().context().measureCount();
        for (int index = 0; index < count; index++) {
            score.append(measures.write(input, index))
                    .append(index == count - 1 ? " |]\n" : " |\n");
        }
        return score.toString();
    }
}
