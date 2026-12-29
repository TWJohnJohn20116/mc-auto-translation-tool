package org.universaltranslator.core;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Keeps the credentials in the configuration file encrypted.
 *
 * <p>The file stores {@code enc:v1:<base64 of nonce, ciphertext and tag>} (AES-128-GCM). The master
 * key lives in {@code <user home>/.universal-translator/secret.key}, outside the game directory.
 *
 * <p><b>Threat model.</b> This protects a configuration file, a {@code config} folder, a modpack or
 * an instance backup that is handed to someone else: none of them contains the master key. It does
 * not protect against anything that runs as the same user, including another mod, or against a copy
 * of the whole home directory. A system keyring was not used: Java 8 has no API for one, the native
 * routes differ per desktop, and a mod in the same process could ask it for the key just as well.
 *
 * <p>Nothing here may lose a key. When the master key cannot be created the value stays as typed,
 * and a value that cannot be decrypted (the file came from another computer) is left in the file
 * until the player enters a new one.
 */
public final class ConfigSecrets {
    /** System property that moves the master key; the tests use it to stay out of the home folder. */
    public static final String DIRECTORY_PROPERTY = "universaltranslator.secretDirectory";
    static final String KEY_FILE = "secret.key";
    private static final String DIRECTORY = ".universal-translator";
    private static final String PREFIX = "enc:v1:";
    private static final int KEY_BYTES = 16;
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    /** The locked byte lies far past the content: a Windows lock also blocks access to what it covers. */
    private static final long CLAIM_POSITION = 1L << 40;

    /**
     * Setting names that carry a credential. A rule rather than a list, so that a service added later
     * is covered by following the naming of the others.
     */
    private static final Pattern SECRET_KEY = Pattern.compile(
            "(?:api-key|secret|secret-id|secret-key|access-key|access-key-id|access-key-secret"
                    + "|auth-token)$");
    private static final String CUSTOM_HEADER_PREFIX = "custom-api-header.";
    private static final Pattern SECRET_HEADER =
            Pattern.compile("(?i)auth|key|token|secret|cookie|password|credential");
    private static final Pattern CUSTOM_SERVICE = Pattern.compile("(custom-service-[0-9]+-).+");

    private ConfigSecrets() {
    }

    /** Whether the setting called {@code key} holds a credential. */
    public static boolean isSecretKey(String key) {
        if (key == null) {
            return false;
        }
        if (key.startsWith(CUSTOM_HEADER_PREFIX)) {
            return SECRET_HEADER.matcher(key.substring(CUSTOM_HEADER_PREFIX.length())).find();
        }
        return SECRET_KEY.matcher(key.toLowerCase(Locale.ROOT)).find();
    }

    static boolean isEncrypted(String value) {
        return value != null && value.startsWith(PREFIX);
    }

    /** Whether {@code stored} holds a credential in clear that can be encrypted now. */
    static boolean shouldEncrypt(Properties stored) {
        for (String key : stored.stringPropertyNames()) {
            String value = stored.getProperty(key, "");
            if (isSecretKey(key) && !value.trim().isEmpty() && !isEncrypted(value)) {
                return masterKey(true) != null;
            }
        }
        return false;
    }

    /** Decrypts the credentials in place; one that cannot be decrypted reads as not set. */
    static void reveal(Properties properties) {
        for (String key : properties.stringPropertyNames()) {
            String value = properties.getProperty(key, "");
            if (!isSecretKey(key) || !isEncrypted(value)) {
                continue;
            }
            String plain = decrypt(masterKey(false), value);
            if (plain == null) {
                DebugLog.global().log("secret-storage", "setting", key, "result", "unreadable");
            }
            properties.setProperty(key, plain == null ? "" : plain);
        }
    }

    /**
     * Encrypts the credentials of the properties about to be written.
     *
     * @param staged what is about to be written; changed in place
     * @param onDisk what the file holds now, or {@code null}; a value in it that cannot be decrypted
     *               is carried over unless {@code staged} has a new one
     */
    static void protect(Properties staged, Properties onDisk) {
        if (onDisk != null) {
            keepUnreadable(staged, onDisk);
        }
        byte[] master = null;
        for (String key : staged.stringPropertyNames()) {
            String value = staged.getProperty(key, "");
            if (!isSecretKey(key) || value.trim().isEmpty() || isEncrypted(value)) {
                continue;
            }
            if (master == null) {
                master = masterKey(true);
                if (master == null) {
                    return;
                }
            }
            String sealed = encrypt(master, value);
            if (sealed != null) {
                staged.setProperty(key, sealed);
            }
        }
    }

    private static void keepUnreadable(Properties staged, Properties onDisk) {
        for (String key : onDisk.stringPropertyNames()) {
            String value = onDisk.getProperty(key, "");
            if (isSecretKey(key) && isEncrypted(value)
                    && staged.getProperty(key, "").isEmpty()
                    && !belongsToRemovedService(staged, key)
                    && decrypt(masterKey(false), value) == null) {
                staged.setProperty(key, value);
            }
        }
    }

    /** A service the player added is deleted by emptying all its values; do not bring its key back. */
    private static boolean belongsToRemovedService(Properties staged, String key) {
        Matcher service = CUSTOM_SERVICE.matcher(key);
        if (!service.matches()) {
            return false;
        }
        for (String other : staged.stringPropertyNames()) {
            if (other.startsWith(service.group(1)) && !staged.getProperty(other, "").isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static String encrypt(byte[] master, String plain) {
        try {
            byte[] nonce = new byte[NONCE_BYTES];
            new SecureRandom().nextBytes(nonce);
            byte[] sealed = cipher(Cipher.ENCRYPT_MODE, master, nonce, 0)
                    .doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] joined = new byte[NONCE_BYTES + sealed.length];
            System.arraycopy(nonce, 0, joined, 0, NONCE_BYTES);
            System.arraycopy(sealed, 0, joined, NONCE_BYTES, sealed.length);
            return PREFIX + Base64.getEncoder().encodeToString(joined);
        } catch (GeneralSecurityException | RuntimeException unavailable) {
            DebugLog.global().log("secret-storage", "result", "encrypt-failed",
                    "type", unavailable.getClass().getSimpleName());
            return null;
        }
    }

    /** The clear text, or {@code null} when the master key is missing or does not fit. */
    private static String decrypt(byte[] master, String value) {
        if (master == null) {
            return null;
        }
        try {
            byte[] joined = Base64.getDecoder().decode(value.substring(PREFIX.length()).trim());
            if (joined.length <= NONCE_BYTES) {
                return null;
            }
            byte[] plain = cipher(Cipher.DECRYPT_MODE, master, joined, 0)
                    .doFinal(joined, NONCE_BYTES, joined.length - NONCE_BYTES);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | RuntimeException damaged) {
            return null;
        }
    }

    private static Cipher cipher(int mode, byte[] master, byte[] nonce, int offset)
            throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, new SecretKeySpec(master, "AES"),
                new GCMParameterSpec(TAG_BITS, nonce, offset, NONCE_BYTES));
        return cipher;
    }

    /**
     * The master key, or {@code null} when it is unavailable.
     *
     * @param create whether to generate it when the file does not exist yet
     */
    private static synchronized byte[] masterKey(boolean create) {
        try {
            Path file = keyFile();
            if (file == null) {
                return null;
            }
            if (!Files.isRegularFile(file) || Files.size(file) == 0L) {
                if (!create) {
                    return null;
                }
                writeNewKey(file);
            }
            byte[] key = Base64.getDecoder().decode(
                    new String(Files.readAllBytes(file), StandardCharsets.US_ASCII).trim());
            // A file of any other length is not one this class wrote; it is left alone.
            return key.length == KEY_BYTES ? key : null;
        } catch (IOException | RuntimeException unavailable) {
            DebugLog.global().log("secret-storage", "result", "unavailable",
                    "type", unavailable.getClass().getSimpleName());
            return null;
        }
    }

    /** Two games starting at once must end up with the same key, hence the lock. */
    private static void writeNewKey(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE,
                        StandardOpenOption.READ, StandardOpenOption.WRITE);
                FileLock claim = channel.lock(CLAIM_POSITION, 1L, false)) {
            if (channel.size() > 0L) {
                return;
            }
            LocalConfigSecurity.restrictToOwner(file);
            byte[] key = new byte[KEY_BYTES];
            new SecureRandom().nextBytes(key);
            ByteBuffer content = ByteBuffer.wrap(Base64.getEncoder().encode(key));
            while (content.hasRemaining()) {
                channel.write(content);
            }
            // On disk before any ciphertext that depends on it is.
            channel.force(true);
        }
    }

    private static Path keyFile() {
        String override = System.getProperty(DIRECTORY_PROPERTY);
        if (override != null && !override.isEmpty()) {
            return Paths.get(override, KEY_FILE);
        }
        String home = System.getProperty("user.home");
        if (home == null || home.isEmpty()) {
            return null;
        }
        Path directory = Paths.get(home, DIRECTORY);
        // Some launchers leave the home folder as "?", which would put the key next to the game.
        return directory.isAbsolute() ? directory.resolve(KEY_FILE) : null;
    }
}
