import org.junit.Test;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class BuilderTest {

    private static final Date DATE = new Date(1_700_000_000_000L);

    @Test
    public void shouldBuildHangGlider() {
        FlyingMachine machine = new HangGliderBuilder()
                .id("HG-1")
                .modelCode("D-A")
                .modelName("Стриж")
                .releaseDate(DATE)
                .price(1500)
                .maxWeight(110)
                .manual("Инструкция")
                .sailArea(14.5)
                .frameMaterial("Карбон")
                .build();

        assertTrue(machine instanceof HangGlider);
        assertEquals("HG-1", machine.getId());
        assertEquals(14.5, ((HangGlider) machine).getSailArea(), 1e-9);
        assertEquals("Карбон", ((HangGlider) machine).getFrameMaterial());
    }

    @Test
    public void shouldBuildMotorGlider() {
        FlyingMachine machine = new MotorGliderBuilder()
                .id("MG-1")
                .modelCode("M-D")
                .modelName("Сокол")
                .releaseDate(DATE)
                .price(5000)
                .maxWeight(200)
                .manual("")
                .enginePower(85)
                .fuelCapacity(95)
                .build();

        assertTrue(machine instanceof MotorGlider);
        assertEquals(85.0, ((MotorGlider) machine).getEnginePower(), 1e-9);
        assertEquals(95.0, ((MotorGlider) machine).getFuelCapacity(), 1e-9);
    }

    @Test
    public void shouldBuildThroughMachineFactory() throws Exception {
        Map<String, String> fields = new HashMap<>();
        fields.put("id", "HG-2");
        fields.put("modelCode", "D-B");
        fields.put("modelName", "Буревестник");
        fields.put("releaseDate", "05.2024");
        fields.put("price", "1000");
        fields.put("maxWeight", "100");
        fields.put("manual", "");
        fields.put("sailArea", "10");
        fields.put("frameMaterial", "Сталь");

        FlyingMachine machine = MachineFactory.create("HangGlider", fields);

        assertTrue(machine instanceof HangGlider);
        assertEquals("HG-2", machine.getId());
    }
}
