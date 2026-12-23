package com.magnetixdian.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EventoAuditoriaRepository extends JpaRepository<EventoAuditoriaJpa, Long> {

    List<EventoAuditoriaJpa> findTop50ByEmpresaIdOrderByCreatedAtDesc(Long empresaId);

    @Query("select e from EventoAuditoriaJpa e "
            + "where (:accion is null or lower(e.accion) like lower(concat('%', :accion, '%'))) "
            + "and (:usuario is null or lower(e.usuario) like lower(concat('%', :usuario, '%'))) "
            + "and (:entidad is null or lower(e.entidad) = lower(:entidad)) "
            + "and (:entidadId is null or e.entidadId = :entidadId)")
    Page<EventoAuditoriaJpa> buscar(@Param("accion") String accion,
                                    @Param("usuario") String usuario,
                                    @Param("entidad") String entidad,
                                    @Param("entidadId") String entidadId,
                                    Pageable pageable);
}