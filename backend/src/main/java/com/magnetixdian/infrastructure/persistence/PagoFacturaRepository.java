package com.magnetixdian.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PagoFacturaRepository extends JpaRepository<PagoFacturaJpa, Long> {
    List<PagoFacturaJpa> findByFacturaId(Long facturaId);
}
