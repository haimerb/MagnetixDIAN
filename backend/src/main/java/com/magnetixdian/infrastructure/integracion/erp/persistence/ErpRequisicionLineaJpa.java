package com.magnetixdian.infrastructure.integracion.erp.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "erp_requisicion_linea")
public class ErpRequisicionLineaJpa {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requisicion_id", nullable = false)
    private ErpRequisicionJpa requisicion;

    @Column(nullable = false)
    private int numeroLinea;

    @Column(name = "producto_id", length = 80)
    private String productoId;

    @Column(name = "producto_nombre", length = 300, nullable = false)
    private String productoNombre;

    @Column(length = 1000)
    private String descripcion;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal cantidad = BigDecimal.ZERO;

    @Column(name = "precio_referencia", precision = 18, scale = 4)
    private BigDecimal precioReferencia = BigDecimal.ZERO;

    @Column(name = "impuesto_codigo", length = 20)
    private String impuestoCodigo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ErpRequisicionJpa getRequisicion() { return requisicion; }
    public void setRequisicion(ErpRequisicionJpa requisicion) { this.requisicion = requisicion; }
    public int getNumeroLinea() { return numeroLinea; }
    public void setNumeroLinea(int numeroLinea) { this.numeroLinea = numeroLinea; }
    public String getProductoId() { return productoId; }
    public void setProductoId(String productoId) { this.productoId = productoId; }
    public String getProductoNombre() { return productoNombre; }
    public void setProductoNombre(String productoNombre) { this.productoNombre = productoNombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public BigDecimal getCantidad() { return cantidad; }
    public void setCantidad(BigDecimal cantidad) { this.cantidad = cantidad; }
    public BigDecimal getPrecioReferencia() { return precioReferencia; }
    public void setPrecioReferencia(BigDecimal precioReferencia) { this.precioReferencia = precioReferencia; }
    public String getImpuestoCodigo() { return impuestoCodigo; }
    public void setImpuestoCodigo(String impuestoCodigo) { this.impuestoCodigo = impuestoCodigo; }
}