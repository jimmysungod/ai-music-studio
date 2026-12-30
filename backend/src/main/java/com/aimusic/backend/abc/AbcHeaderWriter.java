package com.aimusic.backend.abc;

public final class AbcHeaderWriter {
    public String write(AbcScoreInput input) {
        AbcConversionException.requireInput(input, "");
        var context = input.request().context();
        var meter = context.meter();
        var signature = AbcKeySignature.from(context.key());
        return "X:1\nT:Untitled\nM:" + meter.numerator() + "/" + meter.denominator()
                + "\nL:1/16\nQ:1/4=" + input.tempo().quarterNotesPerMinute()
                + "\nK:" + signature.symbol() + "\n";
    }
}
