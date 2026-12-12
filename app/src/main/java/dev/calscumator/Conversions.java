package dev.calscumator;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;

final class Conversions {
    private static final MathContext PRECISION = MathContext.DECIMAL128;
    private static final MathContext DISPLAY_PRECISION = new MathContext(14, RoundingMode.HALF_EVEN);

    enum Category {
        CURRENCY("Currency", "USD, INR, EUR", unit("USD"), unit("INR"), unit("EUR"), unit("GBP"),
                unit("CAD"), unit("AUD"), unit("JPY"), unit("CHF"), unit("CNY"), unit("SGD"),
                unit("NZD"), unit("KRW")),
        LENGTH("Length", "Metres, feet, miles",
                unit("Metre (m)", "1"), unit("Foot (ft)", "0.3048"), unit("Millimetre (mm)", "0.001"),
                unit("Centimetre (cm)", "0.01"), unit("Kilometre (km)", "1000"),
                unit("Inch (in)", "0.0254"), unit("Yard (yd)", "0.9144"), unit("Mile (mi)", "1609.344")),
        AREA("Area", "Square metres, acres",
                unit("Square metre (m²)", "1"), unit("Square foot (ft²)", "0.09290304"),
                unit("Square kilometre (km²)", "1000000"), unit("Hectare (ha)", "10000"),
                unit("Acre (ac)", "4046.8564224"), unit("Square mile (mi²)", "2589988.110336")),
        VOLUME("Volume", "Litres, gallons",
                unit("Litre (L)", "1"), unit("US gallon (gal)", "3.785411784"),
                unit("Millilitre (mL)", "0.001"), unit("Cubic metre (m³)", "1000"),
                unit("US fluid ounce (fl oz)", "0.0295735295625"),
                unit("Imperial gallon (gal)", "4.54609")),
        WEIGHT("Weight", "Kilograms, pounds",
                unit("Kilogram (kg)", "1"), unit("Pound (lb)", "0.45359237"),
                unit("Gram (g)", "0.001"), unit("Milligram (mg)", "0.000001"),
                unit("Metric tonne (t)", "1000"), unit("Ounce (oz)", "0.028349523125")),
        TEMPERATURE("Temperature", "Celsius, Fahrenheit, kelvin",
                unit("Celsius (°C)", "1"), new Unit("Fahrenheit (°F)", "5", "9", "32", 0),
                new Unit("Kelvin (K)", "1", "1", "273.15", 0)),
        SPEED("Speed", "km/h, mph, knots",
                new Unit("Kilometres per hour (km/h)", "5", "18", "0", 0),
                unit("Miles per hour (mph)", "0.44704"), unit("Metres per second (m/s)", "1"),
                new Unit("Knot (kn)", "463", "900", "0", 0)),
        PRESSURE("Pressure", "Pascal, bar, psi",
                unit("Pascal (Pa)", "1"), unit("Bar (bar)", "100000"), unit("Kilopascal (kPa)", "1000"),
                unit("Standard atmosphere (atm)", "101325"), unit("Pounds per square inch (psi)", "6894.757293168")),
        POWER("Power", "Watts, horsepower",
                unit("Watt (W)", "1"), unit("Kilowatt (kW)", "1000"), unit("Megawatt (MW)", "1000000"),
                unit("Mechanical horsepower (hp)", "745.69987158227022")),
        NUMBER_SYSTEM("Number system", "Binary, octal, decimal, hex",
                base("Decimal (base 10)", 10), base("Binary (base 2)", 2),
                base("Octal (base 8)", 8), base("Hexadecimal (base 16)", 16));

        final String title;
        final String examples;
        final Unit[] units;

        Category(String title, String examples, Unit... units) {
            this.title = title;
            this.examples = examples;
            this.units = units;
        }
    }

    static final class Unit {
        final String name;
        final BigDecimal numerator;
        final BigDecimal denominator;
        final BigDecimal offset;
        final int radix;

        Unit(String name, String numerator, String denominator, String offset, int radix) {
            this.name = name;
            this.numerator = new BigDecimal(numerator);
            this.denominator = new BigDecimal(denominator);
            this.offset = new BigDecimal(offset);
            this.radix = radix;
        }

        @Override public String toString() {
            return name;
        }
    }

    private static Unit unit(String name) {
        return unit(name, "1");
    }

    private static Unit unit(String name, String scale) {
        return new Unit(name, scale, "1", "0", 0);
    }

    private static Unit base(String name, int radix) {
        return new Unit(name, "1", "1", "0", radix);
    }

    static BigDecimal decimal(String value) {
        return new BigDecimal(value.trim().replace(',', '.'));
    }

    static String convert(String value, Unit from, Unit to) {
        if (from.radix != 0) {
            return new BigInteger(value.trim(), from.radix).toString(to.radix).toUpperCase(Locale.ROOT);
        }
        BigDecimal amount = decimal(value);
        BigDecimal numerator = amount.subtract(from.offset).multiply(from.numerator).multiply(to.denominator);
        BigDecimal denominator = from.denominator.multiply(to.numerator);
        return format(numerator.divide(denominator, PRECISION).add(to.offset));
    }

    static String format(BigDecimal value) {
        BigDecimal rounded = value.round(DISPLAY_PRECISION).stripTrailingZeros();
        int digitsBeforePoint = rounded.precision() - rounded.scale();
        return digitsBeforePoint > 16 || digitsBeforePoint < -8 ? rounded.toString() : rounded.toPlainString();
    }
}
