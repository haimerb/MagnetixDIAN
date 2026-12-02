package com.magnetixdian.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AsientoPendienteRepository extends JpaRepository<AsientoPendienteJpa, Long> {

    List<AsientoPendienteJpa> findByEstadoOrderByCreatedAtAsc(String estado);

    List<AsientoPendienteJpa> findByEmpresaIdAndEstadoOrderByCreatedAtAsc(Long empresaId, String estado);

    Optional<AsientoPendienteJpa> findByIdAndEmpresaId(Long id, Long empresaId);

    boolean existsByEmpresaIdAndOrigenAndOrigenIdAndTipoEventoAndEstadoIn(
            Long empresaId, String origen, Long origenId, String tipoEvento, Collection<String> estados);
}
