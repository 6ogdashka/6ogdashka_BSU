import org.junit.Before;
import org.junit.Test;

import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class FlyingMachineTest {

    private static final Date DATE = new Date(1_700_000_000_000L);

    private HangGlider machine;

    @Before
    public void setUp() {
        machine = new HangGlider("HG-1", "D-Alpha", "Стриж", DATE, 1500, 110, "Инструкция", 14.5, "Карбон");
    }

    @Test
    public void shouldReturnFieldsFromGetters() {
        assertEquals("HG-1", machine.getId());
        assertEquals("D-Alpha", machine.getModelCode());
        assertEquals("Стриж", machine.getModelName());
        assertEquals(DATE, machine.getReleaseDate());
        assertEquals(1500, machine.getPrice(), 1e-9);
        assertEquals(110, machine.getMaxWeight(), 1e-9);
        assertEquals("Инструкция", machine.getManual());
    }

    @Test
    public void shouldFormatBaseFieldsInToString() {
        String text = machine.toString();

        assertTrue(text.contains("HG-1;D-Alpha;Стриж;"));
        assertTrue(text.contains(";1500.0;110.0;Инструкция"));
    }

    @Test
    public void shouldTreatNullManualAsEmpty() {
        HangGlider noManual = new HangGlider("HG-2", "D-B", "Буревестник", DATE, 1000, 100, null, 10, "Сталь");

        assertEquals("", noManual.getManual());
    }
}
