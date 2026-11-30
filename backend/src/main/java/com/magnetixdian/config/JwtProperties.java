package com.magnetixdian.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Propiedades de JWT (secret, expiración, rotación de claves) cargadas desde application.yml.
 * Soporta múltiples claves para rotación sin downtime:
 * - secret: clave primaria (base64)
 * - key-id: identificador de la clave primaria
 * - extra-keys: mapa keyId -> base64 secret para claves adicionales
 */
@ConfigurationProperties(prefix = "magnetixdian.jwt")
public record JwtProperties(
        String secret,
        String keyId,
        long expirationMs,
        long refreshExpirationMs,
        Map<String, String> extraKeys
) {

    public byte[] secretBytes() {
        return Base64.getDecoder().decode(secret);
    }

    public String primaryKeyId() {
        return keyId != null ? keyId : "primary";
    }

    public Map<String, byte[]> allKeys() {
        Map<String, byte[]> keys = new java.util.LinkedHashMap<>();
        keys.put(primaryKeyId(), secretBytes());
        if (extraKeys != null) {
            keys.putAll(extraKeys.entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> Base64.getDecoder().decode(e.getValue())
                    )));
        }
        return keys;
    }

    public List<String> allKeyIds() {
        return List.copyOf(allKeys().keySet());
    }
}