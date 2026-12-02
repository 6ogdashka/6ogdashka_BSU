import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class CryptoArchiveManager {
    private static final String PASSWORD_FILE = "password";
    private static final String VAULT_BIN_FILE = "vault.bin";
    private static final byte[] MAGIC = {'V', 'A', 'U', 'L', 'T', '1'};

    // Пути к служебным файлам; в тестах переопределяются, чтобы не затрагивать рабочие файлы.
    private static Path passwordPath = Paths.get(PASSWORD_FILE);
    private static Path vaultPath = Paths.get(VAULT_BIN_FILE);

    private CryptoArchiveManager() {
    }

    static void useStorageFiles(Path passwordFile, Path vaultFile) {
        passwordPath = passwordFile;
        vaultPath = vaultFile;
    }

    static void resetStorageFiles() {
        passwordPath = Paths.get(PASSWORD_FILE);
        vaultPath = Paths.get(VAULT_BIN_FILE);
    }

    private static class VaultRecord {
        final String hash;
        final String encryptedPassword;
        final String archiveFile;

        VaultRecord(String hash, String encryptedPassword, String archiveFile) {
            this.hash = hash;
            this.encryptedPassword = encryptedPassword;
            this.archiveFile = archiveFile;
        }
    }

    private static class VaultData {
        String adminHash;
        final List<VaultRecord> records = new ArrayList<>();
    }

    public static String md5(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static SecretKey deriveAesKey(String secret) throws Exception {
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        byte[] keyBytes = Arrays.copyOf(sha256.digest(secret.getBytes(StandardCharsets.UTF_8)), 16);
        return new SecretKeySpec(keyBytes, "AES");
    }

    // AES используется только для шифрования паролей (в vault.bin); данные архивов не шифруются.
    private static byte[] encrypt(byte[] plainData, String password) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, deriveAesKey(password));
        return cipher.doFinal(plainData);
    }

    public static byte[] decrypt(byte[] cipherData, String password) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, deriveAesKey(password));
        return cipher.doFinal(cipherData);
    }

    private static String encryptForAdmin(String plainText, String adminPassword) throws Exception {
        byte[] enc = encrypt(plainText.getBytes(StandardCharsets.UTF_8), "ADMIN_VAULT:" + adminPassword);
        StringBuilder hex = new StringBuilder();
        for (byte b : enc) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    private static String decryptForAdmin(String encryptedHex, String adminPassword) throws Exception {
        int len = encryptedHex.length();
        byte[] enc = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            enc[i / 2] = (byte) Integer.parseInt(encryptedHex.substring(i, i + 2), 16);
        }
        byte[] dec = decrypt(enc, "ADMIN_VAULT:" + adminPassword);
        return new String(dec, StandardCharsets.UTF_8);
    }

    private static VaultData loadVault() throws Exception {
        VaultData data = new VaultData();
        Path path = vaultPath;
        if (!Files.exists(path)) {
            return data;
        }
        byte[] raw = Files.readAllBytes(path);
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
            byte[] magic = new byte[MAGIC.length];
            in.readFully(magic);
            if (!Arrays.equals(magic, MAGIC)) {
                throw new IOException("Неверный заголовок бинарного хранилища " + VAULT_BIN_FILE);
            }
            data.adminHash = in.readUTF();
            int count = in.readInt();
            for (int i = 0; i < count; i++) {
                String entry = in.readUTF();
                String[] parts = entry.split(";", 3);
                if (parts.length == 3) {
                    data.records.add(new VaultRecord(parts[0], parts[1], parts[2]));
                }
            }
        }
        return data;
    }

    private static void saveVault(VaultData data) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(baos)) {
            out.write(MAGIC);
            out.writeUTF(data.adminHash == null ? "" : data.adminHash);
            out.writeInt(data.records.size());
            for (VaultRecord r : data.records) {
                out.writeUTF(r.hash + ";" + r.encryptedPassword + ";" + r.archiveFile);
            }
        }
        Files.write(vaultPath, baos.toByteArray(),
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public static String getOrInitAdminPassword(Scanner scanner) {
        try {
            VaultData vault = loadVault();
            if (vault.adminHash == null || vault.adminHash.isEmpty()) {
                System.out.print("Пароль администратора ещё не задан. Задайте его один раз: ");
                String newAdminPass = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
                if (newAdminPass.isEmpty()) {
                    System.out.println("Пароль администратора не задан.");
                    return null;
                }
                vault.adminHash = md5(newAdminPass);
                saveVault(vault);
                System.out.println("Пароль администратора сохранён в " + VAULT_BIN_FILE + ".");
                return newAdminPass;
            }

            for (int attempt = 1; attempt <= 3; attempt++) {
                System.out.print("Введите пароль администратора (попытка " + attempt + "/3): ");
                String input = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
                if (md5(input).equalsIgnoreCase(vault.adminHash)) {
                    return input;
                }
                System.out.println("Неверный пароль администратора.");
            }
            System.out.println("Превышено число попыток ввода пароля администратора.");
            return null;
        } catch (Exception e) {
            MachineFactory.logError("Ошибка доступа к паролю администратора: " + e.getMessage());
            return null;
        }
    }

    public static void savePasswordEntry(String archiveFilename, String password) {
        savePasswordEntry(archiveFilename, password, null);
    }

    public static void savePasswordEntry(String archiveFilename, String password, String adminPassword) {
        try {
            String hash = md5(password);
            String entry = hash + ";" + archiveFilename + System.lineSeparator();
            Files.writeString(passwordPath, entry, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);

            if (adminPassword != null && !adminPassword.isEmpty()) {
                VaultData vault = loadVault();
                String encryptedKey = encryptForAdmin(password, adminPassword);
                vault.records.removeIf(r -> r.archiveFile.equals(archiveFilename));
                vault.records.add(new VaultRecord(hash, encryptedKey, archiveFilename));
                saveVault(vault);
            } else {
                System.out.println("Пароль архива \"" + archiveFilename
                        + "\" не сохранён в хранилище администратора: супер-пароль не задан.");
            }
        } catch (Exception e) {
            MachineFactory.logError("Ошибка записи пароля: " + e.getMessage());
        }
    }

    public static String recoverArchivePassword(String archiveFilename, String adminPassword) {
        if (adminPassword == null || adminPassword.isEmpty()) {
            return null;
        }
        try {
            VaultData vault = loadVault();
            if (vault.adminHash == null || vault.adminHash.isEmpty()) {
                return null;
            }
            if (!md5(adminPassword).equalsIgnoreCase(vault.adminHash)) {
                return null;
            }
            for (VaultRecord r : vault.records) {
                if (r.archiveFile.equals(archiveFilename)) {
                    String decrypted = decryptForAdmin(r.encryptedPassword, adminPassword);
                    if (md5(decrypted).equalsIgnoreCase(r.hash)) {
                        return decrypted;
                    }
                }
            }
            return null;
        } catch (Exception e) {
            MachineFactory.logError("Ошибка расшифровки пароля для " + archiveFilename + ": " + e.getMessage());
            return null;
        }
    }

    public static boolean hasVaultRecordFor(String archiveFilename) {
        try {
            VaultData vault = loadVault();
            for (VaultRecord r : vault.records) {
                if (r.archiveFile.equals(archiveFilename)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            MachineFactory.logError("Ошибка чтения хранилища администратора: " + e.getMessage());
            return false;
        }
    }

    public static String findPasswordHashForFile(String archiveFilename) {
        Path path = passwordPath;
        if (!Files.exists(path)) {
            return null;
        }
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line.isBlank()) {
                    continue;
                }
                int sep = line.indexOf(';');
                if (sep <= 0) {
                    continue;
                }
                String hash = line.substring(0, sep).trim();
                String file = line.substring(sep + 1).trim();
                if (file.equals(archiveFilename)) {
                    return hash;
                }
            }
        } catch (IOException e) {
            MachineFactory.logError("Ошибка чтения файла паролей: " + e.getMessage());
        }
        return null;
    }

    public static String promptAndVerifyPassword(Scanner scanner, String archiveFilename, boolean allowSetIfMissing) {
        return promptAndVerifyPassword(scanner, archiveFilename, allowSetIfMissing, null);
    }

    public static String promptAndVerifyPassword(Scanner scanner, String archiveFilename,
                                                 boolean allowSetIfMissing, String adminPassword) {
        String storedHash = findPasswordHashForFile(archiveFilename);

        if (storedHash == null) {
            if (!allowSetIfMissing) {
                return null;
            }
            System.out.println("Для файла \"" + archiveFilename + "\" пароль в " + PASSWORD_FILE + " не найден.");
            System.out.print("Задайте новый пароль (или оставьте пустым для отмены): ");
            String newPassword = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
            if (newPassword.isEmpty()) {
                System.out.println("Операция отменена.");
                return null;
            }
            savePasswordEntry(archiveFilename, newPassword, adminPassword);
            System.out.println("Пароль сохранён в " + PASSWORD_FILE + ".");
            return newPassword;
        }

        for (int attempt = 1; attempt <= 3; attempt++) {
            System.out.print("Введите пароль для \"" + archiveFilename + "\" (попытка " + attempt + "/3): ");
            String input = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
            try {
                if (md5(input).equalsIgnoreCase(storedHash)) {
                    return input;
                }
                System.out.println("Неверный пароль.");
            } catch (Exception e) {
                MachineFactory.logError("Ошибка проверки MD5 пароля: " + e.getMessage());
                return null;
            }
        }
        System.out.println("Превышено число попыток ввода пароля.");
        return null;
    }

    public static void writeArchive(String archiveFilename, String innerEntryName,
                                    byte[] plainData, String password, boolean useJar) throws Exception {
        writeArchive(archiveFilename, innerEntryName, plainData, password, useJar, null);
    }

    public static void writeArchive(String archiveFilename, String innerEntryName,
                                    byte[] plainData, String password, boolean useJar,
                                    String adminPassword) throws Exception {
        // Данные записываются в архив открыто (без шифрования), шифруются только пароли.
        try (OutputStream fos = Files.newOutputStream(Paths.get(archiveFilename))) {
            if (useJar) {
                try (JarOutputStream jos = new JarOutputStream(fos)) {
                    JarEntry entry = new JarEntry(innerEntryName);
                    jos.putNextEntry(entry);
                    jos.write(plainData);
                    jos.closeEntry();
                }
            } else {
                try (ZipOutputStream zos = new ZipOutputStream(fos)) {
                    ZipEntry entry = new ZipEntry(innerEntryName);
                    zos.putNextEntry(entry);
                    zos.write(plainData);
                    zos.closeEntry();
                }
            }
        }
        savePasswordEntry(archiveFilename, password, adminPassword);
    }

    public static byte[] readArchive(String archiveFilename, boolean useJar) throws Exception {
        byte[] data = null;
        try (InputStream fis = Files.newInputStream(Paths.get(archiveFilename))) {
            if (useJar) {
                try (JarInputStream jis = new JarInputStream(fis)) {
                    JarEntry entry;
                    while ((entry = jis.getNextJarEntry()) != null) {
                        if (!entry.isDirectory()) {
                            data = readAllBytes(jis);
                            break;
                        }
                    }
                }
            } else {
                try (ZipInputStream zis = new ZipInputStream(fis)) {
                    ZipEntry entry;
                    while ((entry = zis.getNextEntry()) != null) {
                        if (!entry.isDirectory()) {
                            data = readAllBytes(zis);
                            break;
                        }
                    }
                }
            }
        }

        if (data == null) {
            throw new IllegalStateException("Архив пуст или не содержит данных: " + archiveFilename);
        }
        return data;
    }

    private static byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int len;
        while ((len = in.read(buf)) != -1) {
            out.write(buf, 0, len);
        }
        return out.toByteArray();
    }
}