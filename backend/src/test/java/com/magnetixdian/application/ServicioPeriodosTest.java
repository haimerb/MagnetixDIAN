package com.magnetixdian.application;

import com.magnetixdian.interfaces.dto.SolicitudPeriodoDto;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServicioPeriodosTest {

    @Test
    void rechazaReaperturaYRegistraAuditoria() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AuditoriaService auditoria = mock(AuditoriaService.class);
        when(jdbc.queryForObject(anyString(), eq(String.class), any(Object[].class)))
                .thenReturn("CERRADO");
        ServicioPeriodos servicio = new ServicioPeriodos(jdbc, auditoria);

        assertThrows(IllegalArgumentException.class, () -> servicio.crear(1L,
                new SolicitudPeriodoDto(2026, 3,
                        LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31))));

        verify(auditoria).registrarEnEmpresa(eq(1L), isNull(),
                eq("PERIODO_REAPERTURA_RECHAZADA"), eq("periodo_contable"), isNull(),
                eq("anio=2026, mes=3"));
    }
}
