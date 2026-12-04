package com.magnetixdian.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FacturaPorPagarRepository extends JpaRepository<FacturaPorPagarJpa, Long> {
    List<FacturaPorPagarJpa> findByEmpresaIdOrderByCreatedAtDesc(Long empresaId);
}
