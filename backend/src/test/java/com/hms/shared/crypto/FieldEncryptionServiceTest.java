package com.hms.shared.crypto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FieldEncryptionServiceTest {

    private FieldEncryptionService encryptionService;
    private BlindIndexService blindIndexService;

    @BeforeEach
    void setUp() {
        CryptoProperties props = new CryptoProperties();
        props.setActiveKeyVersion("v1");
        props.setAesKeys(Map.of("v1", Base64.getEncoder().encodeToString("0123456789ABCDEF0123456789ABCDEF".getBytes())));
        props.setHmacPepper(Base64.getEncoder().encodeToString("FEDCBA9876543210FEDCBA9876543210".getBytes()));

        encryptionService = new FieldEncryptionService(props);
        encryptionService.initKeys();

        blindIndexService = new BlindIndexService(props);
        blindIndexService.init();
    }

    @Test
    void encryptAndDecryptShouldRoundTripAndEnforceTenantAad() {
        byte[] cipher = encryptionService.encrypt("9823012345", 10L, "patients.phone");

        assertThat(new String(cipher)).startsWith("v1:");
        assertThat(encryptionService.decrypt(cipher, 10L, "patients.phone")).isEqualTo("9823012345");

        // Cross-tenant or cross-column AAD tampering must fail GCM authentication
        assertThatThrownBy(() -> encryptionService.decrypt(cipher, 99L, "patients.phone"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> encryptionService.decrypt(cipher, 10L, "users.phone"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void blindIndexShouldNormalizeIndianPhonesAndIsolateByTenant() {
        String h1 = blindIndexService.hashPhone(1L, "+91 98230-12345");
        String h2 = blindIndexService.hashPhone(1L, "9823012345");
        String hOtherTenant = blindIndexService.hashPhone(2L, "9823012345");

        assertThat(h1).hasSize(64).isEqualTo(h2);
        assertThat(h1).isNotEqualTo(hOtherTenant);
    }
}
