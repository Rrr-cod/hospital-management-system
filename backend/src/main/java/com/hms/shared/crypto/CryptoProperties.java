package com.hms.shared.crypto;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@ConfigurationProperties(prefix = "hms.security.crypto")
public class CryptoProperties {
    private String activeKeyVersion = "v1";
    private Map<String, String> aesKeys = new HashMap<>();
    private String hmacPepper;
}
