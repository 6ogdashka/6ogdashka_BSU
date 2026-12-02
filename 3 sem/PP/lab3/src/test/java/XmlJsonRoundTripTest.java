import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Date;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class XmlJsonRoundTripTest {

    private static final Date RELEASE_DATE = new Date(1_700_000_000_000L);

    private static final File XSD_FILE = new File("flyingMachines.xsd");
    private static final File DTD_FILE = new File("flyingMachines.dtd");

    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    private EquipmentStorage source;

    @Before
    public void setUp() {
        source = new EquipmentStorage();
        source.add(new HangGlider("ID-1", "HG-1", "Атлас", RELEASE_DATE,
                1000.0, 100.0, "Инструкция 1", 10.5, "Алюминий"));
        source.add(new MotorGlider("ID-2", "MG-1", "Сокол", RELEASE_DATE,
                5000.0, 200.0, "Инструкция 2", 40.0, 15.5));
    }

    @Test
    public void shouldWriteAndReadXmlWithDom() throws Exception {
        File xml = temporaryFolder.newFile("machines-dom.xml");

        XmlManager.writeToXml(xml.getPath(), source);

        EquipmentStorage restored = new EquipmentStorage();
        XmlManager.readFromXmlDOM(xml.getPath(), restored);

        assertSameMachines(restored);
    }

    @Test
    public void shouldWriteAndReadXmlWithSax() throws Exception {
        File xml = temporaryFolder.newFile("machines-sax.xml");

        XmlManager.writeToXml(xml.getPath(), source);

        EquipmentStorage restored = new EquipmentStorage();
        XmlManager.readFromXmlSAX(xml.getPath(), restored);

        assertSameMachines(restored);
    }

    @Test
    public void shouldWriteAndReadXmlWithStax() throws Exception {
        File xml = temporaryFolder.newFile("machines-stax.xml");

        XmlManager.writeToXml(xml.getPath(), source);

        EquipmentStorage restored = new EquipmentStorage();
        XmlManager.readFromXmlStAX(xml.getPath(), restored);

        assertSameMachines(restored);
    }

    @Test
    public void shouldCreateXmlWithDoctypeForDtdValidation() throws Exception {
        File xml = temporaryFolder.newFile("machines-doctype.xml");

        XmlManager.writeToXml(xml.getPath(), source);

        String content = Files.readString(xml.toPath());
        assertTrue("в файле должен быть DOCTYPE со ссылкой на DTD, получено: " + content,
                content.contains("<!DOCTYPE flyingMachines SYSTEM \"flyingMachines.dtd\">"));
    }

    @Test
    public void shouldPassXsdValidation() throws Exception {
        File xml = temporaryFolder.newFile("machines-xsd.xml");
        XmlManager.writeToXml(xml.getPath(), source);

        assertTrue("файл, созданный программой, должен соответствовать XSD-схеме",
                XmlManager.validateXsd(xml.getPath(), XSD_FILE.getPath()));
    }

    @Test
    public void shouldPassDtdValidation() throws Exception {
        File xml = temporaryFolder.newFile("machines-dtd.xml");
        XmlManager.writeToXml(xml.getPath(), source);

        assertTrue("файл, созданный программой, должен соответствовать DTD",
                XmlManager.validateDtd(xml.getPath(), DTD_FILE.getPath()));
    }

    @Test
    public void shouldFailXsdValidationForBrokenXml() throws Exception {
        File xml = temporaryFolder.newFile("machines-broken.xml");
        Files.writeString(xml.toPath(),
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                        + "<flyingMachines><machine type=\"HangGlider\">"
                        + "<id>ID-1</id><price>не число</price>"
                        + "</machine></flyingMachines>");

        assertFalse("XML с неверными данными не должен проходить проверку по XSD",
                XmlManager.validateXsd(xml.getPath(), XSD_FILE.getPath()));
    }

    @Test
    public void shouldWriteAndReadJson() throws Exception {
        File json = temporaryFolder.newFile("machines.json");

        JsonManager.writeToJson(json.getPath(), source);

        EquipmentStorage restored = new EquipmentStorage();
        JsonManager.readFromJson(json.getPath(), restored);

        assertSameMachines(restored);
    }

    @Test
    public void shouldWriteJsonInUtf8() throws Exception {
        File json = temporaryFolder.newFile("machines-utf8.json");

        JsonManager.writeToJson(json.getPath(), source);

        String content = Files.readString(json.toPath(), StandardCharsets.UTF_8);
        assertTrue("название модели должно быть в UTF-8, получено: " + content,
                content.contains("\"modelName\": \"Атлас\""));
    }

    private void assertSameMachines(EquipmentStorage restored) {
        List<FlyingMachine> expected = source.getList();
        List<FlyingMachine> actual = restored.getList();

        assertEquals("количество прочитанных объектов", expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals("объект №" + (i + 1), expected.get(i).toString(), actual.get(i).toString());
            assertEquals("объект №" + (i + 1) + " должен быть того же класса",
                    expected.get(i).getClass(), actual.get(i).getClass());
        }
    }
}
