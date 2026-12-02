import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class FileManager {
    private static final String HEADER =
            "Type;ID;ModelCode;ModelName;ReleaseDate;Price;MaxWeight;Manual;Specific1;Specific2";
    private static final String[] FIELD_NAMES = {
            "id", "modelCode", "modelName", "releaseDate", "price", "maxWeight", "manual"
    };

    private FileManager() {
    }

    public static void readFromFile(String filename, EquipmentStorage storage) {
        try (BufferedReader reader = new BufferedReader(
                new FileReader(filename, StandardCharsets.UTF_8))) {
            readFromReader(reader, storage);
        } catch (IOException e) {
            MachineFactory.logError("Ошибка чтения файла: " + e.getMessage());
        }
    }

    public static void readFromArchive(Scanner scanner, String archiveFilename,
                                       EquipmentStorage storage, boolean useJar) {
        readFromArchive(scanner, archiveFilename, storage, useJar, null);
    }

    public static void readFromArchive(Scanner scanner, String archiveFilename,
                                       EquipmentStorage storage, boolean useJar, String adminPassword) {
        String password = CryptoArchiveManager.promptAndVerifyPassword(
                scanner, archiveFilename, true, adminPassword);
        if (password == null) {
            return;
        }
        try {
            byte[] plainData = CryptoArchiveManager.readArchive(archiveFilename, useJar);
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new ByteArrayInputStream(plainData), StandardCharsets.UTF_8))) {
                readFromReader(reader, storage);
            }
            System.out.println("Архив " + archiveFilename + " успешно прочитан и загружен.");
        } catch (Exception e) {
            MachineFactory.logError("Ошибка чтения архива " + archiveFilename + ": " + e.getMessage());
        }
    }

    private static void readFromReader(BufferedReader reader, EquipmentStorage storage) throws IOException {
        String line = reader.readLine();
        int number = 1;

        while ((line = reader.readLine()) != null) {
            number++;
            try {
                storage.add(toMachine(line));
            } catch (Exception e) {
                MachineFactory.logError("Ошибка в строке " + number + ": "
                        + e.getMessage() + " | " + line);
            }
        }
    }

    private static FlyingMachine toMachine(String line) throws Exception {
        String[] parts = line.split(";", -1);
        if (parts.length != 10) {
            throw new IllegalArgumentException("Ожидалось 10 полей, найдено " + parts.length);
        }

        Map<String, String> fields = new HashMap<>();
        for (int i = 0; i < FIELD_NAMES.length; i++) {
            fields.put(FIELD_NAMES[i], parts[i + 1]);
        }

        if ("HangGlider".equals(parts[0])) {
            fields.put("sailArea", parts[8]);
            fields.put("frameMaterial", parts[9]);
        } else {
            fields.put("enginePower", parts[8]);
            fields.put("fuelCapacity", parts[9]);
        }

        return MachineFactory.create(parts[0], fields);
    }

    public static void writeToFile(String filename, EquipmentStorage storage) {
        try (PrintWriter writer = new PrintWriter(
                new FileWriter(filename, StandardCharsets.UTF_8))) {
            writeToPrintWriter(writer, storage);
        } catch (IOException e) {
            MachineFactory.logError("Ошибка записи файла: " + e.getMessage());
        }
    }

    public static void writeToArchive(Scanner scanner, String archiveFilename,
                                      EquipmentStorage storage, boolean useJar) {
        writeToArchive(scanner, archiveFilename, storage, useJar, null);
    }

    public static void writeToArchive(Scanner scanner, String archiveFilename,
                                      EquipmentStorage storage, boolean useJar, String adminPassword) {
        System.out.print("Введите пароль для архива \"" + archiveFilename + "\": ");
        String password = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
        if (password.isEmpty()) {
            System.out.println("Пароль не может быть пустым. Сохранение отменено.");
            return;
        }
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (PrintWriter writer = new PrintWriter(
                    new OutputStreamWriter(baos, StandardCharsets.UTF_8), true)) {
                writeToPrintWriter(writer, storage);
            }
            CryptoArchiveManager.writeArchive(
                    archiveFilename, "data.txt", baos.toByteArray(), password, useJar, adminPassword);
            System.out.println("Данные сохранены в архив " + archiveFilename);
        } catch (Exception e) {
            MachineFactory.logError("Ошибка записи архива " + archiveFilename + ": " + e.getMessage());
        }
    }

    private static void writeToPrintWriter(PrintWriter writer, EquipmentStorage storage) {
        writer.println(HEADER);
        for (FlyingMachine machine : storage.getList()) {
            writer.println(machine);
        }
    }
}