import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.util.Arrays;
import java.util.Collection;

import static org.junit.Assert.assertEquals;

@RunWith(Parameterized.class)
public class SeriesCalculatorParametersTest {

    private static final double TOLERANCE_FACTOR = 100.0;

    @Parameterized.Parameters(name = "x = {0}, k = {1}")
    public static Collection<Object[]> data() {
        return Arrays.asList(new Object[][]{
                {"-0.90", 6},
                {"-0.75", 8},
                {"-0.50", 6},
                {"-0.25", 6},
                {"0.00", 6},
                {"0.25", 6},
                {"0.50", 3},
                {"0.50", 8},
                {"0.75", 8},
                {"0.90", 6},
                {"0.123456789", 10}
        });
    }

    private final String x;

    private final int k;

    private final double expected;

    public SeriesCalculatorParametersTest(String x, int k) {
        this.x = x;
        this.k = k;
        this.expected = 1.0 / Math.sqrt(1.0 + Double.parseDouble(x));
    }

    @Test
    public void shouldMatchStandardFunctionInDouble() {
        double actual = SeriesCalculator.calculateSimple(Double.parseDouble(x), k);

        assertEquals(description(), expected, actual, tolerance());
    }

    @Test
    public void shouldMatchStandardFunctionInBigDecimal() {
        double actual = SeriesCalculator.calculateBig(x, k).doubleValue();

        assertEquals(description(), expected, actual, tolerance());
    }

    @Test
    public void shouldAgreeBetweenDoubleAndBigDecimal() {
        double fromDouble = SeriesCalculator.calculateSimple(Double.parseDouble(x), k);
        double fromBigDecimal = SeriesCalculator.calculateBig(x, k).doubleValue();

        assertEquals(description(), fromDouble, fromBigDecimal, tolerance());
    }

    private double tolerance() {
        return TOLERANCE_FACTOR * Math.pow(10, -k);
    }

    private String description() {
        return "x = " + x + ", k = " + k;
    }
}
