package com.nicabstation.inventory.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class InventoryCryptoService {

    private final SecretKeySpec encryptionKey;
    private final SecretKeySpec hmacKey;

    private final SecureRandom secureRandom = new SecureRandom();

    public InventoryCryptoService(
            @Value("${nicab.inventory.encryption-key}")
            String encryptionSecret,

            @Value("${nicab.inventory.hmac-key}")
            String hmacSecret
    ) {
        byte[] aes = Base64.getDecoder().decode(encryptionSecret);
        byte[] hmac = Base64.getDecoder().decode(hmacSecret);

        if (aes.length != 32 || hmac.length != 32) {
            throw new IllegalArgumentException(
                    "Inventory keys must be 256-bit"
            );
        }

        if (MessageDigest.isEqual(aes, hmac)) {
            throw new IllegalArgumentException(
                    "Inventory keys must be different"
            );
        }

        this.encryptionKey = new SecretKeySpec(aes, "AES");
        this.hmacKey = new SecretKeySpec(hmac, "HmacSHA256");
    }

    public String encrypt(
            Long listingId,
            String fingerprint,
            String code
    ) {
        try {
            byte[] iv = new byte[12];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(
                    "AES/GCM/NoPadding"
            );

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    encryptionKey,
                    new GCMParameterSpec(128, iv)
            );

            cipher.updateAAD(
                    (listingId + ":" + fingerprint)
                            .getBytes(StandardCharsets.UTF_8)
            );

            byte[] encrypted = cipher.doFinal(
                    code.getBytes(StandardCharsets.UTF_8)
            );

            byte[] payload = ByteBuffer
                    .allocate(iv.length + encrypted.length)
                    .put(iv)
                    .put(encrypted)
                    .array();

            return "v1:" + Base64.getEncoder()
                    .encodeToString(payload);

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "Inventory encryption failed", e
            );
        }
    }

    public String fingerprint(Long productId, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(hmacKey);

            byte[] hash = mac.doFinal(
                    (productId + ":" + code)
                            .getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "Inventory fingerprint failed", e
            );
        }
    }

    public String decrypt(
            Long listingId,
            String fingerprint,
            String encryptedCode
    ) {

        try {
            if (!encryptedCode.startsWith("v1:")) {
                throw new IllegalArgumentException(
                        "Unsupported encryption version"
                );
            }

            byte[] payload = Base64.getDecoder()
                    .decode(encryptedCode.substring(3));

            if (payload.length < 28) {
                throw new IllegalArgumentException(
                        "Invalid encrypted payload"
                );
            }

            byte[] iv = Arrays.copyOfRange(
                    payload,
                    0,
                    12
            );

            byte[] ciphertext = Arrays.copyOfRange(
                    payload,
                    12,
                    payload.length
            );

            Cipher cipher = Cipher.getInstance(
                    "AES/GCM/NoPadding"
            );

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    encryptionKey,
                    new GCMParameterSpec(128, iv)
            );

            cipher.updateAAD(
                    (listingId + ":" + fingerprint)
                            .getBytes(StandardCharsets.UTF_8)
            );

            byte[] decrypted = cipher.doFinal(ciphertext);

            return new String(
                    decrypted,
                    StandardCharsets.UTF_8
            );

        } catch (
                GeneralSecurityException |
                IllegalArgumentException e
        ) {
            throw new IllegalStateException(
                    "Inventory decryption failed", e
            );
        }
    }
}
