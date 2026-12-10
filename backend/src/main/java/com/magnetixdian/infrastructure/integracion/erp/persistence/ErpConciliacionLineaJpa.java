package com.magnetixdian.infrastructure.integracion.erp.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "erp_conciliacion_linea", indexes = {
        @Index(name = "idx_erp_conciliacion_linea_conciliacion", columnList = "conciliacion_id"),
        @Index(name = "idx_erp_conciliacion_linea_movimiento", columnList = "movimiento_tesoreria_id"),
        @Index(name = "idx_erp_conciliacion_linea_estado", columnList = "estado")
})
public class ErpConciliacionLineaJpa {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conciliacion_id", nullable = false)
    private ErpConciliacionBancariaJpa conciliacion;

    @Column(name = "movimiento_tesoreria_id")
    private Long movimientoTesoreriaId;

    @Column(name = "movimiento_banco_id")
    private Long movimientoBancoId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "referencia", length = 120)
    private String referencia;

    @Column(name = "valor_banco", precision = 18, scale = 2)
    private BigDecimal valorBanco;

    @Column(name = "valor_libro", precision = 18, scale = 2)
    private BigDecimal valorLibro;

    @Column(name = "diferencia", precision = 18, scale = 2)
    private BigDecimal diferencia;

    @Column(length = 20)
    private String estado;

    @Column(length = 500)
    private String descripcion;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ErpConciliacionBancariaJpa getConciliacion() { return conciliacion; }
    public void setConciliacion(ErpConciliacionBancariaJpa conciliacion) { this.conciliacion = conciliacion; }
    public Long getMovimientoTesoreriaId() { return movimientoTesoreriaId; }
    public void setMovimientoTesoreriaId(Long movimientoTesoreriaId) { this.movimientoTesoreriaId = movimientoTesoreriaId; }
    public Long getMovimientoBancoId() { return movimientoBancoId; }
    public void setMovimientoBancoId(Long movimientoBancoId) { this.movimientoBancoId = movimientoBancoId; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }
    public BigDecimal getValorBanco() { return valorBanco; }
    public void setValorBanco(BigDecimal valorBanco) { this.valorBanco = valorBanco; }
    public BigDecimal getValorLibro() { return valorLibro; }
    public void setValorLibro(BigDecimal valorLibro) { this.valorLibro = valorLibro; }
    public BigDecimal getDiferencia() { return diferencia; }
    public void setDiferencia(BigDecimal diferencia) { this.diferencia = diferencia; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}