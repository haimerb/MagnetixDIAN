package com.magnetixdian.infrastructure.integracion.erp.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ErpMovimientoRecurrenteRepository extends JpaRepository<ErpMovimientoRecurrenteJpa, Long> {
    List<ErpMovimientoRecurrenteJpa> findByEmpresaIdAndActivo(Long empresaId, Boolean activo);
    List<ErpMovimientoRecurrenteJpa> findByFechaProximaLessThanEqual(java.time.LocalDate fecha);
    List<ErpMovimientoRecurrenteJpa> findByEmpresaIdAndActivoAndFechaProximaLessThanEqual(Long empresaId, Boolean activo, java.time.LocalDate fecha);
    Optional<ErpMovimientoRecurrenteJpa> findByIdAndEmpresaId(Long id, Long empresaId);
}