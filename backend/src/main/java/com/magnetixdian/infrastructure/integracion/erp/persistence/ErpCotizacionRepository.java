package com.magnetixdian.infrastructure.integracion.erp.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ErpCotizacionRepository extends JpaRepository<ErpCotizacionJpa, Long> {
    List<ErpCotizacionJpa> findByEmpresaIdOrderByCreatedAtDescIdDesc(Long empresaId);
    Optional<ErpCotizacionJpa> findByEmpresaIdAndNumero(Long empresaId, String numero);
    List<ErpCotizacionJpa> findByEmpresaIdAndEstado(Long empresaId, String estado);
    List<ErpCotizacionJpa> findByEmpresaIdAndOportunidadId(Long empresaId, Long oportunidadId);
    List<ErpCotizacionJpa> findByEmpresaIdAndClienteId(Long empresaId, String clienteId);
    List<ErpCotizacionJpa> findByEmpresaIdAndFechaVencimientoBetween(Long empresaId, java.time.LocalDate desde, java.time.LocalDate hasta);
    Optional<ErpCotizacionJpa> findByIdAndEmpresaId(Long id, Long empresaId);
}