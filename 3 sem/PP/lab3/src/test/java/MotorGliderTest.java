import org.junit.Before;
import org.junit.Test;

import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MotorGliderTest {

    private static final Date DATE = new Date(1_700_000_000_000L);

    private MotorGlider glider;

    @Before
    public void setUp() {
        glider = new MotorGlider("MG-1", "M-Delta", "Сокол", DATE, 5000, 200, "", 85, 95);
    }

    @Test
    public void shouldReturnOwnGetters() {
        assertEquals(85.0, glider.getEnginePower(), 1e-9);
        assertEquals(95.0, glider.getFuelCapacity(), 1e-9);
    }

    @Test
    public void shouldDescribeSpecificInfo() {
        assertEquals("Мотоплан [Мощность двигателя: 85.0, Бак: 95.0]", glider.getSpecificInfo());
    }

    @Test
    public void shouldIncludeTypeAndSpecificFieldsInToString() {
        String text = glider.toString();

        assertTrue(text.startsWith("MotorGlider;MG-1;"));
        assertTrue(text.endsWith(";85.0;95.0"));
    }
}
