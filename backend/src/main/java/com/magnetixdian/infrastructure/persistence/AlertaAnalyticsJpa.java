package com.magnetixdian.infrastructure.persistence;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "alerta_analytics", indexes = {
        @Index(name = "idx_alerta_analytics_empresa", columnList = "empresa_id"),
        @Index(name = "idx_alerta_analytics_activa", columnList = "activa"),
        @Index(name = "idx_alerta_analytics_kpi", columnList = "kpi_id")
})
public class AlertaAnalyticsJpa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(name = "kpi_id", nullable = false, length = 100)
    private String kpiId;

    @Column(name = "kpi_nombre", length = 150)
    private String kpiNombre;

    @Column(nullable = false, length = 50)
    private String tipo;

    @Column(nullable = false, precision = 18, scale = 2)
    private java.math.BigDecimal umbral;

    @Column(nullable = false, length = 20)
    private String operador;

    @Column(nullable = false, length = 20)
    private String severidad;

    @Column(length = 500)
    private String mensaje;

    @Column(nullable = false)
    private Boolean activa = true;

    @Column(name = "destinatarios", columnDefinition = "TEXT")
    private String destinatariosJson;

    @Column(name = "creada_en", nullable = false)
    private OffsetDateTime creadaEn;

    @Column(name = "ultima_activacion")
    private OffsetDateTime ultimaActivacion;

    public AlertaAnalyticsJpa() {
        this.creadaEn = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getEmpresaId() {
        return empresaId;
    }

    public void setEmpresaId(Long empresaId) {
        this.empresaId = empresaId;
    }

    public String getKpiId() {
        return kpiId;
    }

    public void setKpiId(String kpiId) {
        this.kpiId = kpiId;
    }

    public String getKpiNombre() {
        return kpiNombre;
    }

    public void setKpiNombre(String kpiNombre) {
        this.kpiNombre = kpiNombre;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public java.math.BigDecimal getUmbral() {
        return umbral;
    }

    public void setUmbral(java.math.BigDecimal umbral) {
        this.umbral = umbral;
    }

    public String getOperador() {
        return operador;
    }

    public void setOperador(String operador) {
        this.operador = operador;
    }

    public String getSeveridad() {
        return severidad;
    }

    public void setSeveridad(String severidad) {
        this.severidad = severidad;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public Boolean getActiva() {
        return activa;
    }

    public void setActiva(Boolean activa) {
        this.activa = activa;
    }

    public String getDestinatariosJson() {
        return destinatariosJson;
    }

    public void setDestinatariosJson(String destinatariosJson) {
        this.destinatariosJson = destinatariosJson;
    }

    public List<String> getDestinatarios() {
        if (destinatariosJson == null || destinatariosJson.isBlank()) return List.of();
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readValue(destinatariosJson,
                    com.fasterxml.jackson.databind.type.TypeFactory.defaultInstance().constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            return List.of();
        }
    }

    public void setDestinatarios(List<String> destinatarios) {
        try {
            this.destinatariosJson = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(destinatarios);
        } catch (Exception e) {
            this.destinatariosJson = "[]";
        }
    }

    public OffsetDateTime getCreadaEn() {
        return creadaEn;
    }

    public void setCreadaEn(OffsetDateTime creadaEn) {
        this.creadaEn = creadaEn;
    }

    public OffsetDateTime getUltimaActivacion() {
        return ultimaActivacion;
    }

    public void setUltimaActivacion(OffsetDateTime ultimaActivacion) {
        this.ultimaActivacion = ultimaActivacion;
    }
}