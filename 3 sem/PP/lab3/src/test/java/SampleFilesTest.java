import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.Timeout;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class SampleFilesTest {

    private static final int SAMPLE_SIZE = 6;

    @Rule
    public final Timeout timeout = Timeout.seconds(5);

    private static final File XML_SAMPLE = new File("flyingMachines.xml");
    private static final File JSON_SAMPLE = new File("flyingMachines.json");
    private static final File BROKEN_XML = new File("flyingMachines_bad.xml");
    private static final File XSD_FILE = new File("flyingMachines.xsd");
    private static final File DTD_FILE = new File("flyingMachines.dtd");

    private static final double EPS = 1e-9;

    @Test
    public void shouldReadSampleXmlWithDom() {
        assertSampleContent(readXmlSample("DOM"), "DOM");
    }

    @Test
    public void shouldReadSampleXmlWithSax() {
        assertSampleContent(readXmlSample("SAX"), "SAX");
    }

    @Test
    public void shouldReadSampleXmlWithStax() {
        assertSampleContent(readXmlSample("StAX"), "StAX");
    }

    @Test
    public void shouldReadSampleJson() {
        assertTrue("нет файла-образца " + JSON_SAMPLE.getAbsolutePath(), JSON_SAMPLE.isFile());

        EquipmentStorage storage = new EquipmentStorage();
        JsonManager.readFromJson(JSON_SAMPLE.getPath(), storage);

        assertSampleContent(storage, "JSON");
    }

    @Test
    public void shouldKeepQuotesAndAmpersandFromXml() {
        List<FlyingMachine> machines = readXmlSample("DOM").getList();

        assertEquals("кавычки из &quot;...&quot; должны вернуться как обычные символы",
                "Каталог \"2024\"", machines.get(2).getManual());
        assertEquals("сущность &amp; должна превратиться в символ &",
                "Комплект: шлем & крепления", machines.get(4).getManual());
        assertEquals("пустой тег <manual/> читается как пустая строка",
                "", machines.get(0).getManual());
    }

    @Test
    public void shouldKeepQuotesAndAmpersandFromJson() {
        EquipmentStorage storage = new EquipmentStorage();
        JsonManager.readFromJson(JSON_SAMPLE.getPath(), storage);
        List<FlyingMachine> machines = storage.getList();

        assertEquals("экранированные кавычки в JSON должны читаться как обычные",
                "Каталог \"2024\"", machines.get(2).getManual());
        assertEquals("символ & в JSON не экранируется и должен сохраниться",
                "Комплект: шлем & крепления", machines.get(4).getManual());
        assertEquals("пустая строка manual", "", machines.get(0).getManual());
    }

    @Test
    public void shouldPassValidationForSampleXml() {
        assertTrue("нет схемы " + XSD_FILE.getAbsolutePath(), XSD_FILE.isFile());
        assertTrue("нет DTD " + DTD_FILE.getAbsolutePath(), DTD_FILE.isFile());

        assertTrue("корректный образец должен проходить проверку по XSD",
                XmlManager.validateXsd(XML_SAMPLE.getPath(), XSD_FILE.getPath()));
        assertTrue("корректный образец должен проходить проверку по DTD",
                XmlManager.validateDtd(XML_SAMPLE.getPath(), DTD_FILE.getPath()));
    }

    @Test
    public void shouldFailValidationForBrokenXml() {
        assertTrue("нет файла " + BROKEN_XML.getAbsolutePath(), BROKEN_XML.isFile());

        assertFalse("файл с нарушенным порядком элементов не должен проходить XSD",
                XmlManager.validateXsd(BROKEN_XML.getPath(), XSD_FILE.getPath()));
        assertFalse("файл с нарушенным порядком элементов не должен проходить DTD",
                XmlManager.validateDtd(BROKEN_XML.getPath(), DTD_FILE.getPath()));
    }

    @Test
    public void shouldSkipBrokenMachinesButKeepValidOnes() {
        assertTrue("нет файла " + BROKEN_XML.getAbsolutePath(), BROKEN_XML.isFile());

        EquipmentStorage storage = new EquipmentStorage();
        XmlManager.readFromXmlDOM(BROKEN_XML.getPath(), storage);

        List<String> ids = idsOf(storage);
        assertEquals("должны прочитаться только две корректные записи",
                Arrays.asList("HG-777", "MG-779"), ids);
    }

    private EquipmentStorage readXmlSample(String mode) {
        assertTrue("нет файла-образца " + XML_SAMPLE.getAbsolutePath(), XML_SAMPLE.isFile());

        EquipmentStorage storage = new EquipmentStorage();
        if ("DOM".equals(mode)) {
            XmlManager.readFromXmlDOM(XML_SAMPLE.getPath(), storage);
        } else if ("SAX".equals(mode)) {
            XmlManager.readFromXmlSAX(XML_SAMPLE.getPath(), storage);
        } else if ("StAX".equals(mode)) {
            XmlManager.readFromXmlStAX(XML_SAMPLE.getPath(), storage);
        } else {
            throw new IllegalArgumentException("Неизвестный способ чтения: " + mode);
        }
        return storage;
    }

    private void assertSampleContent(EquipmentStorage storage, String mode) {
        List<FlyingMachine> machines = storage.getList();

        assertEquals(mode + ": количество прочитанных объектов", SAMPLE_SIZE, machines.size());

        FlyingMachine first = machines.get(0);
        assertTrue(mode + ": первый объект должен быть дельтапланом", first instanceof HangGlider);
        assertEquals(mode + ": id первого объекта", "HG-001", first.getId());
        assertEquals(mode + ": modelCode первого объекта", "D-Alpha", first.getModelCode());
        assertEquals(mode + ": modelName первого объекта", "SwiftStream", first.getModelName());
        assertEquals(mode + ": цена первого объекта", 1250.0, first.getPrice(), EPS);
        assertEquals(mode + ": максимальный вес первого объекта", 110.0, first.getMaxWeight(), EPS);
        assertEquals(mode + ": площадь крыла первого объекта",
                14.5, ((HangGlider) first).getSailArea(), EPS);
        assertEquals(mode + ": материал рамы первого объекта",
                "Carbon", ((HangGlider) first).getFrameMaterial());

        FlyingMachine last = machines.get(SAMPLE_SIZE - 1);
        assertTrue(mode + ": последний объект должен быть мотодельтапланом",
                last instanceof MotorGlider);
        assertEquals(mode + ": id последнего объекта", "MG-012", last.getId());
        assertEquals(mode + ": мощность двигателя последнего объекта",
                85.0, ((MotorGlider) last).getEnginePower(), EPS);
        assertEquals(mode + ": объём бака последнего объекта",
                95.0, ((MotorGlider) last).getFuelCapacity(), EPS);
    }

    private List<String> idsOf(EquipmentStorage storage) {
        List<String> ids = new ArrayList<>();
        for (FlyingMachine machine : storage.getList()) {
            assertNotNull("у прочитанного объекта должен быть id", machine.getId());
            ids.add(machine.getId());
        }
        return ids;
    }
}
