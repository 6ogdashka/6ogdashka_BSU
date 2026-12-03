import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class Menu {

    private static final String FILENAME = "data.txt";
    private static final String ARCHIVE_BASE = "data";
    private static final String CURRENT_INFO_FILE = "current_info.txt";
    private static final String XML_FILE = "flyingMachines.xml";
    private static final String XSD_FILE = "flyingMachines.xsd";
    private static final String DTD_FILE = "flyingMachines.dtd";
    private static final String JSON_FILE = "flyingMachines.json";

    private static final SimpleDateFormat SDF = new SimpleDateFormat("MM.yyyy");

    private static final EquipmentStorage STORAGE = Database.getInstance().getStorage();
    private static String adminPassword;

    static {
        SDF.setLenient(false);
    }

    private Menu() {
    }

    public static void run() {
        Scanner scanner = new Scanner(System.in);
        try {
            while (true) {
                int source = readChoice(scanner, sourceMenu(), 0, 8);
                if (source == 0) {
                    System.out.println("Работа завершена без сохранения данных.");
                    return;
                }

                if (source == 6) {
                    String adminPass = CryptoArchiveManager.getOrInitAdminPassword(scanner);
                    if (adminPass != null) {
                        adminPassword = adminPass;
                        recoverPasswordByArchiveName(scanner, adminPassword);
                    }
                    continue;
                }

                loadData(scanner, source);

                if (!operationsLoop(scanner)) {
                    return;
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
            System.out.println("Поток ввода закончился. Работа программы остановлена.");
        } finally {
            scanner.close();
        }
    }

    private static String sourceMenu() {
        return "\nШаг 1. Способ считывания данных:\n"
                + "  1. Текстовый файл " + FILENAME + "\n"
                + "  2. XML файл, парсер DOM\n"
                + "  3. XML файл, парсер SAX\n"
                + "  4. XML файл, парсер StAX\n"
                + "  5. JSON файл (Gson)\n"
                + "  6. Узнать пароль архива (режим администратора)\n"
                + "  7. Пустой список - данные введу вручную\n"
                + "  8. Архив ZIP/JAR (чтение)\n"
                + "  0. Выход";
    }

    private static void recoverPasswordByArchiveName(Scanner scanner, String adminPass) {
        String archiveName = readRequiredText(scanner, "Введите название архива (например, data.zip): ");
        String recovered = CryptoArchiveManager.recoverArchivePassword(archiveName, adminPass);
        if (recovered != null) {
            System.out.println("Пароль для архива \"" + archiveName + "\": " + recovered);
        } else if (!CryptoArchiveManager.hasVaultRecordFor(archiveName)) {
            System.out.println("В хранилище администратора нет записи для архива \"" + archiveName + "\".");
            System.out.println("Причина: архив был создан без входа в режим администратора,"
                    + " поэтому его пароль не был сохранён.");
            System.out.println("Теперь при создании архива программа сама запрашивает супер-пароль"
                    + " и сохраняет пароль для восстановления.");
        } else {
            System.out.println("Запись для архива \"" + archiveName + "\" есть,"
                    + " но пароль не удалось расшифровать.");
        }
    }

    private static void loadData(Scanner scanner, int source) {
        STORAGE.clear();

        switch (source) {
            case 1 -> FileManager.readFromFile(readFileName(scanner, FILENAME), STORAGE);
            case 2 -> XmlManager.readFromXmlDOM(readFileName(scanner, XML_FILE), STORAGE);
            case 3 -> XmlManager.readFromXmlSAX(readFileName(scanner, XML_FILE), STORAGE);
            case 4 -> XmlManager.readFromXmlStAX(readFileName(scanner, XML_FILE), STORAGE);
            case 5 -> JsonManager.readFromJson(readFileName(scanner, JSON_FILE), STORAGE);
            case 7 -> System.out.println("Выбран пустой список: элементы добавляются на шаге 2.");
            case 8 -> {
                boolean useJar = chooseArchiveFormat(scanner);
                String defaultArchive = ARCHIVE_BASE + (useJar ? ".jar" : ".zip");
                FileManager.readFromArchive(scanner, readFileName(scanner, defaultArchive),
                        STORAGE, useJar, adminPassword);
            }
            default -> throw new IllegalArgumentException("Неизвестный способ считывания: " + source);
        }

        System.out.println("Объектов в хранилище: " + STORAGE.getList().size());
    }

    private static boolean operationsLoop(Scanner scanner) {
        while (true) {
            int choice = readChoice(scanner, operationsMenu(), 0, 9);

            switch (choice) {
                case 0 -> {
                    System.out.println("Работа завершена без сохранения данных.");
                    return false;
                }
                case 1 -> printToConsole();
                case 2 -> addMachine(scanner);
                case 3 -> removeMachine(scanner);
                case 4 -> {
                    STORAGE.sortByPrice();
                    System.out.println("Список отсортирован по цене (по возрастанию).");
                    printToConsole();
                }
                case 5 -> {
                    STORAGE.sortByModelName();
                    System.out.println("Список отсортирован по названию модели.");
                    printToConsole();
                }
                case 6 -> validateXml(scanner, XSD_FILE);
                case 7 -> validateXml(scanner, DTD_FILE);
                case 8 -> {
                    if (!outputLoop(scanner)) {
                        return false;
                    }
                }
                case 9 -> {
                    System.out.println("Возврат к шагу 1.");
                    return true;
                }
                default -> throw new IllegalStateException("Непредусмотренный пункт: " + choice);
            }
        }
    }

    private static String operationsMenu() {
        return "\nШаг 2. Операции над данными (объектов в хранилище: "
                + STORAGE.getList().size() + "):\n"
                + "  1. Показать список на экране\n"
                + "  2. Добавить элемент\n"
                + "  3. Удалить элемент по ID\n"
                + "  4. Сортировать по цене\n"
                + "  5. Сортировать по названию модели\n"
                + "  6. Проверить XML файл по XSD схеме\n"
                + "  7. Проверить XML файл по DTD\n"
                + "  8. Перейти к шагу 3 (вывод данных)\n"
                + "  9. Вернуться к шагу 1 (другой источник данных)\n"
                + "  0. Выход без сохранения";
    }

    private static void validateXml(Scanner scanner, String rulesFile) {
        String xml = readFileName(scanner, XML_FILE);
        String rules = readFileName(scanner, rulesFile);

        if (rulesFile.endsWith(".xsd")) {
            XmlManager.validateXsd(xml, rules);
        } else {
            XmlManager.validateDtd(xml, rules);
        }
    }

    private static boolean outputLoop(Scanner scanner) {
        while (true) {
            int choice = readChoice(scanner, outputMenu(), 0, 7);

            switch (choice) {
                case 0 -> {
                    System.out.println("Возврат к шагу 2.");
                    return true;
                }
                case 1 -> printToConsole();
                case 2 -> {
                    FileManager.writeToFile(CURRENT_INFO_FILE, STORAGE);
                    System.out.println("Данные выведены в файл " + CURRENT_INFO_FILE);
                }
                case 3 -> XmlManager.writeToXml(readFileName(scanner, XML_FILE), STORAGE);
                case 4 -> JsonManager.writeToJson(readFileName(scanner, JSON_FILE), STORAGE);
                case 5 -> {
                    ensureAdminPassword(scanner);
                    boolean useJar = chooseArchiveFormat(scanner);
                    String defaultArchive = ARCHIVE_BASE + (useJar ? ".jar" : ".zip");
                    FileManager.writeToArchive(scanner, readFileName(scanner, defaultArchive),
                            STORAGE, useJar, adminPassword);
                }
                case 6 -> createArchiveFromFile(scanner);
                case 7 -> {
                    FileManager.writeToFile(FILENAME, STORAGE);
                    System.out.println("Данные сохранены в " + FILENAME + ". Работа завершена.");
                    return false;
                }
                default -> throw new IllegalStateException("Непредусмотренный пункт: " + choice);
            }
        }
    }

    private static String outputMenu() {
        return "\nШаг 3. Вывод данных (объектов в хранилище: "
                + STORAGE.getList().size() + "):\n"
                + "  1. Показать на экране\n"
                + "  2. Записать в текстовый файл " + CURRENT_INFO_FILE + "\n"
                + "  3. Записать в XML файл (DOM)\n"
                + "  4. Записать в JSON файл (Gson)\n"
                + "  5. Сохранить данные из памяти в архив (ZIP / JAR)\n"
                + "  6. Создать архив (ZIP / JAR) из существующего файла\n"
                + "  7. Сохранить в " + FILENAME + " и завершить работу\n"
                + "  0. Вернуться к операциям (шаг 2)";
    }

    private static void createArchiveFromFile(Scanner scanner) {
        ensureAdminPassword(scanner);

        String sourceFile = readFileName(scanner, FILENAME);
        Path sourcePath = Paths.get(sourceFile);
        if (!Files.exists(sourcePath) || Files.isDirectory(sourcePath)) {
            System.out.println("Файл \"" + sourceFile + "\" не найден или является каталогом.");
            return;
        }

        boolean useJar = chooseArchiveFormat(scanner);
        String defaultArchive = ARCHIVE_BASE + (useJar ? ".jar" : ".zip");
        String archiveFile = readFileName(scanner, defaultArchive);

        System.out.print("Введите пароль для архива \"" + archiveFile + "\": ");
        String password = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
        if (password.isEmpty()) {
            System.out.println("Пароль не может быть пустым. Создание архива отменено.");
            return;
        }

        try {
            byte[] plainData = Files.readAllBytes(sourcePath);
            String entryName = sourcePath.getFileName().toString();
            CryptoArchiveManager.writeArchive(
                    archiveFile, entryName, plainData, password, useJar, adminPassword);
            System.out.println("Файл \"" + sourceFile + "\" упакован в " + archiveFile);
        } catch (Exception e) {
            MachineFactory.logError("Ошибка создания архива " + archiveFile + ": " + e.getMessage());
        }
    }

    private static void ensureAdminPassword(Scanner scanner) {
        if (adminPassword != null && !adminPassword.isEmpty()) {
            return;
        }
        System.out.println("Чтобы пароль архива можно было восстановить через супер-пароль,"
                + " нужен режим администратора.");
        String entered = CryptoArchiveManager.getOrInitAdminPassword(scanner);
        if (entered != null) {
            adminPassword = entered;
        } else {
            System.out.println("Архив будет создан без записи пароля в хранилище администратора.");
        }
    }

    private static boolean chooseArchiveFormat(Scanner scanner) {
        int format = readInt(scanner, "Формат архива (1 - ZIP, 2 - JAR): ", 1, 2);
        return format == 2;
    }

    private static void printToConsole() {
        List<FlyingMachine> machines = STORAGE.getList();
        if (machines.isEmpty()) {
            System.out.println("Хранилище пусто: загрузите данные на шаге 1 или добавьте элемент.");
            return;
        }

        System.out.println("Всего объектов: " + machines.size());
        int number = 1;
        for (FlyingMachine machine : machines) {
            String type = machine instanceof HangGlider ? "Дельтоплан" : "Мотоплан";
            System.out.printf("%2d. %-11s %s%n", number++, type, describe(machine));
        }
    }

    private static String describe(FlyingMachine machine) {
        String date = machine.getReleaseDate() == null
                ? "дата не указана" : SDF.format(machine.getReleaseDate());
        String manual = machine.getManual().isEmpty()
                ? "" : " | руководство: " + machine.getManual();

        return "ID " + machine.getId()
                + " | код " + machine.getModelCode()
                + " | " + machine.getModelName()
                + " | " + date
                + " | цена " + machine.getPrice()
                + " | макс. вес " + machine.getMaxWeight()
                + " | " + machine.getSpecificInfo()
                + manual;
    }

    private static void addMachine(Scanner scanner) {
        System.out.println("\n--- Добавление элемента ---");

        int type = readInt(scanner, "Тип (1 - дельтоплан, 2 - мотоплан): ", 1, 2);
        String id = readRequiredText(scanner, "ID: ");
        if (STORAGE.getMap().containsKey(id)) {
            System.out.println("Элемент с ID \"" + id + "\" уже есть в хранилище, добавление отменено.");
            return;
        }

        String modelCode = readRequiredText(scanner, "Код модели: ");
        String modelName = readRequiredText(scanner, "Название модели: ");
        Date releaseDate = readReleaseDate(scanner);
        double price = readDouble(scanner, "Цена: ", 0.0);
        double maxWeight = readDouble(scanner, "Макс. вес: ", 0.0);
        String manual = readLine(scanner, "Руководство (можно оставить пустым): ");

        if (type == 1) {
            double sailArea = readDouble(scanner, "Площадь крыла: ", 0.0);
            String frameMaterial = readRequiredText(scanner, "Материал каркаса: ");
            STORAGE.add(new HangGlider(id, modelCode, modelName, releaseDate,
                    price, maxWeight, manual, sailArea, frameMaterial));
        } else {
            double enginePower = readDouble(scanner, "Мощность двигателя: ", 0.0);
            double fuelCapacity = readDouble(scanner, "Ёмкость бака: ", 0.0);
            STORAGE.add(new MotorGlider(id, modelCode, modelName, releaseDate,
                    price, maxWeight, manual, enginePower, fuelCapacity));
        }

        System.out.println("Элемент добавлен. Объектов в хранилище: " + STORAGE.getList().size());
    }

    private static void removeMachine(Scanner scanner) {
        if (STORAGE.getList().isEmpty()) {
            System.out.println("Хранилище пусто: удалять нечего.");
            return;
        }

        String id = readRequiredText(scanner, "ID элемента для удаления: ");
        if (!STORAGE.getMap().containsKey(id)) {
            System.out.println("Элемент с ID \"" + id + "\" не найден.");
            return;
        }

        STORAGE.remove(id);
        System.out.println("Элемент с ID \"" + id + "\" удалён. Осталось объектов: "
                + STORAGE.getList().size());
    }

    private static String readLine(Scanner scanner, String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("конец потока ввода");
        }
        return scanner.nextLine().trim();
    }

    private static int readChoice(Scanner scanner, String menu, int min, int max) {
        System.out.println(menu);
        return readInt(scanner, "Ваш выбор: ", min, max);
    }

    private static int readInt(Scanner scanner, String prompt, int min, int max) {
        while (true) {
            String line = readLine(scanner, prompt);
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Нужно число от " + min + " до " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("\"" + line + "\" - это не число.");
            }
        }
    }

    private static String readRequiredText(Scanner scanner, String prompt) {
        while (true) {
            String value = readLine(scanner, prompt);
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("Поле не может быть пустым.");
        }
    }

    private static double readDouble(Scanner scanner, String prompt, double min) {
        while (true) {
            String line = readLine(scanner, prompt);
            try {
                double value = Double.parseDouble(line.replace(',', '.'));
                if (!Double.isFinite(value)) {
                    System.out.println("Число должно быть конечным.");
                    continue;
                }
                if (value < min) {
                    System.out.println("Значение должно быть не меньше " + min + ".");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("\"" + line + "\" - это не число (разделитель - точка или запятая).");
            }
        }
    }

    private static Date readReleaseDate(Scanner scanner) {
        while (true) {
            String line = readLine(scanner, "Дата выпуска (MM.yyyy, например 05.2025): ");

            ParsePosition position = new ParsePosition(0);
            Date date = SDF.parse(line, position);
            if (date != null && position.getIndex() == line.length()) {
                return date;
            }
            System.out.println("Неверная дата \"" + line + "\": нужен формат MM.yyyy, месяц 01..12.");
        }
    }

    private static String readFileName(Scanner scanner, String defaultName) {
        String value = readLine(scanner, "Имя файла [Enter - " + defaultName + "]: ");
        return value.isEmpty() ? defaultName : value;
    }
}