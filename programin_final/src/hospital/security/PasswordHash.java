package hospital.security;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.GeneralSecurityException;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordHash {

    private static final int ITERATIONS = 600000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    private final String encoded;

    private PasswordHash(String encoded) { this.encoded = encoded; }
    public String encode() { return encoded; }

    public static PasswordHash decode(String value) {
        String[] parts = value.split(":", -1);
        if (parts.length != 2 || Base64.getDecoder().decode(parts[0]).length != SALT_LENGTH
                || Base64.getDecoder().decode(parts[1]).length != KEY_LENGTH / 8)
            throw new IllegalArgumentException("Invalid stored credential");
        return new PasswordHash(value);
    }

    public static String hashPassword(String password) {

        if (password == null || password.isBlank()) {

            throw new IllegalArgumentException(
                    "Password cannot be empty."
            );
        }

        byte[] salt = new byte[SALT_LENGTH];

        SecureRandom random = new SecureRandom();

        random.nextBytes(salt);

        byte[] hash = generateHash(password, salt);

        return Base64.getEncoder().encodeToString(salt)
                + ":"
                + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verifyPassword(
            String password, String storedHash) {

        if (password == null || storedHash == null) {
            return false;
        }

        String[] parts = storedHash.split(":");

        if (parts.length != 2) {
            return false;
        }

        try {

            byte[] salt =
                    Base64.getDecoder().decode(parts[0]);

            byte[] originalHash =
                    Base64.getDecoder().decode(parts[1]);

            if (salt.length != SALT_LENGTH ||
                    originalHash.length != KEY_LENGTH / 8) {
                return false;
            }

            byte[] candidateHash =
                    generateHash(password, salt);

            return MessageDigest.isEqual(
                    originalHash, candidateHash
            );

        } catch (IllegalArgumentException e) {

            return false;
        }
    }

    private static byte[] generateHash(
            String password, byte[] salt) {

        PBEKeySpec specification = new PBEKeySpec(
                password.toCharArray(),
                salt,
                ITERATIONS,
                KEY_LENGTH
        );

        try {

            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256"
                    );

            return factory.generateSecret(
                    specification
            ).getEncoded();

        } catch (GeneralSecurityException e) {

            throw new IllegalStateException(
                    "Password hashing failed.", e
            );

        } finally {

            specification.clearPassword();
        }
    }
}