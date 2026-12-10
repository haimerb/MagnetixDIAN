package com.magnetixdian.interfaces.dto;

public record CambiarEmpresaResponseDto(
        String accessToken,
        String refreshToken,
        String username,
        java.util.List<String> roles,
        Long empresaActualId
) {}