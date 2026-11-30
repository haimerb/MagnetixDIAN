package com.magnetixdian.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Tests de integración para RateLimitFilter.
 * Verifica el límite de peticiones por IP en endpoints de autenticación.
 */
class RateLimitFilterIntegrationTest {

    private RateLimitFilter filtro;
    private FilterChain filterChain;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        filtro = new RateLimitFilter();
        filterChain = mock(FilterChain.class);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    @AfterEach
    void tearDown() {
        // Limpiar el estado interno del filtro entre tests
        // Usamos reflexión para acceder a ambos mapas de peticiones
        try {
            var field1 = RateLimitFilter.class.getDeclaredField("peticiones");
            field1.setAccessible(true);
            @SuppressWarnings("unchecked")
            var peticiones = (java.util.Map<String, java.util.Deque<java.time.Instant>>) field1.get(filtro);
            peticiones.clear();

            var field2 = RateLimitFilter.class.getDeclaredField("registros");
            field2.setAccessible(true);
            @SuppressWarnings("unchecked")
            var registros = (java.util.Map<String, java.util.Deque<java.time.Instant>>) field2.get(filtro);
            registros.clear();
        } catch (Exception ignored) {
        }
    }

    @Test
    void opcionesPermitidasSinLímite() throws Exception {
        request.setRequestURI("/api/auth/login");
        request.setMethod("OPTIONS");

        filtro.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void rutasFueraDeAuthPasanSinLímite() throws Exception {
        request.setRequestURI("/api/planes");
        request.setMethod("GET");

        filtro.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void loginPermiteHastaLimite() throws Exception {
        request.setRequestURI("/api/auth/login");
        request.setMethod("POST");
        request.setRemoteAddr("192.168.1.100");

        // Hacer 20 peticiones (límite por defecto)
        for (int i = 0; i < 20; i++) {
            response = new MockHttpServletResponse();
            filtro.doFilter(request, response, filterChain);
            assertEquals(200, response.getStatus(), "Petición " + (i + 1) + " debería ser permitida");
        }
    }

    @Test
    void loginBloqueaDespuesDeLimite() throws Exception {
        request.setRequestURI("/api/auth/login");
        request.setMethod("POST");
        request.setRemoteAddr("192.168.1.101");

        // Hacer 20 peticiones permitidas
        for (int i = 0; i < 20; i++) {
            response = new MockHttpServletResponse();
            filtro.doFilter(request, response, filterChain);
            assertEquals(200, response.getStatus());
        }

        // La 21ª debe ser bloqueada (429)
        response = new MockHttpServletResponse();
        filtro.doFilter(request, response, filterChain);

        assertEquals(429, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));
        String contenido = response.getContentAsString();
        assertTrue(contenido.contains("Too Many Requests"));
        assertTrue(contenido.contains("Demasiadas solicitudes"));
    }

    @Test
    void registroTieneLimiteDistinto() throws Exception {
        request.setRequestURI("/api/auth/registro");
        request.setMethod("POST");
        request.setRemoteAddr("192.168.1.102");

        // Límite de registro es 5 peticiones cada 10 minutos
        for (int i = 0; i < 5; i++) {
            response = new MockHttpServletResponse();
            filtro.doFilter(request, response, filterChain);
            assertEquals(200, response.getStatus(), "Petición de registro " + (i + 1) + " debería ser permitida");
        }

        // La 6ª debe ser bloqueada
        response = new MockHttpServletResponse();
        filtro.doFilter(request, response, filterChain);

        assertEquals(429, response.getStatus());
        assertTrue(response.getContentAsString().contains("Too Many Requests"));
    }

    @Test
    void ipsDiferentesTienenContadoresSeparados() throws Exception {
        request.setRequestURI("/api/auth/login");
        request.setMethod("POST");

        // IP 1: 20 peticiones
        request.setRemoteAddr("10.0.0.1");
        for (int i = 0; i < 20; i++) {
            response = new MockHttpServletResponse();
            filtro.doFilter(request, response, filterChain);
            assertEquals(200, response.getStatus());
        }

        // IP 2: debería poder hacer peticiones
        request.setRemoteAddr("10.0.0.2");
        response = new MockHttpServletResponse();
        filtro.doFilter(request, response, filterChain);
        assertEquals(200, response.getStatus());

        // IP 1: ahora bloqueada
        request.setRemoteAddr("10.0.0.1");
        response = new MockHttpServletResponse();
        filtro.doFilter(request, response, filterChain);
        assertEquals(429, response.getStatus());
    }

    @Test
    void xForwardedForSeUsaParaIP() throws Exception {
        request.setRequestURI("/api/auth/login");
        request.setMethod("POST");
        request.setRemoteAddr("192.168.1.1");
        request.addHeader("X-Forwarded-For", "203.0.113.195, 70.41.3.18");

        // Hacer 20 peticiones con X-Forwarded-For
        for (int i = 0; i < 20; i++) {
            response = new MockHttpServletResponse();
            filtro.doFilter(request, response, filterChain);
            assertEquals(200, response.getStatus());
        }

        // La 21ª con misma IP forwarded debe ser bloqueada
        response = new MockHttpServletResponse();
        filtro.doFilter(request, response, filterChain);
        assertEquals(429, response.getStatus());

        // IP distinta en X-Forwarded-For debería permitir (reemplazar header)
        request.removeHeader("X-Forwarded-For");
        request.addHeader("X-Forwarded-For", "198.51.100.1");
        response = new MockHttpServletResponse();
        filtro.doFilter(request, response, filterChain);
        assertEquals(200, response.getStatus());
    }

    private static void assertTrue(boolean condition) {
        if (!condition) throw new AssertionError("Expected condition to be true");
    }
}