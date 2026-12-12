package com.magnetixdian.infrastructure.integracion.erp.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ErpLeadRepository extends JpaRepository<ErpLeadJpa, Long> {
    List<ErpLeadJpa> findByEmpresaIdOrderByCreatedAtDescIdDesc(Long empresaId);
    Optional<ErpLeadJpa> findByEmpresaIdAndNumero(Long empresaId, String numero);
    List<ErpLeadJpa> findByEmpresaIdAndEstado(Long empresaId, String estado);
    List<ErpLeadJpa> findByEmpresaIdAndAsignadoA(Long empresaId, String asignadoA);
    List<ErpLeadJpa> findByEmpresaIdAndClienteId(Long empresaId, String clienteId);
    Optional<ErpLeadJpa> findByIdAndEmpresaId(Long id, Long empresaId);
}