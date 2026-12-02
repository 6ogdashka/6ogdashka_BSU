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
        fields.put("id", "ID-1");
        fields.put("modelCode", "HG-100");
        fields.put("modelName", "Атлас");
        fields.put("releaseDate", "05.2025");
        fields.put("price", "15000.5");
        fields.put("maxWeight", "120");
        fields.put("manual", "Инструкция");
        fields.put("sailArea", "12.5");
        fields.put("frameMaterial", "Алюминий");
    }

    @Test
    public void shouldCreateHangGliderFromFields() throws Exception {
        FlyingMachine machine = MachineFactory.create("HangGlider", fields);

        assertTrue("ожидался HangGlider, получено: " + machine.getClass().getSimpleName(),
                machine instanceof HangGlider);
        assertEquals("ID-1", machine.getId());
        assertEquals("Атлас", machine.getModelName());
        assertEquals(15000.5, machine.getPrice(), 1e-9);
        assertEquals(12.5, ((HangGlider) machine).getSailArea(), 1e-9);
        assertEquals("Алюминий", ((HangGlider) machine).getFrameMaterial());
    }

    @Test
    public void shouldCreateMotorGliderFromFields() throws Exception {
        fields.put("enginePower", "40");
        fields.put("fuelCapacity", "15.5");

        FlyingMachine machine = MachineFactory.create("MotorGlider", fields);

        assertTrue("ожидался MotorGlider, получено: " + machine.getClass().getSimpleName(),
                machine instanceof MotorGlider);
        assertEquals(40.0, ((MotorGlider) machine).getEnginePower(), 1e-9);
        assertEquals(15.5, ((MotorGlider) machine).getFuelCapacity(), 1e-9);
    }

    @Test
    public void shouldAcceptCommaAsDecimalSeparator() throws Exception {

        fields.put("price", "15000,75");

        FlyingMachine machine = MachineFactory.create("HangGlider", fields);

        assertEquals(15000.75, machine.getPrice(), 1e-9);
    }

    @Test
    public void shouldUseEmptyManualWhenItIsNotSpecified() throws Exception {
        fields.remove("manual");

        FlyingMachine machine = MachineFactory.create("HangGlider", fields);

        assertEquals("", machine.getManual());
    }

    @Test
    public void shouldRejectUnknownType() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> MachineFactory.create("Airship", fields));

        assertTrue("сообщение должно называть неизвестный тип, получено: " + exception.getMessage(),
                exception.getMessage().contains("Airship"));
    }

    @Test
    public void shouldRejectBrokenReleaseDate() {

        fields.put("releaseDate", "13.2024");

        assertThrows(IllegalArgumentException.class, () -> MachineFactory.create("HangGlider", fields));
    }

    @Test
    public void shouldRejectMissingRequiredField() {
        fields.remove("modelName");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> MachineFactory.create("HangGlider", fields));

        assertTrue("сообщение должно называть пустое поле, получено: " + exception.getMessage(),
                exception.getMessage().contains("modelName"));
    }

    @Test
    public void shouldRejectBrokenNumber() {
        fields.put("price", "дорого");

        assertThrows(NumberFormatException.class, () -> MachineFactory.create("HangGlider", fields));
    }
}
