package dev.calscumator;

import java.math.BigDecimal;
import java.math.MathContext;

class Calculator implements java.io.Serializable {
    String value = "0", left = "", op = "";
    boolean fresh = true;
    boolean hasValue;
    private String completedExpression = "";
    static final String ERROR = "Cannot divide by zero";

    String displayValue() {
        if (!op.isEmpty()) {
            String pending = groupDigits(left) + op;
            return fresh || !hasValue ? pending : pending + groupDigits(value);
        }
        return hasValue ? groupDigits(value) : "";
    }

    private String groupDigits(String number) {
        if (number.equals(ERROR) || number.indexOf('E') >= 0) return number;
        int firstDigit = number.startsWith("-") ? 1 : 0;
        int decimalPoint = number.indexOf('.');
        int integerEnd = decimalPoint < 0 ? number.length() : decimalPoint;
        if (integerEnd - firstDigit <= 3) return number;

        StringBuilder formatted = new StringBuilder(number.length() + number.length() / 3);
        formatted.append(number, 0, firstDigit);
        for (int index = firstDigit; index < integerEnd; index++) {
            if (index > firstDigit && (integerEnd - index) % 3 == 0) formatted.append(',');
            formatted.append(number.charAt(index));
        }
        return formatted.append(number, integerEnd, number.length()).toString();
    }

    boolean showsCursor() {
        return !hasValue || !fresh || !op.isEmpty();
    }

    boolean isOnePlusShortcut() {
        return fresh && left.equals("1") && op.equals("+");
    }

    String completedExpression() {
        return completedExpression;
    }

    String format(BigDecimal n) {
        n = n.round(MathContext.DECIMAL64).stripTrailingZeros();
        return n.scale() < -15 || n.precision() - n.scale() > 16 || n.scale() > 18
                ? n.toString() : n.toPlainString();
    }

    String press(String key) {
        if (!key.equals("=") || value.equals(ERROR)) completedExpression = "";
        if (key.equals("00")) {
            press("0");
            return press("0");
        }
        if (value.equals(ERROR) || key.equals("AC")) {
            value = "0";
            left = op = "";
            fresh = true;
            hasValue = false;
            if ("÷×−+=%±".contains(key)) return null;
        }
        if ("÷×−+=".contains(key)) {
            if (key.equals("=") && !op.isEmpty() && (fresh || !hasValue)) return null;
            String record = null;
            if (!op.isEmpty() && !fresh && hasValue) {
                BigDecimal a = new BigDecimal(left), b = new BigDecimal(value);
                String expression = left + " " + op + " " + value;
                if (key.equals("=")) {
                    completedExpression = groupDigits(left) + op + groupDigits(value);
                }
                switch (op) {
                    case "+": value = format(a.add(b)); break;
                    case "−": value = format(a.subtract(b)); break;
                    case "×": value = format(a.multiply(b)); break;
                    case "÷":
                        if (b.signum() == 0) {
                            value = ERROR;
                            op = "";
                            fresh = true;
                            return null;
                        }
                        value = format(a.divide(b, MathContext.DECIMAL64));
                }
                record = expression + " = " + value;
            }
            fresh = true;
            if (key.equals("=")) {
                op = "";
            } else {
                left = value;
                op = key;
            }
            return record;
        }
        switch (key) {
            case "AC": break;
            case "±":
                if (fresh && !op.isEmpty()) value = "0";
                value = value.startsWith("-") ? value.substring(1) : "-" + value;
                fresh = false;
                hasValue = true;
                break;
            case "%":
                if (fresh && !op.isEmpty()) break;
                BigDecimal part = new BigDecimal(value).movePointLeft(2);
                if (op.equals("+") || op.equals("−")) part = part.multiply(new BigDecimal(left));
                value = format(part);
                fresh = op.isEmpty();
                break;
            case "⌫":
                if (fresh && !op.isEmpty()) {
                    op = "";
                    fresh = false;
                } else {
                    boolean clearEntry = fresh || value.length() <= 1 || value.contains("E");
                    value = clearEntry ? "0" : value.substring(0, value.length() - 1);
                    if (value.equals("-")) {
                        value = "0";
                        clearEntry = true;
                    }
                    if (clearEntry && !op.isEmpty()) {
                        value = left;
                        hasValue = true;
                        fresh = true;
                    } else {
                        hasValue = !clearEntry;
                        fresh = false;
                    }
                }
                break;
            default:
                if (fresh || value.contains("E")) value = "0";
                fresh = false;
                hasValue = true;
                if (key.equals(".")) {
                    if (!value.contains(".")) value += ".";
                } else if (value.replace("-", "").replace(".", "").length() < 16) {
                    if (value.equals("0") || value.equals("-0")) value = value.replace("0", "");
                    value += key;
                }
        }
        return null;
    }
}
