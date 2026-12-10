package com.magnetixdian.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "usuario_empresas")
public class UsuarioEmpresaJpa implements Serializable {

    @EmbeddedId
    private UsuarioEmpresaId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("usuarioId")
    @JoinColumn(name = "usuario_id", nullable = false)
    private UsuarioJpa usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("empresaId")
    @JoinColumn(name = "empresa_id", nullable = false)
    private EmpresaJpa empresa;

    @Column(name = "es_principal", nullable = false)
    private Boolean esPrincipal = Boolean.FALSE;

    @Column(name = "rol_empresa", nullable = false, length = 50)
    private String rolEmpresa = "USUARIO";

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public UsuarioEmpresaJpa() {
        this.id = new UsuarioEmpresaId();
        this.createdAt = OffsetDateTime.now();
    }

    public UsuarioEmpresaJpa(UsuarioJpa usuario, EmpresaJpa empresa, Boolean esPrincipal, String rolEmpresa) {
        this();
        this.usuario = usuario;
        this.empresa = empresa;
        this.id.setUsuarioId(usuario.getId());
        this.id.setEmpresaId(empresa.getId());
        this.esPrincipal = esPrincipal;
        this.rolEmpresa = rolEmpresa;
    }

    public UsuarioEmpresaId getId() {
        return id;
    }

    public void setId(UsuarioEmpresaId id) {
        this.id = id;
    }

    public UsuarioJpa getUsuario() {
        return usuario;
    }

    public void setUsuario(UsuarioJpa usuario) {
        this.usuario = usuario;
    }

    public EmpresaJpa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(EmpresaJpa empresa) {
        this.empresa = empresa;
    }

    public Boolean getEsPrincipal() {
        return esPrincipal;
    }

    public void setEsPrincipal(Boolean esPrincipal) {
        this.esPrincipal = esPrincipal;
    }

    public String getRolEmpresa() {
        return rolEmpresa;
    }

    public void setRolEmpresa(String rolEmpresa) {
        this.rolEmpresa = rolEmpresa;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}