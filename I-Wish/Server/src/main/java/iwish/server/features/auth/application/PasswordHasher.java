package iwish.server.features.auth.application;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.Objects;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hashes and verifies passwords using salted PBKDF2-HMAC-SHA256 in the format
 * {@code pbkdf2-sha256:<iterations>:<saltBase64>:<hashBase64>}.
 */
public final class PasswordHasher {

    public static final String PREFIX = "pbkdf2-sha256";
    public static final int DEFAULT_ITERATIONS = 120_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private final SecureRandom random = new SecureRandom();
    private final int iterations;

    public PasswordHasher() {
        this(DEFAULT_ITERATIONS);
    }

    public PasswordHasher(int iterations) {
        if (iterations < 10_000) {
            throw new IllegalArgumentException("PBKDF2 iteration count is too low: " + iterations);
        }
        this.iterations = iterations;
    }

    /**
     * Generates a random salt and returns the encoded PBKDF2-HMAC-SHA256 hash string.
     */
    public String hash(String password) {
        Objects.requireNonNull(password, "password");
        if (password.isEmpty()) {
            throw new IllegalArgumentException("Password must not be empty");
        }
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] derived = pbkdf2(password.toCharArray(), salt, iterations, KEY_BITS);
        Base64.Encoder encoder = Base64.getEncoder();
        return PREFIX + ":" + iterations + ":" + encoder.encodeToString(salt) + ":" + encoder.encodeToString(derived);
    }

    /**
     * Constant-time verification of a plaintext password against a stored PBKDF2 hash string.
     */
    public boolean verify(String password, String storedHash) {
        if (password == null || storedHash == null || storedHash.isBlank()) {
            return false;
        }
        String[] parts = storedHash.split(":", -1);
        if (parts.length != 4 || !PREFIX.equals(parts[0])) {
            return false;
        }
        int storedIterations;
        byte[] salt;
        byte[] expectedHash;
        try {
            storedIterations = Integer.parseInt(parts[1]);
            if (storedIterations <= 0) {
                return false;
            }
            Base64.Decoder decoder = Base64.getDecoder();
            salt = decoder.decode(parts[2]);
            expectedHash = decoder.decode(parts[3]);
            if (salt.length == 0 || expectedHash.length == 0) {
                return false;
            }
        } catch (IllegalArgumentException ex) {
            return false;
        }

        byte[] actualHash = pbkdf2(password.toCharArray(), salt, storedIterations, expectedHash.length * 8);
        return MessageDigest.isEqual(expectedHash, actualHash);
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations, int keyBits) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyBits);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            return factory.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 unavailable", ex);
        } finally {
            spec.clearPassword();
        }
    }
}
