package com.magnetixdian.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioEmpresaRepository extends JpaRepository<UsuarioEmpresaJpa, UsuarioEmpresaId> {

    List<UsuarioEmpresaJpa> findByUsuarioId(Long usuarioId);

    List<UsuarioEmpresaJpa> findByEmpresaId(Long empresaId);

    @Query("SELECT ue FROM UsuarioEmpresaJpa ue WHERE ue.usuario.id = :usuarioId AND ue.empresa.id = :empresaId")
    Optional<UsuarioEmpresaJpa> findByUsuarioIdAndEmpresaId(@Param("usuarioId") Long usuarioId, @Param("empresaId") Long empresaId);

    @Query("SELECT ue FROM UsuarioEmpresaJpa ue WHERE ue.usuario.id = :usuarioId AND ue.esPrincipal = TRUE")
    Optional<UsuarioEmpresaJpa> findPrincipalByUsuarioId(@Param("usuarioId") Long usuarioId);

    @Query("SELECT ue FROM UsuarioEmpresaJpa ue WHERE ue.usuario.id = :usuarioId AND ue.empresa.id = :empresaId AND ue.rolEmpresa IN ('ADMIN', 'GERENTE', 'CONTADOR', 'USUARIO')")
    Optional<UsuarioEmpresaJpa> findByUsuarioIdAndEmpresaIdWithRole(@Param("usuarioId") Long usuarioId, @Param("empresaId") Long empresaId);

    void deleteByUsuarioId(Long usuarioId);

    void deleteByEmpresaId(Long empresaId);

    boolean existsByUsuarioIdAndEmpresaId(Long usuarioId, Long empresaId);
}