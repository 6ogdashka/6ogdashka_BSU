import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Date;
import java.util.List;
import java.util.Scanner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class FileManagerTest {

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

    @After
    public void tearDown() {
        CryptoArchiveManager.resetStorageFiles();
    }

    @Test
    public void shouldWriteHeaderAndMachinesToFile() throws Exception {
        File file = temp.newFile("out.txt");
        FileManager.writeToFile(file.getPath(), storage);

        List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
        assertEquals(3, lines.size());
        assertTrue(lines.get(0).startsWith("Type;ID;"));
        assertTrue(lines.get(1).startsWith("HangGlider;HG-1;"));
        assertTrue(lines.get(2).startsWith("MotorGlider;MG-1;"));
    }

    @Test
    public void shouldOverwriteFileOnSecondWrite() throws Exception {
        File file = temp.newFile("out.txt");
        FileManager.writeToFile(file.getPath(), storage);
        FileManager.writeToFile(file.getPath(), new EquipmentStorage());

        assertEquals(1, Files.readAllLines(file.toPath(), StandardCharsets.UTF_8).size());
    }

    @Test
    public void shouldReadMachinesFromFile() throws Exception {
        File file = temp.newFile("in.txt");
        FileManager.writeToFile(file.getPath(), storage);

        EquipmentStorage loaded = new EquipmentStorage();
        FileManager.readFromFile(file.getPath(), loaded);

        assertEquals(2, loaded.getList().size());
        assertEquals("HG-1", loaded.getList().get(0).getId());
        assertTrue(loaded.getMap().containsKey("MG-1"));
    }

    @Test
    public void shouldSkipInvalidLinesButKeepValidOnes() throws Exception {
        File file = temp.newFile("in.txt");
        Files.writeString(file.toPath(),
                "Type;ID;ModelCode;ModelName;ReleaseDate;Price;MaxWeight;Manual;Specific1;Specific2\n"
                        + "HangGlider;HG-1;D-A;Плохой;30.2025;1;1;;1;Сталь\n"
                        + "MotorGlider;MG-1;M-D;Хороший;05.2024;5000;200;;85;95\n",
                StandardCharsets.UTF_8);

        EquipmentStorage loaded = new EquipmentStorage();
        FileManager.readFromFile(file.getPath(), loaded);

        assertEquals(1, loaded.getList().size());
        assertEquals("MG-1", loaded.getList().get(0).getId());
    }

    @Test
    public void shouldWriteArchiveAndReadItBack() throws Exception {
        CryptoArchiveManager.useStorageFiles(temp.newFile("password").toPath(), temp.newFile("vault.bin").toPath());
        File archive = temp.newFile("data.zip");

        try (Scanner scanner = new Scanner("secret\n")) {
            FileManager.writeToArchive(scanner, archive.getPath(), storage, false);
        }

        EquipmentStorage loaded = new EquipmentStorage();
        try (Scanner scanner = new Scanner("secret\n")) {
            FileManager.readFromArchive(scanner, archive.getPath(), loaded, false);
        }

        assertEquals(2, loaded.getList().size());
        assertEquals("HG-1", loaded.getList().get(0).getId());
    }

    @Test
    public void shouldKeepArchiveDataPlain() throws Exception {
        CryptoArchiveManager.useStorageFiles(temp.newFile("password").toPath(), temp.newFile("vault.bin").toPath());
        File archive = temp.newFile("data.zip");

        try (Scanner scanner = new Scanner("secret\n")) {
            FileManager.writeToArchive(scanner, archive.getPath(), storage, false);
        }

        String content = new String(CryptoArchiveManager.readArchive(archive.getPath(), false),
                StandardCharsets.UTF_8);
        assertTrue("данные в архиве должны быть открытым текстом", content.contains("HangGlider;HG-1;"));
    }
}
