import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

public class MachineFactory {
    private static final String LOG_FILE = "error.log";
    private static final String DATE_REGEX = "(0[1-9]|1[0-2])\\.\\d{4}";
    private static final SimpleDateFormat SDF = new SimpleDateFormat("MM.yyyy");

    static {
        SDF.setLenient(false);
    }

    private MachineFactory() {
    }

    public static FlyingMachine create(String type, Map<String, String> fields) throws Exception {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Не указан тип объекта");
        }

        String id = required(fields, "id");
        String modelCode = required(fields, "modelCode");
        String modelName = required(fields, "modelName");
        Date releaseDate = date(required(fields, "releaseDate"));
        double price = number(fields, "price");
        double maxWeight = number(fields, "maxWeight");
        String manual = fields.get("manual") == null ? "" : fields.get("manual");

        switch (type.trim()) {
            case "HangGlider":
                return new HangGliderBuilder()
                        .id(id)
                        .modelCode(modelCode)
                        .modelName(modelName)
                        .releaseDate(releaseDate)
                        .price(price)
                        .maxWeight(maxWeight)
                        .manual(manual)
                        .sailArea(number(fields, "sailArea"))
                        .frameMaterial(required(fields, "frameMaterial"))
                        .build();
            case "MotorGlider":
                return new MotorGliderBuilder()
                        .id(id)
                        .modelCode(modelCode)
                        .modelName(modelName)
                        .releaseDate(releaseDate)
                        .price(price)
                        .maxWeight(maxWeight)
                        .manual(manual)
                        .enginePower(number(fields, "enginePower"))
                        .fuelCapacity(number(fields, "fuelCapacity"))
                        .build();
            default:
                throw new IllegalArgumentException("Неизвестный тип объекта: " + type);
        }
    }

    private static String required(Map<String, String> fields, String key) {
        String value = fields.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Пустое поле: " + key);
        }
        return value.trim();
    }

    private static Date date(String value) throws Exception {
        if (!value.matches(DATE_REGEX)) {
            throw new IllegalArgumentException("Неверный формат месяца/года: " + value);
        }
        return SDF.parse(value);
    }

    private static double number(Map<String, String> fields, String key) {
        String value = required(fields, key).replace(',', '.');
        double number = Double.parseDouble(value);
        if (!Double.isFinite(number)) {
            throw new IllegalArgumentException("Неверное число: " + value);
        }
        return number;
    }

    public static void logError(String message) {
        System.out.println(message);
        try (PrintWriter log = new PrintWriter(new FileWriter(LOG_FILE, true))) {
            log.println(new Date() + " - " + message);
        } catch (IOException e) {
            System.out.println("Ошибка записи в лог: " + e.getMessage());
        }
    }
}
