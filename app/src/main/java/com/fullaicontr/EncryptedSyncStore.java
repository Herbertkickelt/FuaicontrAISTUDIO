package com.fullaicontr;

import android.util.Base64;
import java.nio.charset.StandardCharsets;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;

/** AES-256-GCM encryption with PBKDF2 key derivation for secure device sync backups (g20). */
public final class EncryptedSyncStore {
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int TAG_LENGTH_BIT = 128;
    private static final int IV_LENGTH_BYTE = 12;
    private static final int SALT_LENGTH_BYTE = 16;
    private static final int ITERATION_COUNT = 10000;
    private static final int KEY_LENGTH_BIT = 256;

    private EncryptedSyncStore() { }

    public static String encrypt(String plaintext, String password) throws Exception {
        if (plaintext == null) plaintext = "";
        if (password == null || password.isEmpty()) throw new IllegalArgumentException("Passwort erforderlich");

        byte[] salt = new byte[SALT_LENGTH_BYTE];
        new SecureRandom().nextBytes(salt);
        byte[] iv = new byte[IV_LENGTH_BYTE];
        new SecureRandom().nextBytes(iv);

        SecretKey key = deriveKey(password, salt);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        GCMParameterSpec spec = new GCMParameterSpec(TAG_LENGTH_BIT, iv);
        cipher.init(Cipher.ENCRYPT_MODE, key, spec);

        byte[] cipherText = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
        byte[] payload = new byte[salt.length + iv.length + cipherText.length];
        System.arraycopy(salt, 0, payload, 0, salt.length);
        System.arraycopy(iv, 0, payload, salt.length, iv.length);
        System.arraycopy(cipherText, 0, payload, salt.length + iv.length, cipherText.length);

        return Base64.encodeToString(payload, Base64.NO_WRAP);
    }

    public static String decrypt(String base64Payload, String password) throws Exception {
        if (base64Payload == null || base64Payload.isEmpty()) return "";
        if (password == null || password.isEmpty()) throw new IllegalArgumentException("Passwort erforderlich");

        byte[] payload = Base64.decode(base64Payload, Base64.NO_WRAP);
        if (payload.length < SALT_LENGTH_BYTE + IV_LENGTH_BYTE + 1) {
            throw new IllegalArgumentException("Ungültiges Verschlüsselungsformat");
        }

        byte[] salt = new byte[SALT_LENGTH_BYTE];
        byte[] iv = new byte[IV_LENGTH_BYTE];
        byte[] cipherText = new byte[payload.length - SALT_LENGTH_BYTE - IV_LENGTH_BYTE];

        System.arraycopy(payload, 0, salt, 0, salt.length);
        System.arraycopy(payload, salt.length, iv, 0, iv.length);
        System.arraycopy(payload, salt.length + iv.length, cipherText, 0, cipherText.length);

        SecretKey key = deriveKey(password, salt);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        GCMParameterSpec spec = new GCMParameterSpec(TAG_LENGTH_BIT, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        byte[] plainBytes = cipher.doFinal(cipherText);
        return new String(plainBytes, StandardCharsets.UTF_8);
    }

    private static SecretKey deriveKey(String password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATION_COUNT, KEY_LENGTH_BIT);
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] derived = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(derived, "AES");
    }
}
