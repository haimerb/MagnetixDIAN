package com.magnetixdian.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PagoFacturaPorPagarRepository extends JpaRepository<PagoFacturaPorPagarJpa, Long> {
    List<PagoFacturaPorPagarJpa> findByFacturaPorPagarId(Long facturaPorPagarId);
}
