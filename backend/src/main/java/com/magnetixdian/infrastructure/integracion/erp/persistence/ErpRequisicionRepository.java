package com.magnetixdian.infrastructure.integracion.erp.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ErpRequisicionRepository extends JpaRepository<ErpRequisicionJpa, Long> {
    List<ErpRequisicionJpa> findByEmpresaIdOrderByCreatedAtDescIdDesc(Long empresaId);
    Optional<ErpRequisicionJpa> findByEmpresaIdAndNumero(Long empresaId, String numero);
    List<ErpRequisicionJpa> findByEmpresaIdAndEstado(Long empresaId, String estado);
    List<ErpRequisicionJpa> findByEmpresaIdAndSolicitanteId(Long empresaId, String solicitanteId);
    Optional<ErpRequisicionJpa> findByIdAndEmpresaId(Long id, Long empresaId);
}