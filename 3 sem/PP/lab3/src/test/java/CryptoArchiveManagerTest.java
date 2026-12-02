import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Тесты пунктов 14-15: MD5-хэширование паролей и восстановление пароля
 * архива через супер-пароль администратора, а также запись/чтение
 * архивов ZIP/JAR без шифрования данных.
 */
public class CryptoArchiveManagerTest {

    private Path tempDir;
    private Path passwordFile;
    private Path vaultFile;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("lab3-crypto-test");
        passwordFile = tempDir.resolve("password");
        vaultFile = tempDir.resolve("vault.bin");
        // Перенаправляем служебные файлы во временный каталог, чтобы не трогать рабочие.
        CryptoArchiveManager.useStorageFiles(passwordFile, vaultFile);
    }

    @After
    public void tearDown() throws Exception {
        CryptoArchiveManager.resetStorageFiles();
        if (tempDir != null && Files.exists(tempDir)) {
            try (Stream<Path> paths = Files.walk(tempDir)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    @Test
    public void shouldComputeMd5() throws Exception {
        assertEquals("5d41402abc4b2a76b9719d911017c592", CryptoArchiveManager.md5("hello"));
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", CryptoArchiveManager.md5(""));
    }

    @Test
    public void shouldRecoverPasswordWithAdminSuperPassword() throws Exception {
        assertEquals("admin123", CryptoArchiveManager.getOrInitAdminPassword(new Scanner("admin123\n")));
        CryptoArchiveManager.savePasswordEntry("data.zip", "secret", "admin123");

        assertEquals("пароль должен расшифровываться супер-паролем",
                "secret", CryptoArchiveManager.recoverArchivePassword("data.zip", "admin123"));
    }

    @Test
    public void shouldReturnNullForWrongAdminPassword() throws Exception {
        CryptoArchiveManager.getOrInitAdminPassword(new Scanner("admin123\n"));
        CryptoArchiveManager.savePasswordEntry("data.zip", "secret", "admin123");

        assertNull("неверный супер-пароль не должен расшифровывать пароль",
                CryptoArchiveManager.recoverArchivePassword("data.zip", "wrong"));
        assertNull("пустой супер-пароль запрещён",
                CryptoArchiveManager.recoverArchivePassword("data.zip", null));
        assertNull("для неизвестного архива пароля нет",
                CryptoArchiveManager.recoverArchivePassword("unknown.zip", "admin123"));
    }

    @Test
    public void shouldNotStorePasswordInVaultWithoutAdminPassword() throws Exception {
        CryptoArchiveManager.savePasswordEntry("data.zip", "secret");

        List<String> lines = Files.readAllLines(passwordFile, StandardCharsets.UTF_8);
        String expectedHash = CryptoArchiveManager.md5("secret");
        assertTrue("в файле password должен остаться MD5-хэш",
                lines.stream().anyMatch(line -> line.contains("data.zip")));
        assertTrue("файл password должен содержать MD5-хэш, а не сам пароль",
                lines.stream().anyMatch(line -> line.contains(expectedHash)));
        assertFalse("без супер-пароля vault.bin создаваться не должен", Files.exists(vaultFile));
        assertNull(CryptoArchiveManager.recoverArchivePassword("data.zip", "admin123"));
    }

    @Test
    public void shouldKeepSingleVaultRecordPerArchive() throws Exception {
        CryptoArchiveManager.getOrInitAdminPassword(new Scanner("admin123\n"));
        CryptoArchiveManager.savePasswordEntry("data.zip", "old-pass", "admin123");
        CryptoArchiveManager.savePasswordEntry("data.zip", "new-pass", "admin123");

        assertEquals("новый пароль должен заменять старую запись",
                "new-pass", CryptoArchiveManager.recoverArchivePassword("data.zip", "admin123"));
    }

    @Test
    public void shouldWritePlainDataIntoZip() throws Exception {
        Path archive = tempDir.resolve("data.zip");
        byte[] content = "Type;ID\nHangGlider;HG-1\n".getBytes(StandardCharsets.UTF_8);

        CryptoArchiveManager.writeArchive(archive.toString(), "data.txt", content, "archive-pass", false);

        assertArrayEquals(content, CryptoArchiveManager.readArchive(archive.toString(), false));

        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry = zis.getNextEntry();
            assertEquals("data.txt", entry.getName());
            assertArrayEquals("данные в архиве не должны быть зашифрованы", content, zis.readAllBytes());
        }
    }

    @Test
    public void shouldWritePlainDataIntoJar() throws Exception {
        Path archive = tempDir.resolve("data.jar");
        byte[] content = "plain jar content".getBytes(StandardCharsets.UTF_8);

        CryptoArchiveManager.writeArchive(archive.toString(), "data.txt", content, "archive-pass", true);

        assertArrayEquals(content, CryptoArchiveManager.readArchive(archive.toString(), true));

        try (JarInputStream jis = new JarInputStream(Files.newInputStream(archive))) {
            JarEntry entry = jis.getNextJarEntry();
            assertEquals("data.txt", entry.getName());
            assertArrayEquals("данные в архиве не должны быть зашифрованы", content, jis.readAllBytes());
        }
    }

    @Test
    public void shouldPersistAdminHashBetweenCalls() throws Exception {
        assertEquals("admin123", CryptoArchiveManager.getOrInitAdminPassword(new Scanner("admin123\n")));
        assertEquals("admin123", CryptoArchiveManager.getOrInitAdminPassword(new Scanner("admin123\n")));
        assertNull("после трёх неверных попыток доступ запрещён",
                CryptoArchiveManager.getOrInitAdminPassword(new Scanner("bad\nbad\nbad\n")));
    }
}
