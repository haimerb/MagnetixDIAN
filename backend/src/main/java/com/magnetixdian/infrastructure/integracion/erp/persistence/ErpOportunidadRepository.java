package com.magnetixdian.infrastructure.integracion.erp.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ErpOportunidadRepository extends JpaRepository<ErpOportunidadJpa, Long> {
    List<ErpOportunidadJpa> findByEmpresaIdOrderByCreatedAtDescIdDesc(Long empresaId);
    Optional<ErpOportunidadJpa> findByEmpresaIdAndNumero(Long empresaId, String numero);
    List<ErpOportunidadJpa> findByEmpresaIdAndEstado(Long empresaId, String estado);
    List<ErpOportunidadJpa> findByEmpresaIdAndLeadId(Long empresaId, Long leadId);
    List<ErpOportunidadJpa> findByEmpresaIdAndClienteId(Long empresaId, String clienteId);
    List<ErpOportunidadJpa> findByEmpresaIdAndAsignadoA(Long empresaId, String asignadoA);
    Optional<ErpOportunidadJpa> findByIdAndEmpresaId(Long id, Long empresaId);
}