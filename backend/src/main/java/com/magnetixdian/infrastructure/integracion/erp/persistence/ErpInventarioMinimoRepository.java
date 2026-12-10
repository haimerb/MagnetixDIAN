package com.magnetixdian.infrastructure.integracion.erp.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ErpInventarioMinimoRepository extends JpaRepository<ErpInventarioMinimoJpa, Long> {
    List<ErpInventarioMinimoJpa> findByEmpresaIdAndActivo(Long empresaId, Boolean activo);
    List<ErpInventarioMinimoJpa> findByEmpresaIdAndBodega(Long empresaId, String bodega);
    Optional<ErpInventarioMinimoJpa> findByEmpresaIdAndProductoIdAndBodega(Long empresaId, String productoId, String bodega);
    List<ErpInventarioMinimoJpa> findByEmpresaIdOrderByBodegaAscProductoIdAsc(Long empresaId);
}