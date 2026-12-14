package com.example.exam.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Arrays;

public final class PasswordUtil {
    private static final int ITERATIONS = 120_000;
    private PasswordUtil() {}
    public static String hash(String password) {
        byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt);
        byte[] derived = derive(password.toCharArray(), salt);
        return ITERATIONS + ":" + Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(derived);
    }
    public static boolean verify(String password, String encoded) {
        try {
            String[] parts = encoded.split(":"); int rounds = Integer.parseInt(parts[0]);
            byte[] salt = Base64.getDecoder().decode(parts[1]); byte[] expected = Base64.getDecoder().decode(parts[2]);
            byte[] actual = derive(password.toCharArray(), salt, rounds);
            return java.security.MessageDigest.isEqual(expected, actual);
        } catch (RuntimeException ex) { return false; }
    }
    private static byte[] derive(char[] password, byte[] salt) { return derive(password, salt, ITERATIONS); }
    private static byte[] derive(char[] password, byte[] salt, int rounds) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, rounds, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (Exception ex) { throw new IllegalStateException("Password hashing unavailable", ex); }
        finally { spec.clearPassword(); Arrays.fill(password, '\0'); }
    }
}
