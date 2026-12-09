package com.magnetixdian.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "conciliacion_tesoreria_linea")
public class ConciliacionTesoreriaLineaJpa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conciliacion_id", nullable = false)
    private ConciliacionTesoreriaJpa conciliacion;

    @Column(name = "fecha")
    private LocalDate fecha;

    @Column(name = "referencia", length = 120)
    private String referencia;

    @Column(name = "cuenta_codigo", length = 20)
    private String cuentaCodigo;

    @Column(name = "descripcion", length = 300)
    private String descripcion;

    @Column(name = "valor_libro", nullable = false, precision = 18, scale = 2)
    private BigDecimal valorLibro = BigDecimal.ZERO;

    @Column(name = "valor_banco", nullable = false, precision = 18, scale = 2)
    private BigDecimal valorBanco = BigDecimal.ZERO;

    @Column(name = "estado", nullable = false, length = 20)
    private String estado;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ConciliacionTesoreriaJpa getConciliacion() {
        return conciliacion;
    }

    public void setConciliacion(ConciliacionTesoreriaJpa conciliacion) {
        this.conciliacion = conciliacion;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(String referencia) {
        this.referencia = referencia;
    }

    public String getCuentaCodigo() {
        return cuentaCodigo;
    }

    public void setCuentaCodigo(String cuentaCodigo) {
        this.cuentaCodigo = cuentaCodigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getValorLibro() {
        return valorLibro;
    }

    public void setValorLibro(BigDecimal valorLibro) {
        this.valorLibro = valorLibro;
    }

    public BigDecimal getValorBanco() {
        return valorBanco;
    }

    public void setValorBanco(BigDecimal valorBanco) {
        this.valorBanco = valorBanco;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}