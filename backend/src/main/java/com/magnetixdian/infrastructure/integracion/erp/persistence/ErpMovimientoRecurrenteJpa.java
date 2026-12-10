package com.magnetixdian.infrastructure.integracion.erp.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "erp_movimiento_recurrente", indexes = {
        @Index(name = "idx_erp_mov_recurrente_cuenta", columnList = "cuenta_bancaria_id"),
        @Index(name = "idx_erp_mov_recurrente_fecha_prox", columnList = "fecha_proxima"),
        @Index(name = "idx_erp_mov_recurrente_activo", columnList = "activo")
})
public class ErpMovimientoRecurrenteJpa extends ErpBaseJpa {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cuenta_bancaria_id", nullable = false)
    private Long cuentaBancariaId;

    @Column(nullable = false, length = 30)
    private String tipo;

    @Column(nullable = false)
    private LocalDate fechaProxima;

    @Column(nullable = false)
    private LocalDate fechaFin;

    @Column(name = "frecuencia_dias", nullable = false)
    private Integer frecuenciaDias;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal valor;

    @Column(length = 20)
    private String tipoMovimiento;

    @Column(length = 300)
    private String descripcion;

    @Column(name = "referencia_tipo", length = 40)
    private String referenciaTipo;

    @Column(name = "referencia_id", length = 80)
    private String referenciaId;

    @Column(nullable = false)
    private Boolean activo = true;

    @Column(name = "ultima_ejecucion")
    private java.time.LocalDate ultimaEjecucion;

    @Column(name = "veces_ejecutado")
    private Integer vecesEjecutado = 0;

    @Column(name = "max_ejecuciones")
    private Integer maxEjecuciones;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCuentaBancariaId() { return cuentaBancariaId; }
    public void setCuentaBancariaId(Long cuentaBancariaId) { this.cuentaBancariaId = cuentaBancariaId; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public java.time.LocalDate getFechaProxima() { return fechaProxima; }
    public void setFechaProxima(java.time.LocalDate fechaProxima) { this.fechaProxima = fechaProxima; }
    public java.time.LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(java.time.LocalDate fechaFin) { this.fechaFin = fechaFin; }
    public Integer getFrecuenciaDias() { return frecuenciaDias; }
    public void setFrecuenciaDias(Integer frecuenciaDias) { this.frecuenciaDias = frecuenciaDias; }
    public String getTipoMovimiento() { return tipoMovimiento; }
    public void setTipoMovimiento(String tipoMovimiento) { this.tipoMovimiento = tipoMovimiento; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public String getReferenciaTipo() { return referenciaTipo; }
    public void setReferenciaTipo(String referenciaTipo) { this.referenciaTipo = referenciaTipo; }
    public String getReferenciaId() { return referenciaId; }
    public void setReferenciaId(String referenciaId) { this.referenciaId = referenciaId; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
    public java.time.LocalDate getUltimaEjecucion() { return ultimaEjecucion; }
    public void setUltimaEjecucion(java.time.LocalDate ultimaEjecucion) { this.ultimaEjecucion = ultimaEjecucion; }
    public Integer getVecesEjecutado() { return vecesEjecutado; }
    public void setVecesEjecutado(Integer vecesEjecutado) { this.vecesEjecutado = vecesEjecutado; }
    public Integer getMaxEjecuciones() { return maxEjecuciones; }
    public void setMaxEjecuciones(Integer maxEjecuciones) { this.maxEjecuciones = maxEjecuciones; }
}