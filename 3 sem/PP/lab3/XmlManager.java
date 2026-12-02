import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.Attributes;
import org.xml.sax.EntityResolver;
import org.xml.sax.ErrorHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.sax.SAXSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class XmlManager {
    private static final String DTD_FILE = "flyingMachines.dtd";
    private static final SimpleDateFormat SDF = new SimpleDateFormat("MM.yyyy");
    private static final String[] FIELD_NAMES = {
            "id", "modelCode", "modelName", "releaseDate", "price", "maxWeight", "manual",
            "sailArea", "frameMaterial", "enginePower", "fuelCapacity"
    };
    private static final EntityResolver IGNORE_EXTERNAL_DTD =
            (publicId, systemId) -> new InputSource(new StringReader(""));

    static {
        SDF.setLenient(false);
    }

    private XmlManager() {
    }

    public static void writeToXml(String filename, EquipmentStorage storage) {
        try {
            Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element root = document.createElement("flyingMachines");
            document.appendChild(root);

            for (FlyingMachine machine : storage.getList()) {
                root.appendChild(toElement(document, machine));
            }

            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");
            transformer.setOutputProperty(OutputKeys.DOCTYPE_SYSTEM, DTD_FILE);
            transformer.transform(new DOMSource(document), new StreamResult(new File(filename)));
            System.out.println("Данные записаны в XML файл " + filename);
        } catch (Exception e) {
            MachineFactory.logError("Ошибка записи XML: " + e.getMessage());
        }
    }

    private static Element toElement(Document document, FlyingMachine machine) {
        Element element = document.createElement("machine");
        element.setAttribute("type", machine instanceof HangGlider ? "HangGlider" : "MotorGlider");
        addElement(document, element, "id", machine.getId());
        addElement(document, element, "modelCode", machine.getModelCode());
        addElement(document, element, "modelName", machine.getModelName());
        addElement(document, element, "releaseDate",
                machine.getReleaseDate() == null ? "" : SDF.format(machine.getReleaseDate()));
        addElement(document, element, "price", String.valueOf(machine.getPrice()));
        addElement(document, element, "maxWeight", String.valueOf(machine.getMaxWeight()));
        addElement(document, element, "manual", machine.getManual());

        if (machine instanceof HangGlider hangGlider) {
            addElement(document, element, "sailArea", String.valueOf(hangGlider.getSailArea()));
            addElement(document, element, "frameMaterial", hangGlider.getFrameMaterial());
        } else if (machine instanceof MotorGlider motorGlider) {
            addElement(document, element, "enginePower", String.valueOf(motorGlider.getEnginePower()));
            addElement(document, element, "fuelCapacity", String.valueOf(motorGlider.getFuelCapacity()));
        }
        return element;
    }

    private static void addElement(Document document, Element parent, String name, String value) {
        Element element = document.createElement(name);
        element.setTextContent(value == null ? "" : value);
        parent.appendChild(element);
    }

    public static void readFromXmlDOM(String filename, EquipmentStorage storage) {
        int count = 0;
        try {
            DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            builder.setEntityResolver(IGNORE_EXTERNAL_DTD);
            NodeList machines = builder.parse(new File(filename)).getElementsByTagName("machine");

            for (int i = 0; i < machines.getLength(); i++) {
                Element element = (Element) machines.item(i);
                if (add(storage, element.getAttribute("type"), fieldsOf(element), i + 1, "DOM")) {
                    count++;
                }
            }
            System.out.println("XML (DOM): прочитано объектов - " + count);
        } catch (Exception e) {
            MachineFactory.logError("Ошибка чтения XML (DOM): " + e.getMessage());
        }
    }

    private static Map<String, String> fieldsOf(Element element) {
        Map<String, String> fields = new HashMap<>();
        for (String name : FIELD_NAMES) {
            NodeList list = element.getElementsByTagName(name);
            fields.put(name, list.getLength() == 0 ? "" : list.item(0).getTextContent().trim());
        }
        return fields;
    }

    private static boolean add(EquipmentStorage storage, String type, Map<String, String> fields,
                               int number, String parser) {
        try {
            storage.add(MachineFactory.create(type, fields));
            return true;
        } catch (Exception e) {
            MachineFactory.logError("Ошибка XML (" + parser + "), элемент " + number + ": " + e.getMessage());
            return false;
        }
    }

    public static void readFromXmlSAX(String filename, EquipmentStorage storage) {
        try (InputStream stream = new FileInputStream(filename)) {
            SaxHandler handler = new SaxHandler(storage);
            XMLReader reader = SAXParserFactory.newInstance().newSAXParser().getXMLReader();
            reader.setEntityResolver(IGNORE_EXTERNAL_DTD);
            reader.setContentHandler(handler);
            reader.parse(new InputSource(stream));
            System.out.println("XML (SAX): прочитано объектов - " + handler.getCount());
        } catch (Exception e) {
            MachineFactory.logError("Ошибка чтения XML (SAX): " + e.getMessage());
        }
    }

    private static class SaxHandler extends DefaultHandler {
        private final EquipmentStorage storage;
        private final Map<String, String> fields = new HashMap<>();
        private final StringBuilder text = new StringBuilder();
        private String type = "";
        private int count = 0;
        private int number = 0;

        SaxHandler(EquipmentStorage storage) {
            this.storage = storage;
        }

        int getCount() {
            return count;
        }

        @Override
        public void startElement(String uri, String localName, String qName, Attributes attributes) {
            text.setLength(0);
            if ("machine".equals(qName)) {
                fields.clear();
                type = attributes.getValue("type");
                number++;
            }
        }

        @Override
        public void characters(char[] ch, int start, int length) {
            text.append(ch, start, length);
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            if ("machine".equals(qName)) {
                if (XmlManager.add(storage, type, fields, number, "SAX")) {
                    count++;
                }
            } else if (!"flyingMachines".equals(qName)) {
                fields.put(qName, text.toString().trim());
            }
        }
    }

    public static void readFromXmlStAX(String filename, EquipmentStorage storage) {
        int count = 0;
        int number = 0;
        XMLInputFactory factory = XMLInputFactory.newInstance();
        factory.setProperty(XMLInputFactory.IS_COALESCING, true);

        try (InputStream stream = new FileInputStream(filename)) {
            XMLStreamReader reader = factory.createXMLStreamReader(stream);
            Map<String, String> fields = new HashMap<>();
            StringBuilder text = new StringBuilder();
            String type = "";

            while (reader.hasNext()) {
                int event = reader.next();

                if (event == XMLStreamConstants.START_ELEMENT) {
                    text.setLength(0);
                    if ("machine".equals(reader.getLocalName())) {
                        fields.clear();
                        type = reader.getAttributeValue(null, "type");
                        number++;
                    }
                } else if (event == XMLStreamConstants.CHARACTERS) {
                    text.append(reader.getText());
                } else if (event == XMLStreamConstants.END_ELEMENT) {
                    String name = reader.getLocalName();
                    if ("machine".equals(name)) {
                        if (add(storage, type, fields, number, "StAX")) {
                            count++;
                        }
                    } else if (!"flyingMachines".equals(name)) {
                        fields.put(name, text.toString().trim());
                    }
                    text.setLength(0);
                }
            }
            System.out.println("XML (StAX): прочитано объектов - " + count);
        } catch (Exception e) {
            MachineFactory.logError("Ошибка чтения XML (StAX): " + e.getMessage());
        }
    }

    public static boolean validateXsd(String xmlFilename, String xsdFilename) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        try (InputStream stream = new FileInputStream(xmlFilename)) {
            SchemaFactory schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            Validator validator = schemaFactory.newSchema(new File(xsdFilename)).newValidator();
            validator.setErrorHandler(createErrorHandler(errors, warnings));
            validator.validate(new SAXSource(createXmlReader(), new InputSource(stream)));
        } catch (Exception e) {
            errors.add(e.getMessage());
        }
        return printValidationResult("XSD", xmlFilename, xsdFilename, errors, warnings);
    }

    private static XMLReader createXmlReader() throws ParserConfigurationException, SAXException {
        SAXParserFactory factory = SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        XMLReader reader = factory.newSAXParser().getXMLReader();
        reader.setEntityResolver(IGNORE_EXTERNAL_DTD);
        return reader;
    }

    public static boolean validateDtd(String xmlFilename, String dtdFilename) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setValidating(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setEntityResolver((publicId, systemId) -> new InputSource(new StringReader(
                    Files.readString(Paths.get(dtdFilename), StandardCharsets.UTF_8))));
            builder.setErrorHandler(createErrorHandler(errors, warnings));
            builder.parse(new File(xmlFilename));
        } catch (Exception e) {
            errors.add(e.getMessage());
        }
        return printValidationResult("DTD", xmlFilename, dtdFilename, errors, warnings);
    }

    private static ErrorHandler createErrorHandler(final List<String> errors, final List<String> warnings) {
        return new ErrorHandler() {
            @Override
            public void warning(SAXParseException e) {
                warnings.add("строка " + e.getLineNumber() + ": " + e.getMessage());
            }

            @Override
            public void error(SAXParseException e) {
                errors.add("строка " + e.getLineNumber() + ": " + e.getMessage());
            }

            @Override
            public void fatalError(SAXParseException e) throws SAXException {
                errors.add("строка " + e.getLineNumber() + ": " + e.getMessage());
                throw e;
            }
        };
    }

    private static boolean printValidationResult(String kind, String xmlFilename, String rulesFilename,
                                                 List<String> errors, List<String> warnings) {
        for (String warning : warnings) {
            System.out.println("Предупреждение " + kind + ": " + warning);
        }

        if (!errors.isEmpty()) {
            System.out.println("XML файл " + xmlFilename + " НЕ соответствует " + kind + ":");
            for (String error : errors) {
                System.out.println("  " + error);
            }
            return false;
        }

        System.out.println("XML файл " + xmlFilename + " соответствует " + kind
                + " (" + rulesFilename + ")");
        return true;
    }
}
