package com.magnetixdian.infrastructure.integracion.erp.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ErpInventarioLoteRepository extends JpaRepository<ErpInventarioLoteJpa, Long> {
    List<ErpInventarioLoteJpa> findByEmpresaIdAndProductoIdOrderByFechaVencimientoAsc(Long empresaId, String productoId);
    List<ErpInventarioLoteJpa> findByEmpresaIdAndBodegaAndProductoId(Long empresaId, String bodega, String productoId);
    List<ErpInventarioLoteJpa> findByEmpresaIdAndFechaVencimientoBefore(Long empresaId, java.time.LocalDate fecha);
    List<ErpInventarioLoteJpa> findByEmpresaIdAndEstado(Long empresaId, String estado);
    Optional<ErpInventarioLoteJpa> findByEmpresaIdAndNumeroLote(Long empresaId, String numeroLote);
    List<ErpInventarioLoteJpa> findByEmpresaIdAndFechaVencimientoBetween(Long empresaId, java.time.LocalDate desde, java.time.LocalDate hasta);
}