import org.junit.Before;
import org.junit.Test;

import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class HangGliderTest {

    private static final Date DATE = new Date(1_700_000_000_000L);

    private HangGlider glider;

    @Before
    public void setUp() {
        glider = new HangGlider("HG-1", "D-Alpha", "Стриж", DATE, 1500, 110, "", 14.5, "Карбон");
    }

    @Test
    public void shouldReturnOwnGetters() {
        assertEquals(14.5, glider.getSailArea(), 1e-9);
        assertEquals("Карбон", glider.getFrameMaterial());
    }

    @Test
    public void shouldDescribeSpecificInfo() {
        assertEquals("Дельтоплан [Площадь крыла: 14.5, Материал: Карбон]", glider.getSpecificInfo());
    }

    @Test
    public void shouldIncludeTypeAndSpecificFieldsInToString() {
        String text = glider.toString();

        assertTrue(text.startsWith("HangGlider;HG-1;"));
        assertTrue(text.endsWith(";14.5;Карбон"));
    }
}
