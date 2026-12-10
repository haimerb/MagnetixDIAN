package com.magnetixdian.infrastructure.integracion.erp.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface ErpPagoProveedorRepository extends JpaRepository<ErpPagoProveedorJpa, Long> {
    List<ErpPagoProveedorJpa> findByEmpresaIdOrderByFechaDescIdDesc(Long empresaId);
    List<ErpPagoProveedorJpa> findByFacturaPagarId(Long facturaPagarId);
    Optional<ErpPagoProveedorJpa> findByIdAndEmpresaId(Long id, Long empresaId);
    List<ErpPagoProveedorJpa> findByEmpresaIdAndFechaBetween(Long empresaId, LocalDate desde, LocalDate hasta);
}
