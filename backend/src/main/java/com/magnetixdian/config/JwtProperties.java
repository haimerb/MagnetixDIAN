package com.magnetixdian.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Propiedades de JWT (secret, expiración, rotación de claves) cargadas desde application.yml.
 * Soporta múltiples claves para rotación sin downtime:
 * - secret: clave primaria (base64)
 * - key-id: identificador de la clave primaria
 * - extra-keys: JSON objeto con claves adicionales keyId -> base64 secret (ej. {"v1":"BASE64"})
 */
@ConfigurationProperties(prefix = "magnetixdian.jwt")
public record JwtProperties(
        String secret,
        String keyId,
        long expirationMs,
        long refreshExpirationMs,
        String extraKeys
) {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public byte[] secretBytes() {
        return Base64.getDecoder().decode(secret);
    }

    public String primaryKeyId() {
        return keyId != null ? keyId : "primary";
    }

    public Map<String, byte[]> allKeys() {
        Map<String, byte[]> keys = new LinkedHashMap<>();
        keys.put(primaryKeyId(), secretBytes());
        for (Map.Entry<String, String> entry : parseExtraKeys().entrySet()) {
            keys.put(entry.getKey(), Base64.getDecoder().decode(entry.getValue()));
        }
        return keys;
    }

    public List<String> allKeyIds() {
        return List.copyOf(allKeys().keySet());
    }

    private Map<String, String> parseExtraKeys() {
        if (extraKeys == null || extraKeys.isBlank() || "{}".equals(extraKeys.trim())) {
            return Map.of();
        }
        try {
            return MAPPER.readValue(extraKeys, new TypeReference<Map<String, String>>() { });
        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Formato inválido de magnetixdian.jwt.extra-keys: se espera un JSON objeto {keyId:base64}", ex);
        }
    }
}
