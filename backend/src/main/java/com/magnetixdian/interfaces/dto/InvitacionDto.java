package com.magnetixdian.interfaces.dto;

import java.time.OffsetDateTime;

public record InvitacionDto(
        Long id,
        String tokenHash,
        String email,
        String rol,
        String estado,
        OffsetDateTime createdAt,
        OffsetDateTime actualizadoEn,
        OffsetDateTime expiraEn
) {}