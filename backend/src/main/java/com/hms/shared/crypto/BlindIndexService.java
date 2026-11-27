package com.hms.shared.crypto;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class BlindIndexService {

    private static final String HMAC_ALGO = "HmacSHA256";

    private final CryptoProperties properties;
    private SecretKeySpec hmacKey;

    @PostConstruct
    void init() {
        byte[] keyBytes = Base64.getDecoder().decode(properties.getHmacPepper());
        if (keyBytes.length < 16) {
            throw new IllegalStateException("HMAC pepper must be at least 128 bits");
        }
        this.hmacKey = new SecretKeySpec(keyBytes, HMAC_ALGO);
    }

    public String hashEmail(Long orgId, String email) {
        if (email == null) {
            return null;
        }
        return hmac(orgId + ":email:" + email.trim().toLowerCase(Locale.ROOT));
    }

    public String hashPhone(Long orgId, String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.length() > 10 && digits.startsWith("91")) {
            digits = digits.substring(digits.length() - 10);
        }
        return hmac(orgId + ":phone:" + digits);
    }

    public String hashRaw(String value) {
        return hmac(value);
    }

    private String hmac(String input) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(hmacKey);
            byte[] digest = mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to compute HMAC blind index", ex);
        }
    }
}
