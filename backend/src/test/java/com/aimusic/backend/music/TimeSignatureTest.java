package com.aimusic.backend.music;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class TimeSignatureTest {
    @ParameterizedTest
    @CsvSource({
            "2,4,1,2", "3,4,3,4", "4,4,1,1",
            "6,8,3,4", "9,8,9,8", "12,8,3,2",
            "5,4,5,4", "7,16,7,16", "1,1,1,1"
    })
    void preservesWrittenMeterAndReturnsExactCapacity(int top, int bottom, int reducedTop, int reducedBottom) {
        var meter = new TimeSignature(top, bottom);
        assertEquals(NoteDuration.of(reducedTop, reducedBottom), meter.capacity());
        assertEquals(top, meter.numerator());
        assertEquals(bottom, meter.denominator());
    }

    @Test
    void distinguishesSimpleTripleAndCompoundDupleMeters() {
        var threeFour = new TimeSignature(3, 4);
        var sixEight = new TimeSignature(6, 8);
        assertNotEquals(threeFour, sixEight);
        assertEquals(threeFour.capacity(), sixEight.capacity());
        var dottedQuarter = NoteDuration.QUARTER.dotted();
        assertEquals(dottedQuarter.add(dottedQuarter), sixEight.capacity());
    }

    @Test
    void supportsLargestPositiveIntComponentsWithoutRounding() {
        var meter = new TimeSignature(Integer.MAX_VALUE, 1 << 30);
        assertEquals(NoteDuration.of(2147483647L, 1073741824L), meter.capacity());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void rejectsNonPositiveNumerator(int numerator) {
        assertThrows(IllegalArgumentException.class, () -> new TimeSignature(numerator, 4));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -4, Integer.MIN_VALUE, 3, 6, 12, Integer.MAX_VALUE})
    void rejectsInvalidDenominatorBeforeReduction(int denominator) {
        assertThrows(IllegalArgumentException.class, () -> new TimeSignature(3, denominator));
    }
}
