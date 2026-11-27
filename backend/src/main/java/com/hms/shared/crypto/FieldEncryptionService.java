package com.hms.shared.crypto;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class FieldEncryptionService {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final CryptoProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, SecretKey> keyRing = new ConcurrentHashMap<>();

    @PostConstruct
    void initKeys() {
        properties.getAesKeys().forEach((version, base64Key) -> {
            byte[] decoded = Base64.getDecoder().decode(base64Key);
            if (decoded.length != 32) {
                throw new IllegalStateException("AES key '" + version + "' must be 32 bytes (256-bit)");
            }
            keyRing.put(version, new SecretKeySpec(decoded, "AES"));
        });
        if (!keyRing.containsKey(properties.getActiveKeyVersion())) {
            throw new IllegalStateException("Active AES key version missing: " + properties.getActiveKeyVersion());
        }
    }

    public byte[] encrypt(String plaintext, Long orgId, String aadContext) {
        if (plaintext == null) {
            return null;
        }
        String version = properties.getActiveKeyVersion();
        SecretKey key = keyRing.get(version);
        byte[] iv = new byte[IV_LENGTH_BYTES];
        secureRandom.nextBytes(iv);

        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            cipher.updateAAD(buildAad(orgId, aadContext));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + encrypted.length);
            buffer.put(iv);
            buffer.put(encrypted);

            String payload = version + ":" + Base64.getEncoder().encodeToString(buffer.array());
            return payload.getBytes(StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to encrypt sensitive field", ex);
        }
    }

    public String decrypt(byte[] cipherBytes, Long orgId, String aadContext) {
        if (cipherBytes == null || cipherBytes.length == 0) {
            return null;
        }
        String packed = new String(cipherBytes, StandardCharsets.UTF_8);
        int sepIdx = packed.indexOf(':');
        if (sepIdx <= 0) {
            throw new IllegalStateException("Invalid encrypted payload format");
        }
        String version = packed.substring(0, sepIdx);
        SecretKey key = keyRing.get(version);
        if (key == null) {
            throw new IllegalStateException("Unknown encryption key version: " + version);
        }

        byte[] raw = Base64.getDecoder().decode(packed.substring(sepIdx + 1));
        ByteBuffer buffer = ByteBuffer.wrap(raw);
        byte[] iv = new byte[IV_LENGTH_BYTES];
        buffer.get(iv);
        byte[] encrypted = new byte[buffer.remaining()];
        buffer.get(encrypted);

        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            cipher.updateAAD(buildAad(orgId, aadContext));
            byte[] plain = cipher.doFinal(encrypted);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to decrypt or authenticate sensitive field", ex);
        }
    }

    private byte[] buildAad(Long orgId, String aadContext) {
        return (orgId + ":" + aadContext).getBytes(StandardCharsets.UTF_8);
    }
}
