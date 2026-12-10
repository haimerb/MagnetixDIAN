package com.magnetixdian.interfaces.dto;

import java.util.List;

/**
 * Perfil del usuario autenticado (GET /api/auth/me): datos de la sesión y
 * las empresas a las que tiene acceso.
 */
public record PerfilUsuarioDto(
        Long id,
        String username,
        String nombre,
        String email,
        List<String> roles,
        Long empresaId,
        String empresaNit,
        String empresaRazonSocial,
        List<EmpresaAccesoDto> empresas,
        Long empresaActualId
) {

    public record EmpresaAccesoDto(
            Long id,
            String nit,
            String razonSocial,
            String rolEmpresa,
            boolean esPrincipal
    ) {}
}