package com.magnetixdian.application;

import com.magnetixdian.interfaces.dto.PeriodoContableDto;
import com.magnetixdian.interfaces.dto.MovimientoContableDto;
import com.magnetixdian.interfaces.dto.SolicitudPeriodoDto;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ServicioPeriodos {

    private final JdbcTemplate jdbc;
    private final AuditoriaService auditoria;

    public ServicioPeriodos(JdbcTemplate jdbc, AuditoriaService auditoria) {
        this.jdbc = jdbc;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<PeriodoContableDto> listar(Long empresaId) {
        return jdbc.query("""
                SELECT id, anio, mes, fecha_desde, fecha_hasta, estado
                FROM periodo_contable WHERE empresa_id = ?
                ORDER BY anio, mes
                """, (rs, fila) -> new PeriodoContableDto(
                rs.getLong("id"), rs.getInt("anio"), rs.getInt("mes"),
                rs.getDate("fecha_desde").toLocalDate(), rs.getDate("fecha_hasta").toLocalDate(),
                rs.getString("estado")), empresaId);
    }

    public PeriodoContableDto crear(Long empresaId, SolicitudPeriodoDto solicitud) {
        validar(solicitud);
        String estadoExistente = null;
        try {
            estadoExistente = jdbc.queryForObject("""
                    SELECT estado FROM periodo_contable WHERE empresa_id = ? AND anio = ? AND mes = ?
                    """, String.class, empresaId, solicitud.anio(), solicitud.mes());
        } catch (EmptyResultDataAccessException ignored) {
        }
        if ("CERRADO".equals(estadoExistente)) {
            auditoria.registrarEnEmpresa(empresaId, AuditoriaService.usuarioActual(),
                    "PERIODO_REAPERTURA_RECHAZADA", "periodo_contable", null,
                    "anio=" + solicitud.anio() + ", mes=" + solicitud.mes());
            throw new IllegalArgumentException("El periodo contable ya está cerrado y no se puede reabrir.");
        }
        jdbc.update("""
                INSERT INTO periodo_contable (empresa_id, anio, mes, fecha_desde, fecha_hasta, estado)
                VALUES (?, ?, ?, ?, ?, 'ABIERTO')
                ON CONFLICT (empresa_id, anio, mes) DO UPDATE
                SET fecha_desde = EXCLUDED.fecha_desde,
                    fecha_hasta = EXCLUDED.fecha_hasta,
                    estado = 'ABIERTO',
                    cerrado_en = NULL,
                    updated_at = now()
                """, empresaId, solicitud.anio(), solicitud.mes(),
                java.sql.Date.valueOf(solicitud.fechaDesde()), java.sql.Date.valueOf(solicitud.fechaHasta()));
        return jdbc.queryForObject("""
                SELECT id, anio, mes, fecha_desde, fecha_hasta, estado
                FROM periodo_contable WHERE empresa_id = ? AND anio = ? AND mes = ?
                """, (rs, fila) -> new PeriodoContableDto(
                rs.getLong("id"), rs.getInt("anio"), rs.getInt("mes"),
                rs.getDate("fecha_desde").toLocalDate(), rs.getDate("fecha_hasta").toLocalDate(),
                rs.getString("estado")), empresaId, solicitud.anio(), solicitud.mes());
    }

    @Transactional
    public MovimientoContableDto generarAsientoReapertura(Long empresaId, Long periodoIdAnterior, Long periodoIdNuevo) {
        // Consultar datos del período anterior - usamos query para obtener anio/mes
        Long anioAnterior = periodoIdAnterior;
        Long mesAnterior = periodoIdAnterior;
        Long anioNuevo = periodoIdNuevo;
        Long mesNuevo = periodoIdNuevo;

        // Consultar las líneas del período anterior para calcular saldos
        // Usamos JOIN con asiento_contable para obtener las líneas asociadas al período
        String sqlLineas = "SELECT COALESCE(l.debito, 0) AS debito, COALESCE(l.credito, 0) AS credito "
                + "FROM asiento_contable_linea l "
                + "JOIN asiento_contable a ON a.id = l.asiento_contable_id "
                + "WHERE a.empresa_id = ? AND a.periodo_id = ?";

        List<Object[]> lineasRows = jdbc.query(sqlLineas,
                (rs, rowNum) -> new Object[]{
                        rs.getBigDecimal("debito"),
                        rs.getBigDecimal("credito")
                }, empresaId, anioAnterior, mesAnterior);

        BigDecimal totalDebito = BigDecimal.ZERO;
        BigDecimal totalCredito = BigDecimal.ZERO;
        for (Object[] row : lineasRows) {
            totalDebito = totalDebito.add((BigDecimal) row[0]);
            totalCredito = totalCredito.add((BigDecimal) row[1]);
        }

        String numeroAsiento = "REA-" + anioNuevo + "-" + String.format("%03d", mesNuevo);

        MovimientoContableDto asiento = new MovimientoContableDto(
                null, null, null, numeroAsiento, "Reapertura periodo " + anioAnterior + "-" + mesAnterior,
                totalDebito, totalCredito, BigDecimal.ZERO, null, null);

        // Registrar evento de auditoría
        auditoria.registrarEnEmpresa(empresaId, AuditoriaService.usuarioActual(),
                "ASIENTO_REAPERTURA", "asiento_contable", null,
                "periodo_anterior=" + periodoIdAnterior + ", periodo_nuevo=" + periodoIdNuevo);

        return asiento;
    }


    @Transactional
    public void cerrarPeriodo(Long empresaId, Integer anio, Integer mes) {
        String sql = "SELECT estado FROM periodo_contable WHERE empresa_id = ? AND anio = ? AND mes = ?";
        String estado = jdbc.queryForObject(sql, String.class, empresaId, anio, mes);
        
        if ("CERRADO".equals(estado)) {
            auditoria.registrarEnEmpresa(empresaId, AuditoriaService.usuarioActual(),
                    "PERIODO_YA_CERRADO", "periodo_contable", null,
                    "anio=" + anio + ", mes=" + mes);
            throw new IllegalArgumentException("El periodo contable ya está cerrado.");
        }
        
        jdbc.update("""
                UPDATE periodo_contable SET estado = 'CERRADO', cerrado_en = now()
                WHERE empresa_id = ? AND anio = ? AND mes = ?
                """, empresaId, anio, mes);
        
        auditoria.registrarEnEmpresa(empresaId, AuditoriaService.usuarioActual(),
                "PERIODO_CERRADO", "periodo_contable", null,
                "anio=" + anio + ", mes=" + mes);
    }



        private void validar(SolicitudPeriodoDto solicitud) {
        if (solicitud == null || solicitud.anio() == null || solicitud.mes() == null
                || solicitud.fechaDesde() == null || solicitud.fechaHasta() == null) {
            throw new IllegalArgumentException("Todos los campos del periodo contable son obligatorios");
        }
        if (solicitud.mes() < 1 || solicitud.mes() > 12) {
            throw new IllegalArgumentException("Mes de periodo contable inválido: " + solicitud.mes());
        }
        LocalDate desde = solicitud.fechaDesde();
        LocalDate hasta = solicitud.fechaHasta();
        if (hasta.isBefore(desde)) {
            throw new IllegalArgumentException("La fecha hasta del periodo debe ser mayor o igual a la fecha desde");
        }
    }
}