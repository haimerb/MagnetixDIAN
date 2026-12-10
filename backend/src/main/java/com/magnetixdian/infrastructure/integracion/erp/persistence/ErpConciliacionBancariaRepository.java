package com.magnetixdian.infrastructure.integracion.erp.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ErpConciliacionBancariaRepository extends JpaRepository<ErpConciliacionBancariaJpa, Long> {
    List<ErpConciliacionBancariaJpa> findByEmpresaIdOrderByFechaDescIdDesc(Long empresaId);
    Optional<ErpConciliacionBancariaJpa> findByEmpresaIdAndCuentaBancariaIdAndFecha(Long empresaId, Long cuentaBancariaId, java.time.LocalDate fecha);
    List<ErpConciliacionBancariaJpa> findByEmpresaIdAndEstado(Long empresaId, String estado);
    List<ErpConciliacionBancariaJpa> findByEmpresaIdAndFechaBetween(Long empresaId, java.time.LocalDate desde, java.time.LocalDate hasta);
    Optional<ErpConciliacionBancariaJpa> findByIdAndEmpresaId(Long id, Long empresaId);
}