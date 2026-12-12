package com.magnetixdian.seguridad;

import com.magnetixdian.application.JwtService;
import com.magnetixdian.config.JwtProperties;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    @Test
    void emiteYValidaTokenConKidPrincipal() {
        JwtService service = new JwtService(propiedades(clave(1), "primary", "{}"));

        String token = service.generarAccessToken("admin", List.of("ROLE_ADMIN"), 1L);

        assertEquals("primary", service.extraerKeyId(token));
        assertEquals("admin", service.extraerUsername(token));
        assertTrue(service.esValido(token, "admin"));
    }

    @Test
    void validaTokenFirmadoConClaveSecundariaTrasRotacion() {
        String secret = clave(1);
        JwtService anterior = new JwtService(propiedades(secret, "primary", "{}"));
        String tokenAnterior = anterior.generarAccessToken("admin", List.of("ROLE_ADMIN"), 1L);

        JwtService rotado = new JwtService(propiedades(clave(2), "v1",
                "{\"primary\":\"" + secret + "\"}"));

        assertEquals("primary", rotado.extraerKeyId(tokenAnterior));
        assertTrue(rotado.esValido(tokenAnterior, "admin"));

        String tokenNuevo = rotado.generarAccessToken("admin", List.of("ROLE_ADMIN"), 1L);
        assertEquals("v1", rotado.extraerKeyId(tokenNuevo));
        assertTrue(rotado.esValido(tokenNuevo, "admin"));
    }

    private static JwtProperties propiedades(String secret, String keyId, String extraKeys) {
        return new JwtProperties(secret, keyId, 60_000L, 120_000L, extraKeys);
    }

    private static String clave(int relleno) {
        byte[] bytes = new byte[64];
        Arrays.fill(bytes, (byte) relleno);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
