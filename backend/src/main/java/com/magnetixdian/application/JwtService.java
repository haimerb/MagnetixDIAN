package com.magnetixdian.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.magnetixdian.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Emisión y validación de tokens JWT (access + refresh) con soporte para rotación de claves.
 * Incluye el username, los roles y un identificador único (jti) en los claims.
 * El header 'kid' (Key ID) identifica qué clave se usó para firmar.
 */
@Service
public class JwtService {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final JwtProperties properties;
    private final Map<String, SecretKey> keys;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.keys = properties.allKeys().entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> Keys.hmacShaKeyFor(e.getValue())
                ));
    }

    public String generarAccessToken(String username, List<String> roles, Long empresaActualId) {
        return construir(username, roles, properties.expirationMs(), UUID.randomUUID().toString(), empresaActualId);
    }

    public String generarRefreshToken(String username, String jti) {
        return construir(username, List.of(), properties.refreshExpirationMs(), jti, null);
    }

    private String construir(String username, List<String> roles, long expMs, String jti, Long empresaActualId) {
        Date ahora = new Date();
        Date expiracion = new Date(ahora.getTime() + expMs);
        String kid = properties.primaryKeyId();
        Map<String, Object> claims = new java.util.HashMap<>();
        claims.put("roles", roles);
        if (empresaActualId != null) {
            claims.put("empresaActualId", empresaActualId);
        }
        return Jwts.builder()
                .id(jti)
                .subject(username)
                .claims(claims)
                .issuedAt(ahora)
                .expiration(expiracion)
                .header().add("kid", kid).and()
                .signWith(keys.get(kid))
                .compact();
    }

    public String extraerUsername(String token) {
        return claims(token).getSubject();
    }

    public String extraerJti(String token) {
        return claims(token).getId();
    }

    @SuppressWarnings("unchecked")
    public List<String> extraerRoles(String token) {
        Object roles = claims(token).get("roles");
        return roles instanceof List<?> lista
                ? lista.stream().map(String::valueOf).toList()
                : List.of();
    }

    public Long extraerEmpresaActualId(String token) {
        Object empresaId = claims(token).get("empresaActualId");
        if (empresaId instanceof Number) {
            return ((Number) empresaId).longValue();
        }
        if (empresaId instanceof String) {
            try {
                return Long.valueOf((String) empresaId);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    public String extraerKeyId(String token) {
        try {
            String header = token.split("\\.", 2)[0];
            JsonNode json = MAPPER.readTree(Base64.getUrlDecoder().decode(header));
            JsonNode kid = json.get("kid");
            return kid != null && !kid.isNull() ? kid.asText() : properties.primaryKeyId();
        } catch (Exception ex) {
            return properties.primaryKeyId();
        }
    }

    public boolean esValido(String token, String username) {
        Claims claims = claims(token);
        return claims.getSubject().equals(username) && claims.getExpiration().after(new Date());
    }

    public long refreshExpirationMs() {
        return properties.refreshExpirationMs();
    }

    private Claims claims(String token) {
        String kid = extraerKeyId(token);
        SecretKey key = keys.get(kid);
        if (key == null) {
            throw new IllegalArgumentException("Clave JWT no encontrada para kid: " + kid);
        }
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public List<String> allKeyIds() {
        return properties.allKeyIds();
    }
}
