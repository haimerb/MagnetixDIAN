package com.magnetixdian.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmpresaConfigRepository extends JpaRepository<EmpresaConfigJpa, Long> {

    List<EmpresaConfigJpa> findByEmpresaId(Long empresaId);

    @Query("SELECT ec FROM EmpresaConfigJpa ec WHERE ec.empresaId = :empresaId AND ec.clave = :clave")
    Optional<EmpresaConfigJpa> findByEmpresaIdAndClave(@Param("empresaId") Long empresaId, @Param("clave") String clave);

    void deleteByEmpresaId(Long empresaId);
}