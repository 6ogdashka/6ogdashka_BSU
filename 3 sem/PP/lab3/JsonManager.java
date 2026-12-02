import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JsonManager {
    private static final String ROOT_ELEMENT = "flyingMachines";
    private static final String[] FIELD_NAMES = {
            "id", "modelCode", "modelName", "releaseDate", "price", "maxWeight", "manual",
            "sailArea", "frameMaterial", "enginePower", "fuelCapacity"
    };
    private static final SimpleDateFormat SDF = new SimpleDateFormat("MM.yyyy");
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    static {
        SDF.setLenient(false);
    }

    private JsonManager() {
    }

    public static void writeToJson(String filename, EquipmentStorage storage) {
        JsonArray machines = new JsonArray();
        for (FlyingMachine machine : storage.getList()) {
            machines.add(toJsonObject(machine));
        }

        JsonObject root = new JsonObject();
        root.add(ROOT_ELEMENT, machines);

        try (Writer writer = Files.newBufferedWriter(Paths.get(filename), StandardCharsets.UTF_8)) {
            GSON.toJson(root, writer);
            writer.write(System.lineSeparator());
            System.out.println("Данные записаны в JSON файл " + filename);
        } catch (IOException e) {
            MachineFactory.logError("Ошибка записи JSON: " + e.getMessage());
        }
    }

    private static JsonObject toJsonObject(FlyingMachine machine) {
        JsonObject object = new JsonObject();
        object.addProperty("type", machine instanceof HangGlider ? "HangGlider" : "MotorGlider");
        object.addProperty("id", machine.getId());
        object.addProperty("modelCode", machine.getModelCode());
        object.addProperty("modelName", machine.getModelName());
        object.addProperty("releaseDate",
                machine.getReleaseDate() == null ? "" : SDF.format(machine.getReleaseDate()));
        object.addProperty("price", machine.getPrice());
        object.addProperty("maxWeight", machine.getMaxWeight());
        object.addProperty("manual", machine.getManual());

        if (machine instanceof HangGlider hangGlider) {
            object.addProperty("sailArea", hangGlider.getSailArea());
            object.addProperty("frameMaterial", hangGlider.getFrameMaterial());
        } else if (machine instanceof MotorGlider motorGlider) {
            object.addProperty("enginePower", motorGlider.getEnginePower());
            object.addProperty("fuelCapacity", motorGlider.getFuelCapacity());
        }
        return object;
    }

    public static void readFromJson(String filename, EquipmentStorage storage) {
        int count = 0;
        try (Reader reader = Files.newBufferedReader(Paths.get(filename), StandardCharsets.UTF_8)) {
            List<JsonObject> machines = objects(JsonParser.parseReader(reader));

            for (int i = 0; i < machines.size(); i++) {
                try {
                    storage.add(MachineFactory.create(text(machines.get(i), "type"), fields(machines.get(i))));
                    count++;
                } catch (Exception e) {
                    MachineFactory.logError("Ошибка JSON, объект " + (i + 1) + ": " + e.getMessage());
                }
            }
            System.out.println("JSON: прочитано объектов - " + count);
        } catch (IOException e) {
            MachineFactory.logError("Ошибка чтения JSON: " + e.getMessage());
        } catch (RuntimeException e) {
            MachineFactory.logError("Ошибка разбора JSON: " + e.getMessage());
        }
    }

    private static List<JsonObject> objects(JsonElement root) {
        List<JsonObject> result = new ArrayList<>();
        JsonArray array = null;

        if (root != null && root.isJsonArray()) {
            array = root.getAsJsonArray();
        } else if (root != null && root.isJsonObject()) {
            JsonObject object = root.getAsJsonObject();
            JsonElement element = object.get(ROOT_ELEMENT);
            if (element != null && element.isJsonArray()) {
                array = element.getAsJsonArray();
            } else if (object.has("type")) {
                result.add(object);
            }
        }

        if (array != null) {
            for (JsonElement element : array) {
                if (element.isJsonObject()) {
                    result.add(element.getAsJsonObject());
                }
            }
        }
        return result;
    }

    private static Map<String, String> fields(JsonObject object) {
        Map<String, String> fields = new HashMap<>();
        for (String name : FIELD_NAMES) {
            fields.put(name, text(object, name));
        }
        return fields;
    }

    private static String text(JsonObject object, String name) {
        JsonElement element = object.get(name);
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            return "";
        }
        return element.getAsString();
    }
}
