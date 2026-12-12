package dev.calscumator;

import org.junit.Test;
import static org.junit.Assert.*;

public class CalculatorTest {
    void check(String keys, String expected) {
        Calculator c = new Calculator();
        for (String k : keys.split(" ")) c.press(k);
        assertEquals(expected, c.value);
    }
    @Test public void arithmetic() {
        check(". 1 + . 2 =", "0.3");
        check("8 − 3 × 2 =", "10");
        check("9 ÷ 4 =", "2.25");
        check("2 0 0 + 1 0 % =", "220");
        check("5 × 2 0 % =", "1");
        check("5 ± + 3 =", "-2");
    }
    @Test public void editing() {
        check("1 2 ⌫ + × 5 =", "5");
        check("1 . . 2", "1.2");
        check("9 ÷ 0 =", Calculator.ERROR);
        check("9 ÷ 0 = 7", "7");
        check("1 + 3 AC 6", "6");
    }

    @Test public void displayDistinguishesEmptyInputFromZero() {
        Calculator c = new Calculator();
        assertEquals("", c.displayValue());
        c.press("0");
        assertEquals("0", c.displayValue());
        c.press("⌫");
        assertEquals("", c.displayValue());
        for (String key : new String[]{"2", "−", "2", "="}) c.press(key);
        assertEquals("0", c.displayValue());
        c.press("AC");
        assertEquals("", c.displayValue());
    }

    @Test public void showsTheActiveExpressionInOneLine() {
        Calculator c = new Calculator();
        c.press("5");
        c.press("1");
        c.press("+");
        assertEquals("51+", c.displayValue());
        assertTrue(c.showsCursor());
        c.press("2");
        assertEquals("51+2", c.displayValue());
        assertEquals("", c.completedExpression());
        assertEquals("51 + 2 = 53", c.press("="));
        assertEquals("53", c.displayValue());
        assertEquals("51+2", c.completedExpression());
        assertFalse(c.showsCursor());
        c.press("7");
        assertEquals("", c.completedExpression());
    }

    @Test public void erasedOperandIsNotTreatedAsZero() {
        Calculator c = new Calculator();
        for (String key : new String[]{"1", "2", "+", "3", "⌫"}) c.press(key);
        assertEquals("12+", c.displayValue());
        assertNull(c.press("="));
        assertEquals("12+", c.displayValue());
        c.press("0");
        assertEquals("12 + 0 = 12", c.press("="));
    }

    @Test public void groupsDisplayedDigitsWithoutChangingOperands() {
        Calculator c = new Calculator();
        for (String key : new String[]{"1", "2", "3", "4", ".", "5", "±", "+", "2", "0", "0", "0"}) {
            c.press(key);
        }
        assertEquals("-1,234.5+2,000", c.displayValue());
        assertEquals("-1234.5 + 2000 = 765.5", c.press("="));
        assertEquals("-1,234.5+2,000", c.completedExpression());

        c.press("9");
        c.press("00");
        c.press("00");
        assertEquals("90,000", c.displayValue());
        c.press("⌫");
        assertEquals("9,000", c.displayValue());
    }

    @Test public void onePlusShortcutRequiresAnEmptyRightOperand() {
        Calculator c = new Calculator();
        c.press("1");
        assertFalse(c.isOnePlusShortcut());
        c.press("+");
        assertTrue(c.isOnePlusShortcut());
        c.press("2");
        assertFalse(c.isOnePlusShortcut());
        assertEquals("1 + 2 = 3", c.press("="));
        assertFalse(c.isOnePlusShortcut());
    }
}
