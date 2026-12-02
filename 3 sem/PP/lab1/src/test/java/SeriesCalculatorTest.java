import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.Timeout;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class SeriesCalculatorTest {

    private static final double TIGHT_DELTA = 1e-9;
    private static final int K = 6;
    private static final String EXPECTED_FOR_0_25 = "0.8944271909999158785636694674925104941762";
    private static final String EXPECTED_FOR_MINUS_0_5 = "1.4142135623730950488016887242096980785696";
    private static final String EXPECTED_FOR_LONG_X = "0.9434563535162708169968234175262461343575";
    private static final String LONG_X = "0.123456789012345678901234567890";
    private static final BigDecimal BIG_TOLERANCE = new BigDecimal("1E-18");

    @Rule
    public final Timeout timeout = Timeout.seconds(30);

    @Test
    public void shouldReturnExactOneWhenXIsZero() {
        assertEquals("при x = 0 сумма ряда равна 1", 1.0, SeriesCalculator.calculateSimple(0.0, K), TIGHT_DELTA);
    }

    @Test
    public void shouldBeCloserToStandardFunctionWhenKIncreases() {
        double standard = 1.0 / Math.sqrt(1.5);

        double errorForSmallK = Math.abs(SeriesCalculator.calculateSimple(0.5, 3) - standard);
        double errorForBigK = Math.abs(SeriesCalculator.calculateSimple(0.5, 8) - standard);

        assertTrue("погрешность при k = 8 (" + errorForBigK + ") должна быть меньше, чем при k = 3 (" + errorForSmallK + ")",
                errorForBigK < errorForSmallK);
    }

    @Test
    public void shouldReturnPositiveValueInsideDomain() {
        assertTrue("calculateSimple(0.999) > 0", SeriesCalculator.calculateSimple(0.999, 10) > 0);
        assertTrue("calculateSimple(-0.999) > 0", SeriesCalculator.calculateSimple(-0.999, 10) > 0);
        assertTrue("calculateBig(0.999) > 0", SeriesCalculator.calculateBig("0.999", 10).signum() > 0);
        assertTrue("calculateBig(-0.999) > 0", SeriesCalculator.calculateBig("-0.999", 10).signum() > 0);
    }

    @Test
    public void shouldNotReturnInfinityOrNaN() {
        double sum = SeriesCalculator.calculateSimple(0.999999, 3);

        assertTrue("сумма не должна быть бесконечностью", Double.isFinite(sum));
        assertEquals("при x -> 1 сумма стремится к 1/sqrt(2)", 1.0 / Math.sqrt(2.0), sum, 1e-3);
    }

    @Test
    public void shouldRejectXOutsideConvergenceInterval() {
        double[] invalidValues = {-1.0, 1.0, 2.5, -2.5};

        for (double x : invalidValues) {
            IllegalArgumentException exception = assertThrows(
                    "x = " + x + " лежит вне интервала сходимости (-1; 1)",
                    IllegalArgumentException.class,
                    () -> SeriesCalculator.calculateSimple(x, K));

            assertTrue("сообщение об ошибке должно объяснять причину, получено: " + exception.getMessage(),
                    exception.getMessage().contains("-1 < x < 1"));
        }
    }

    @Test
    public void shouldRejectNotFiniteX() {
        assertThrows(IllegalArgumentException.class, () -> SeriesCalculator.calculateSimple(Double.NaN, K));
        assertThrows(IllegalArgumentException.class, () -> SeriesCalculator.calculateSimple(Double.POSITIVE_INFINITY, K));
        assertThrows(IllegalArgumentException.class, () -> SeriesCalculator.calculateSimple(Double.NEGATIVE_INFINITY, K));
    }

    @Test
    public void shouldRejectKLessThanOne() {
        assertThrows("k = 0 не является натуральным числом",
                IllegalArgumentException.class, () -> SeriesCalculator.calculateSimple(0.5, 0));
        assertThrows("отрицательное k недопустимо",
                IllegalArgumentException.class, () -> SeriesCalculator.calculateSimple(0.5, -3));
        assertThrows("проверка k общая для обоих методов",
                IllegalArgumentException.class, () -> SeriesCalculator.calculateBig("0.5", 0));
    }

    @Test
    public void shouldRejectXOutsideIntervalForBigDecimal() {
        assertThrows(IllegalArgumentException.class, () -> SeriesCalculator.calculateBig("1.0", K));
        assertThrows(IllegalArgumentException.class, () -> SeriesCalculator.calculateBig("-1.0", K));
        assertThrows(IllegalArgumentException.class, () -> SeriesCalculator.calculateBig("-1.5", K));
    }

    @Test
    public void shouldRejectTextThatIsNotANumber() {
        assertThrows(NumberFormatException.class, () -> SeriesCalculator.calculateBig("abc", K));
        assertThrows(NullPointerException.class, () -> SeriesCalculator.calculateBig(null, K));
    }

    @Test
    public void shouldFinishWhenPrecisionUnderflowsDouble() {
        assertEquals("x = 0: сумма равна 1 при любой точности", 1.0,
                SeriesCalculator.calculateSimple(0.0, 400), TIGHT_DELTA);
        assertEquals("x = 0.5: ряд должен всё равно досчитаться", 1.0 / Math.sqrt(1.5),
                SeriesCalculator.calculateSimple(0.5, 400), TIGHT_DELTA);
    }

    @Test
    public void shouldReturnExactOneForZeroXInBigDecimal() {
        assertEquals("в BigDecimal сумма при x = 0 равна ровно 1",
                0, BigDecimal.ONE.compareTo(SeriesCalculator.calculateBig("0.0", K)));
    }

    @Test
    public void shouldComputeBigDecimalWithHighPrecision() {
        assertBigDecimalClose(EXPECTED_FOR_0_25, SeriesCalculator.calculateBig("0.25", 20));
        assertBigDecimalClose(EXPECTED_FOR_MINUS_0_5, SeriesCalculator.calculateBig("-0.5", 20));
    }

    @Test
    public void shouldKeepAllDigitsOfLongInput() {
        assertBigDecimalClose(EXPECTED_FOR_LONG_X, SeriesCalculator.calculateBig(LONG_X, 20));
    }

    @Test
    public void shouldBeMorePreciseThanDouble() {
        BigDecimal expected = new BigDecimal(EXPECTED_FOR_LONG_X);

        BigDecimal bigDecimalError = SeriesCalculator.calculateBig(LONG_X, 20).subtract(expected).abs();

        double sumAsDouble = SeriesCalculator.calculateSimple(Double.parseDouble(LONG_X), 20);
        BigDecimal doubleError = new BigDecimal(sumAsDouble).subtract(expected).abs();

        assertTrue("BigDecimal (" + bigDecimalError + ") должен быть точнее double (" + doubleError + ")",
                bigDecimalError.compareTo(doubleError) < 0);
    }

    @Test
    public void shouldRoundBothImplementationsToSameInteger() {
        double sumAsDouble = SeriesCalculator.calculateSimple(-0.75, K);
        BigDecimal sumAsBigDecimal = SeriesCalculator.calculateBig("-0.75", K);

        int roundedDouble = (int) Math.round(sumAsDouble);
        int roundedBigDecimal = sumAsBigDecimal.setScale(0, RoundingMode.HALF_UP).intValue();

        assertEquals("округление double должно дать 2", 2, roundedDouble);
        assertEquals("оба способа округления должны совпасть", roundedDouble, roundedBigDecimal);
    }

    @Test
    public void shouldFormatRoundedValueInHexAndOctal() {
        int rounded = (int) Math.round(SeriesCalculator.calculateSimple(-0.75, K));

        assertEquals("0X2", String.format("%#X", rounded));
        assertEquals("02", String.format("%#o", rounded));
    }

    private static void assertBigDecimalClose(String expected, BigDecimal actual) {
        BigDecimal error = actual.subtract(new BigDecimal(expected)).abs();

        assertTrue("погрешность " + error + " должна быть меньше " + BIG_TOLERANCE,
                error.compareTo(BIG_TOLERANCE) < 0);
    }
}
