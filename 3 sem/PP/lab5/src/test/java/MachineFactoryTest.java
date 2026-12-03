import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class MachineFactoryTest {

    private Map<String, String> fields;

    @Before
    public void setUp() {
        fields = new HashMap<>();
        fields.put("id", "HG-1");
        fields.put("modelCode", "D-Alpha");
        fields.put("modelName", "Стриж");
        fields.put("releaseDate", "05.2025");
        fields.put("price", "15000.5");
        fields.put("maxWeight", "120");
        fields.put("manual", "Инструкция");
        fields.put("sailArea", "12.5");
        fields.put("frameMaterial", "Алюминий");
        fields.put("enginePower", "85");
        fields.put("fuelCapacity", "95");
    }

    @Test
    public void shouldCreateHangGliderFromFields() throws Exception {
        FlyingMachine machine = MachineFactory.create("HangGlider", fields);

        assertTrue(machine instanceof HangGlider);
        assertEquals("HG-1", machine.getId());
        assertEquals(15000.5, machine.getPrice(), 1e-9);
        assertEquals(12.5, ((HangGlider) machine).getSailArea(), 1e-9);
    }

    @Test
    public void shouldCreateMotorGliderFromFields() throws Exception {
        FlyingMachine machine = MachineFactory.create("MotorGlider", fields);

        assertTrue(machine instanceof MotorGlider);
        assertEquals(85.0, ((MotorGlider) machine).getEnginePower(), 1e-9);
        assertEquals(95.0, ((MotorGlider) machine).getFuelCapacity(), 1e-9);
    }

    @Test
    public void shouldThrowForUnknownType() {
        assertThrows(IllegalArgumentException.class, () -> MachineFactory.create("Rocket", fields));
    }

    @Test
    public void shouldThrowForBadDate() {
        fields.put("releaseDate", "30.2025");
        assertThrows(IllegalArgumentException.class, () -> MachineFactory.create("HangGlider", fields));
    }
}
