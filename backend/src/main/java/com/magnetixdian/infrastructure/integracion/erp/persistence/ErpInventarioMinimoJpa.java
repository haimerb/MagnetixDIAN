package com.magnetixdian.infrastructure.integracion.erp.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "erp_inventario_minimo", indexes = {
        @Index(name = "idx_erp_minimo_producto_bodega", columnList = "producto_id, bodega", unique = true)
})
public class ErpInventarioMinimoJpa extends ErpBaseJpa {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "producto_id", nullable = false, length = 80)
    private String productoId;

    @Column(nullable = false, length = 80)
    private String bodega;

    @Column(name = "stock_minimo", nullable = false, precision = 18, scale = 4)
    private BigDecimal stockMinimo = BigDecimal.ZERO;

    @Column(name = "stock_maximo", precision = 18, scale = 4)
    private BigDecimal stockMaximo;

    @Column(name = "punto_reorden", precision = 18, scale = 4)
    private BigDecimal puntoReorden;

    @Column(name = "proveedor_preferido_id", length = 80)
    private String proveedorPreferidoId;

    @Column(name = "dias_entrega", precision = 10)
    private Integer diasEntrega;

    @Column(nullable = false)
    private Boolean activo = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getProductoId() { return productoId; }
    public void setProductoId(String productoId) { this.productoId = productoId; }
    public String getBodega() { return bodega; }
    public void setBodega(String bodega) { this.bodega = bodega; }
    public BigDecimal getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(BigDecimal stockMinimo) { this.stockMinimo = stockMinimo; }
    public BigDecimal getStockMaximo() { return stockMaximo; }
    public void setStockMaximo(BigDecimal stockMaximo) { this.stockMaximo = stockMaximo; }
    public BigDecimal getPuntoReorden() { return puntoReorden; }
    public void setPuntoReorden(BigDecimal puntoReorden) { this.puntoReorden = puntoReorden; }
    public String getProveedorPreferidoId() { return proveedorPreferidoId; }
    public void setProveedorPreferidoId(String proveedorPreferidoId) { this.proveedorPreferidoId = proveedorPreferidoId; }
    public Integer getDiasEntrega() { return diasEntrega; }
    public void setDiasEntrega(Integer diasEntrega) { this.diasEntrega = diasEntrega; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
}