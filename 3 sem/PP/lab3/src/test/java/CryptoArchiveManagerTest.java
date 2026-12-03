import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Scanner;
import java.util.stream.Stream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

public class CryptoArchiveManagerTest {

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("lab3-crypto-test");
        CryptoArchiveManager.useStorageFiles(tempDir.resolve("password"), tempDir.resolve("vault.bin"));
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
    public void shouldComputeKnownMd5() throws Exception {
        assertEquals("5d41402abc4b2a76b9719d911017c592", CryptoArchiveManager.md5("hello"));
    }

    @Test
    public void shouldDifferMd5ForDifferentInputs() throws Exception {
        assertNotEquals(CryptoArchiveManager.md5("abc"), CryptoArchiveManager.md5("abd"));
    }

    @Test
    public void shouldRoundTripZipWithoutEncryption() throws Exception {
        Path archive = tempDir.resolve("data.zip");
        byte[] content = "HangGlider;HG-1\n".getBytes(StandardCharsets.UTF_8);

        CryptoArchiveManager.writeArchive(archive.toString(), "data.txt", content, "pass", false);

        assertArrayEquals(content, CryptoArchiveManager.readArchive(archive.toString(), false));
    }

    @Test
    public void shouldRoundTripJarWithoutEncryption() throws Exception {
        Path archive = tempDir.resolve("data.jar");
        byte[] content = "MotorGlider;MG-1\n".getBytes(StandardCharsets.UTF_8);

        CryptoArchiveManager.writeArchive(archive.toString(), "data.txt", content, "pass", true);

        assertArrayEquals(content, CryptoArchiveManager.readArchive(archive.toString(), true));
    }

    @Test
    public void shouldRecoverArchivePasswordWithSuperPassword() throws Exception {
        CryptoArchiveManager.getOrInitAdminPassword(new Scanner("admin123\n"));
        CryptoArchiveManager.savePasswordEntry("data.zip", "secret", "admin123");

        assertEquals("secret", CryptoArchiveManager.recoverArchivePassword("data.zip", "admin123"));
    }

    @Test
    public void shouldNotRecoverWithWrongSuperPassword() throws Exception {
        CryptoArchiveManager.getOrInitAdminPassword(new Scanner("admin123\n"));
        CryptoArchiveManager.savePasswordEntry("data.zip", "secret", "admin123");

        assertNull(CryptoArchiveManager.recoverArchivePassword("data.zip", "wrong"));
        assertNull(CryptoArchiveManager.recoverArchivePassword("data.zip", null));
    }

    @Test
    public void shouldAcceptCorrectPasswordOnPrompt() throws Exception {
        CryptoArchiveManager.savePasswordEntry("data.zip", "secret");

        assertEquals("secret",
                CryptoArchiveManager.promptAndVerifyPassword(new Scanner("secret\n"), "data.zip", false));
    }

    @Test
    public void shouldRejectWrongPasswordOnPrompt() throws Exception {
        CryptoArchiveManager.savePasswordEntry("data.zip", "secret");

        assertNull(CryptoArchiveManager.promptAndVerifyPassword(
                new Scanner("bad\nbad\nbad\n"), "data.zip", false));
    }
}
