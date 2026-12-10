package com.magnetixdian.interfaces.dto;

public record EmpresaAccesoDto(
        Long id,
        String nit,
        String razonSocial,
        String rolEmpresa,
        boolean esPrincipal
) {}