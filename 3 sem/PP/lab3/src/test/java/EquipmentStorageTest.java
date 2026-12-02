import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class EquipmentStorageTest {

    private static final Date RELEASE_DATE = new Date(1_700_000_000_000L);

    private EquipmentStorage storage;
    private HangGlider cheapHangGlider;
    private MotorGlider expensiveMotorGlider;

    @Before
    public void setUp() {
        storage = new EquipmentStorage();

        cheapHangGlider = new HangGlider("ID-1", "HG-1", "Атлас", RELEASE_DATE,
                1000.0, 100.0, "Инструкция", 10.0, "Алюминий");
        expensiveMotorGlider = new MotorGlider("ID-2", "MG-1", "Сокол", RELEASE_DATE,
                5000.0, 200.0, "Инструкция", 40.0, 15.0);
    }

    @Test
    public void shouldStoreMachineInListAndMap() {
        storage.add(cheapHangGlider);

        assertEquals(1, storage.getList().size());
        assertEquals(cheapHangGlider, storage.getMap().get("ID-1"));
    }

    @Test
    public void shouldKeepInsertionOrderInList() {
        storage.add(cheapHangGlider);
        storage.add(expensiveMotorGlider);

        assertEquals(Arrays.asList(cheapHangGlider, expensiveMotorGlider), storage.getList());
    }

    @Test
    public void shouldRemoveMachineById() {
        storage.add(cheapHangGlider);
        storage.add(expensiveMotorGlider);

        storage.remove("ID-1");

        assertEquals(1, storage.getList().size());
        assertNull("объект должен исчезнуть и из карты", storage.getMap().get("ID-1"));
        assertEquals(expensiveMotorGlider, storage.getList().get(0));
    }

    @Test
    public void shouldDoNothingWhenRemovingUnknownId() {
        storage.add(cheapHangGlider);

        storage.remove("нет такого id");

        assertEquals(1, storage.getList().size());
    }

    @Test
    public void shouldClearListAndMap() {
        storage.add(cheapHangGlider);
        storage.add(expensiveMotorGlider);

        storage.clear();

        assertTrue(storage.getList().isEmpty());
        assertTrue(storage.getMap().isEmpty());
    }

    @Test
    public void shouldSortByPriceAscending() {
        storage.add(expensiveMotorGlider);
        storage.add(cheapHangGlider);

        storage.sortByPrice();

        assertEquals(Arrays.asList(cheapHangGlider, expensiveMotorGlider), storage.getList());
    }

    @Test
    public void shouldSortByModelName() {
        storage.add(expensiveMotorGlider);
        storage.add(cheapHangGlider);

        storage.sortByModelName();

        assertEquals("Атлас", storage.getList().get(0).getModelName());
        assertEquals("Сокол", storage.getList().get(1).getModelName());
    }

    @Test
    public void shouldIgnoreMachineWithoutId() {
        HangGlider withoutId = new HangGlider(null, "HG-2", "Без id", RELEASE_DATE,
                100.0, 100.0, 10.0, "Сталь");

        storage.add(withoutId);
        storage.add(null);

        assertTrue("объекты без id в хранилище не попадают", storage.getList().isEmpty());
    }
}
