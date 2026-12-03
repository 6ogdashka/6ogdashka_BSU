import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class XmlManagerTest {

    private static final Date DATE = new Date(1_700_000_000_000L);

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private EquipmentStorage storage;

    @Before
    public void setUp() {
        storage = new EquipmentStorage();
        storage.add(new HangGlider("HG-1", "D-Alpha", "Стриж", DATE, 1500, 110, "", 14.5, "Карбон"));
        storage.add(new MotorGlider("MG-1", "M-Delta", "Сокол", DATE, 5000, 200, "", 85, 95));
    }

    private File validXml() throws Exception {
        File file = temp.newFile("machines.xml");
        XmlManager.writeToXml(file.getPath(), storage);
        return file;
    }

    private File xmlWithBadDate() throws Exception {
        File file = temp.newFile("bad-date.xml");
        Files.writeString(file.toPath(), """
                <?xml version="1.0" encoding="UTF-8"?>
                <flyingMachines>
                  <machine type="HangGlider">
                    <id>HG-1</id><modelCode>D-A</modelCode><modelName>Плохой</modelName>
                    <releaseDate>30.2025</releaseDate><price>1</price><maxWeight>1</maxWeight>
                    <manual/><sailArea>1</sailArea><frameMaterial>Сталь</frameMaterial>
                  </machine>
                  <machine type="MotorGlider">
                    <id>MG-1</id><modelCode>M-D</modelCode><modelName>Хороший</modelName>
                    <releaseDate>05.2024</releaseDate><price>5000</price><maxWeight>200</maxWeight>
                    <manual/><enginePower>85</enginePower><fuelCapacity>95</fuelCapacity>
                  </machine>
                </flyingMachines>
                """, StandardCharsets.UTF_8);
        return file;
    }

    private File xmlWithWrongElementOrder() throws Exception {
        File file = temp.newFile("wrong-order.xml");
        Files.writeString(file.toPath(), """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE flyingMachines SYSTEM "flyingMachines.dtd">
                <flyingMachines>
                  <machine type="HangGlider">
                    <id>HG-1</id><price>1500</price><modelCode>D-A</modelCode>
                    <modelName>Стриж</modelName><releaseDate>05.2024</releaseDate>
                    <maxWeight>110</maxWeight><manual/>
                    <sailArea>14.5</sailArea><frameMaterial>Карбон</frameMaterial>
                  </machine>
                </flyingMachines>
                """, StandardCharsets.UTF_8);
        return file;
    }

    @Test
    public void shouldWriteXmlWithDoctypeAndMachines() throws Exception {
        String content = Files.readString(validXml().toPath(), StandardCharsets.UTF_8);

        assertTrue(content.contains("<!DOCTYPE flyingMachines SYSTEM \"flyingMachines.dtd\">"));
        assertTrue(content.contains("<machine type=\"HangGlider\">"));
        assertTrue(content.contains("<id>MG-1</id>"));
    }

    @Test
    public void shouldWriteEmptyRootForEmptyStorage() throws Exception {
        File file = temp.newFile("empty.xml");
        XmlManager.writeToXml(file.getPath(), new EquipmentStorage());

        String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("<flyingMachines"));
        assertFalse(content.contains("<machine"));
    }

    @Test
    public void shouldReadValidXmlWithDom() throws Exception {
        EquipmentStorage loaded = new EquipmentStorage();
        XmlManager.readFromXmlDOM(validXml().getPath(), loaded);

        assertEquals(2, loaded.getList().size());
        assertTrue(loaded.getList().get(0) instanceof HangGlider);
        assertEquals("MG-1", loaded.getList().get(1).getId());
    }

    @Test
    public void shouldSkipBadDateWithDom() throws Exception {
        EquipmentStorage loaded = new EquipmentStorage();
        XmlManager.readFromXmlDOM(xmlWithBadDate().getPath(), loaded);

        assertEquals(1, loaded.getList().size());
        assertEquals("MG-1", loaded.getList().get(0).getId());
    }

    @Test
    public void shouldReadValidXmlWithSax() throws Exception {
        EquipmentStorage loaded = new EquipmentStorage();
        XmlManager.readFromXmlSAX(validXml().getPath(), loaded);

        assertEquals(2, loaded.getList().size());
        assertTrue(loaded.getList().get(0) instanceof HangGlider);
        assertEquals("MG-1", loaded.getList().get(1).getId());
    }

    @Test
    public void shouldSkipBadDateWithSax() throws Exception {
        EquipmentStorage loaded = new EquipmentStorage();
        XmlManager.readFromXmlSAX(xmlWithBadDate().getPath(), loaded);

        assertEquals(1, loaded.getList().size());
        assertEquals("MG-1", loaded.getList().get(0).getId());
    }

    @Test
    public void shouldReadValidXmlWithStax() throws Exception {
        EquipmentStorage loaded = new EquipmentStorage();
        XmlManager.readFromXmlStAX(validXml().getPath(), loaded);

        assertEquals(2, loaded.getList().size());
        assertTrue(loaded.getList().get(0) instanceof HangGlider);
        assertEquals("MG-1", loaded.getList().get(1).getId());
    }

    @Test
    public void shouldSkipBadDateWithStax() throws Exception {
        EquipmentStorage loaded = new EquipmentStorage();
        XmlManager.readFromXmlStAX(xmlWithBadDate().getPath(), loaded);

        assertEquals(1, loaded.getList().size());
        assertEquals("MG-1", loaded.getList().get(0).getId());
    }

    @Test
    public void shouldPassXsdForValidXml() throws Exception {
        assertTrue(XmlManager.validateXsd(validXml().getPath(), "flyingMachines.xsd"));
    }

    @Test
    public void shouldFailXsdForWrongElementOrder() throws Exception {
        assertFalse(XmlManager.validateXsd(xmlWithWrongElementOrder().getPath(), "flyingMachines.xsd"));
    }

    @Test
    public void shouldPassDtdForValidXml() throws Exception {
        assertTrue(XmlManager.validateDtd(validXml().getPath(), "flyingMachines.dtd"));
    }

    @Test
    public void shouldFailDtdForWrongElementOrder() throws Exception {
        assertFalse(XmlManager.validateDtd(xmlWithWrongElementOrder().getPath(), "flyingMachines.dtd"));
    }
}
