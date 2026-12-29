package com.aimusic.backend.music;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigInteger;
import java.util.List;

import static com.aimusic.backend.music.NoteDuration.*;
import static org.junit.jupiter.api.Assertions.*;

class NoteDurationTest {
    @Test
    void representsWholeNoteFractions() {
        assertEquals(List.of("1/1", "1/2", "1/4", "1/8", "1/16"),
                List.of(WHOLE, HALF, QUARTER, EIGHTH, SIXTEENTH).stream().map(Object::toString).toList());
    }

    @Test
    void canonicalConstructorPreservesValueEquality() {
        var duration = new NoteDuration(BigInteger.valueOf(6), BigInteger.valueOf(24));
        assertEquals(QUARTER, duration);
        assertEquals(QUARTER.hashCode(), duration.hashCode());
        assertEquals(0, duration.compareTo(QUARTER));
        assertEquals(BigInteger.ONE, duration.numerator());
        assertEquals(BigInteger.valueOf(4), duration.denominator());
    }

    @ParameterizedTest
    @CsvSource({"0,4", "1,0", "0,0", "-1,4", "1,-4", "-1,-4"})
    void rejectsNonPositiveComponents(long numerator, long denominator) {
        assertThrows(IllegalArgumentException.class, () -> of(numerator, denominator));
    }

    @Test
    void rejectsNulls() {
        assertThrows(NullPointerException.class, () -> new NoteDuration(null, BigInteger.ONE));
        assertThrows(NullPointerException.class, () -> new NoteDuration(BigInteger.ONE, null));
        assertThrows(NullPointerException.class, () -> QUARTER.add(null));
        assertThrows(NullPointerException.class, () -> QUARTER.compareTo(null));
    }

    @Test
    void addsAndComparesAcrossDenominators() {
        var sum = QUARTER.add(EIGHTH);
        assertEquals(of(3, 8), sum);
        assertEquals(sum, EIGHTH.add(QUARTER));
        assertTrue(sum.compareTo(HALF) < 0);
        assertTrue(sum.compareTo(QUARTER) > 0);
        assertEquals(WHOLE, sum.add(EIGHTH).add(HALF));
        assertEquals(of(5, 4), WHOLE.add(QUARTER));
    }

    @Test
    void addsOneDotToTheBaseValue() {
        assertEquals(of(3, 8), QUARTER.dotted());
        assertEquals(of(3, 16), EIGHTH.dotted());
        assertEquals(of(3, 2), WHOLE.dotted());
    }

    @Test
    void threeTripletNotesTakeTheTimeOfTwoOrdinaryNotes() {
        var unit = EIGHTH.triplet();
        assertEquals(of(1, 12), unit);
        assertEquals(QUARTER, unit.add(unit).add(unit));
        assertEquals(of(1, 6), QUARTER.triplet());
    }

    @Test
    void retainsDifferencesBeyondLongAndDoublePrecision() {
        var large = BigInteger.ONE.shiftLeft(100);
        var small = new NoteDuration(BigInteger.ONE, large);
        var sum = WHOLE.add(small);
        assertTrue(sum.compareTo(WHOLE) > 0);
        assertTrue(WHOLE.compareTo(sum) < 0);
        assertEquals(large.add(BigInteger.ONE), sum.numerator());
        assertEquals(large, sum.denominator());
        assertEquals(small, small.dotted().triplet());
    }
}
