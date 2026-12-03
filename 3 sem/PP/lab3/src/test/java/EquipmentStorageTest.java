import org.junit.Before;
import org.junit.Test;

import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class EquipmentStorageTest {

    private static final Date DATE = new Date(1_700_000_000_000L);

    private EquipmentStorage storage;
    private HangGlider cheap;
    private MotorGlider expensive;

    @Before
    public void setUp() {
        storage = new EquipmentStorage();
        cheap = new HangGlider("HG-1", "D-A", "Атлас", DATE, 1000, 100, "Инструкция", 10, "Алюминий");
        expensive = new MotorGlider("MG-2", "M-B", "Сокол", DATE, 5000, 200, "Инструкция", 40, 15);
    }

    @Test
    public void shouldAddMachineToListAndMap() {
        storage.add(cheap);

        assertEquals(1, storage.getList().size());
        assertEquals(cheap, storage.getMap().get("HG-1"));
    }

    @Test
    public void shouldReplaceMachineWithSameId() {
        storage.add(cheap);
        HangGlider updated = new HangGlider("HG-1", "D-A2", "Атлас 2", DATE, 1200, 100, "", 11, "Титан");
        storage.add(updated);

        assertEquals(1, storage.getList().size());
        assertEquals(updated, storage.getMap().get("HG-1"));
    }

    @Test
    public void shouldRemoveByIdFromListAndMap() {
        storage.add(cheap);
        storage.remove("HG-1");

        assertTrue(storage.getList().isEmpty());
        assertNull(storage.getMap().get("HG-1"));
    }

    @Test
    public void shouldIgnoreUnknownIdOnRemove() {
        storage.add(cheap);
        storage.remove("unknown");

        assertEquals(1, storage.getList().size());
    }

    @Test
    public void shouldClearListAndMap() {
        storage.add(cheap);
        storage.add(expensive);
        storage.clear();

        assertTrue(storage.getList().isEmpty());
        assertTrue(storage.getMap().isEmpty());
    }

    @Test
    public void shouldAcceptAdditionsAfterClear() {
        storage.add(cheap);
        storage.clear();
        storage.add(expensive);

        assertEquals(1, storage.getList().size());
        assertEquals(expensive, storage.getMap().get("MG-2"));
    }

    @Test
    public void shouldSortByPriceAscending() {
        storage.add(expensive);
        storage.add(cheap);
        storage.sortByPrice();

        assertEquals(cheap, storage.getList().get(0));
        assertEquals(expensive, storage.getList().get(1));
    }

    @Test
    public void shouldSortByPriceOnEmptyStorage() {
        storage.sortByPrice();

        assertTrue(storage.getList().isEmpty());
    }

    @Test
    public void shouldSortByModelNameAlphabetically() {
        storage.add(expensive);
        storage.add(cheap);
        storage.sortByModelName();

        assertEquals("Атлас", storage.getList().get(0).getModelName());
        assertEquals("Сокол", storage.getList().get(1).getModelName());
    }

    @Test
    public void shouldSortByModelNameOnEmptyStorage() {
        storage.sortByModelName();

        assertTrue(storage.getList().isEmpty());
    }
}
