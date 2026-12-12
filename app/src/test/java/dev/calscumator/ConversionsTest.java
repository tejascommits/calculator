package dev.calscumator;

import org.junit.Test;
import static dev.calscumator.Conversions.Category.*;
import static org.junit.Assert.assertEquals;

public class ConversionsTest {
    private void check(Conversions.Category category, int source, int target,
            String input, String expected) {
        assertEquals(expected, Conversions.convert(input, category.units[source], category.units[target]));
    }

    @Test public void convertsAcrossMeasurementCategories() {
        check(LENGTH, 1, 0, "1", "0.3048");
        check(AREA, 1, 0, "1", "0.09290304");
        check(VOLUME, 1, 0, "1", "3.785411784");
        check(WEIGHT, 1, 0, "1", "0.45359237");
        check(SPEED, 0, 2, "36", "10");
        check(PRESSURE, 3, 0, "1", "101325");
        check(POWER, 1, 0, "1,5", "1500");
    }

    @Test public void appliesTemperatureOffsetsInBothDirections() {
        check(TEMPERATURE, 1, 0, "32", "0");
        check(TEMPERATURE, 0, 1, "-40", "-40");
        check(TEMPERATURE, 2, 1, "273.15", "32");
        check(TEMPERATURE, 1, 2, "-459.67", "0");
    }

    @Test public void convertsSignedIntegersBetweenBases() {
        check(NUMBER_SYSTEM, 0, 1, "42", "101010");
        check(NUMBER_SYSTEM, 3, 2, "-ff", "-377");
    }

    @Test(expected = NumberFormatException.class)
    public void rejectsDigitsOutsideTheSelectedBase() {
        check(NUMBER_SYSTEM, 1, 0, "102", "");
    }
}
