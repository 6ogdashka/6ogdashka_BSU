import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class JsonManagerTest {

    private static final Date DATE = new Date(1_700_000_000_000L);

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private EquipmentStorage storage;

    @Before
    public void setUp() {
        storage = new EquipmentStorage();
        storage.add(new HangGlider("HG-1", "D-Alpha", "Стриж", DATE, 1500, 110, "Каталог \"2024\"", 14.5, "Карбон"));
        storage.add(new MotorGlider("MG-1", "M-Delta", "Сокол", DATE, 5000, 200, "", 85, 95));
    }

    @Test
    public void shouldWriteMachinesToJson() throws Exception {
        File file = temp.newFile("machines.json");
        JsonManager.writeToJson(file.getPath(), storage);

        String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("\"flyingMachines\""));
        assertTrue(content.contains("\"HangGlider\""));
        assertTrue(content.contains("\"HG-1\""));
    }

    @Test
    public void shouldWriteEmptyArrayForEmptyStorage() throws Exception {
        File file = temp.newFile("machines.json");
        JsonManager.writeToJson(file.getPath(), new EquipmentStorage());

        String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("[]"));
    }

    @Test
    public void shouldReadMachinesFromJson() throws Exception {
        File file = temp.newFile("machines.json");
        JsonManager.writeToJson(file.getPath(), storage);

        EquipmentStorage loaded = new EquipmentStorage();
        JsonManager.readFromJson(file.getPath(), loaded);

        assertEquals(2, loaded.getList().size());
        assertEquals("HG-1", loaded.getList().get(0).getId());
        assertEquals("Каталог \"2024\"", loaded.getList().get(0).getManual());
        assertTrue(loaded.getMap().containsKey("MG-1"));
    }

    @Test
    public void shouldSkipBrokenObjectsButKeepValidOnes() throws Exception {
        File file = temp.newFile("machines.json");
        Files.writeString(file.toPath(), """
                {"flyingMachines": [
                  {"type": "HangGlider", "id": "HG-1", "modelCode": "D-A", "modelName": "Плохой",
                   "releaseDate": "30.2025", "price": 1, "maxWeight": 1, "manual": "",
                   "sailArea": 1, "frameMaterial": "Сталь"},
                  {"type": "MotorGlider", "id": "MG-1", "modelCode": "M-D", "modelName": "Хороший",
                   "releaseDate": "05.2024", "price": 5000, "maxWeight": 200, "manual": "",
                   "enginePower": 85, "fuelCapacity": 95}
                ]}
                """, StandardCharsets.UTF_8);

        EquipmentStorage loaded = new EquipmentStorage();
        JsonManager.readFromJson(file.getPath(), loaded);

        assertEquals(1, loaded.getList().size());
        assertEquals("MG-1", loaded.getList().get(0).getId());
    }
}
