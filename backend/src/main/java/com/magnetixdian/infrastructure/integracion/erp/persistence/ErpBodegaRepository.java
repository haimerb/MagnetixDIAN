package com.magnetixdian.infrastructure.integracion.erp.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ErpBodegaRepository extends JpaRepository<ErpBodegaJpa, Long> {
    List<ErpBodegaJpa> findByEmpresaIdOrderByCreatedAtDescIdDesc(Long empresaId);
    Optional<ErpBodegaJpa> findByEmpresaIdAndCodigo(Long empresaId, String codigo);
    List<ErpBodegaJpa> findByEmpresaIdAndActiva(Long empresaId, Boolean activa);
    Optional<ErpBodegaJpa> findByIdAndEmpresaId(Long id, Long empresaId);
    Optional<ErpBodegaJpa> findByEmpresaIdAndEsPrincipal(Long empresaId, Boolean esPrincipal);
}