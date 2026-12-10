package com.magnetixdian.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlertaAnalyticsRepository extends JpaRepository<AlertaAnalyticsJpa, Long> {

    List<AlertaAnalyticsJpa> findByEmpresaId(Long empresaId);

    @Query("SELECT a FROM AlertaAnalyticsJpa a WHERE a.empresaId = :empresaId AND a.activa = true")
    List<AlertaAnalyticsJpa> findActivasByEmpresaId(@Param("empresaId") Long empresaId);

    @Query("SELECT a FROM AlertaAnalyticsJpa a WHERE a.empresaId = :empresaId AND a.kpiId = :kpiId")
    List<AlertaAnalyticsJpa> findByEmpresaIdAndKpiId(@Param("empresaId") Long empresaId, @Param("kpiId") String kpiId);
}