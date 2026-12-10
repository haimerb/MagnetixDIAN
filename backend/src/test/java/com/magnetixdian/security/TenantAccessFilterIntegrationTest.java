package com.magnetixdian.security;

import com.magnetixdian.application.AuthService;
import com.magnetixdian.interfaces.dto.PerfilUsuarioDto;
import com.magnetixdian.interfaces.dto.PerfilUsuarioDto.EmpresaAccesoDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests de integración para TenantAccessFilter.
 * Verifica el aislamiento de empresas (tenant isolation) a nivel de filtro.
 */
class TenantAccessFilterIntegrationTest {

    private AuthService authService;
    private TenantAccessFilter filtro;
    private FilterChain filterChain;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        filtro = new TenantAccessFilter(new AutorizacionEmpresa(authService));
        filterChain = mock(FilterChain.class);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("usuario@test.com");

        // Configurar tenant-filter-enabled=true para los tests
        filtro = new TenantAccessFilter(new AutorizacionEmpresa(authService)) {
            @Override
            protected void doFilterInternal(jakarta.servlet.http.HttpServletRequest request,
                                             jakarta.servlet.http.HttpServletResponse response,
                                             FilterChain filterChain) throws jakarta.servlet.ServletException, IOException {
                // Override to set enabled=true for testing
                try {
                    var field = TenantAccessFilter.class.getDeclaredField("enabled");
                    field.setAccessible(true);
                    field.set(this, true);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                super.doFilterInternal(request, response, filterChain);
            }
        };
    }

    private void perfil(Long empresaId, java.util.List<String> roles) {
        when(authService.perfil("usuario@test.com"))
                .thenReturn(new PerfilUsuarioDto(1L, "usuario@test.com", "Usuario Test", "u@test.co", roles, empresaId, "900", "Empresa Test", List.of(), empresaId));
    }

    private void setupSecurityContext() {
        SecurityContext context = new SecurityContextImpl(authentication);
        SecurityContextHolder.setContext(context);
    }

    private void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void adminAccedeACualquierEmpresa() throws Exception {
        perfil(null, java.util.List.of("ROLE_ADMIN"));
        setupSecurityContext();

        request.setRequestURI("/api/empresas/99/facturas");
        request.setMethod("GET");

        filtro.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        clearSecurityContext();
    }

    @Test
    void usuarioAccedeASuPropiaEmpresa() throws Exception {
        perfil(5L, java.util.List.of("ROLE_CLIENTE"));
        setupSecurityContext();

        request.setRequestURI("/api/empresas/5/facturas");
        request.setMethod("GET");

        filtro.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        clearSecurityContext();
    }

    @Test
    void usuarioNoAccedeAOtraEmpresa() throws Exception {
        perfil(5L, java.util.List.of("ROLE_CLIENTE"));
        setupSecurityContext();

        request.setRequestURI("/api/empresas/6/facturas");
        request.setMethod("GET");

        filtro.doFilter(request, response, filterChain);

        assertEquals(403, response.getStatus());
        clearSecurityContext();
    }

    @Test
    void usuarioSinEmpresaNoAccede() throws Exception {
        perfil(null, java.util.List.of("ROLE_CONTADOR"));
        setupSecurityContext();

        request.setRequestURI("/api/empresas/1/facturas");
        request.setMethod("GET");

        filtro.doFilter(request, response, filterChain);

        assertEquals(403, response.getStatus());
        clearSecurityContext();
    }

    @Test
    void empresaNulaEnRutaEsRechazada() throws Exception {
        perfil(1L, java.util.List.of("ROLE_CLIENTE"));
        setupSecurityContext();

        request.setRequestURI("/api/empresas/invalido/facturas");
        request.setMethod("GET");

        filtro.doFilter(request, response, filterChain);

        // Debe permitir el paso porque no coincide con el patrón /api/empresas/{id}/
        assertEquals(200, response.getStatus());
        clearSecurityContext();
    }

    @Test
    void rutasNoEmpresasPasanSinFiltro() throws Exception {
        // Sin autenticación
        clearSecurityContext();

        request.setRequestURI("/api/planes");
        request.setMethod("GET");

        filtro.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
    }

    @Test
    void filtroDeshabilitadoPermiteAcceso() throws Exception {
        // Crear filtro con enabled=false (comportamiento por defecto)
        TenantAccessFilter filtroDeshabilitado = new TenantAccessFilter(new AutorizacionEmpresa(authService));

        perfil(5L, java.util.List.of("ROLE_CLIENTE"));
        setupSecurityContext();

        request.setRequestURI("/api/empresas/999/facturas"); // Empresa distinta
        request.setMethod("GET");

        filtroDeshabilitado.doFilter(request, response, filterChain);

        // Debe permitir porque el filtro está deshabilitado
        assertEquals(200, response.getStatus());
        clearSecurityContext();
    }
}