package com.magnetixdian.infrastructure.integracion.erp.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "erp_compra", indexes = {
        @Index(name = "idx_erp_compra_requisicion", columnList = "requisicion_id"),
        @Index(name = "idx_erp_compra_proveedor", columnList = "proveedor_id"),
        @Index(name = "idx_erp_compra_estado_match", columnList = "estado_match")
})
public class ErpCompraJpa extends ErpBaseJpa {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 40)
    private String numero;
    @Column(name = "requisicion_id")
    private Long requisicionId;
    @Column(name = "proveedor_id", length = 80)
    private String proveedorId;
    @Column(name = "proveedor_nombre", length = 200)
    private String proveedorNombre;
    @Column(nullable = false)
    private LocalDate fecha;
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal impuestos = BigDecimal.ZERO;
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;
    @Column(length = 1000)
    private String observaciones;

    // 3-way match fields
    @Column(name = "estado_match", length = 20)
    private String estadoMatch = "SIN_FACTURA";

    @Column(name = "factura_id")
    private Long facturaId;

    @Column(name = "recepcion_id")
    private Long recepcionId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Long getRequisicionId() { return requisicionId; }
    public void setRequisicionId(Long requisicionId) { this.requisicionId = requisicionId; }
    public String getProveedorId() { return proveedorId; }
    public void setProveedorId(String proveedorId) { this.proveedorId = proveedorId; }
    public String getProveedorNombre() { return proveedorNombre; }
    public void setProveedorNombre(String proveedorNombre) { this.proveedorNombre = proveedorNombre; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getImpuestos() { return impuestos; }
    public void setImpuestos(BigDecimal impuestos) { this.impuestos = impuestos; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public String getEstadoMatch() { return estadoMatch; }
    public void setEstadoMatch(String estadoMatch) { this.estadoMatch = estadoMatch; }
    public Long getFacturaId() { return facturaId; }
    public void setFacturaId(Long facturaId) { this.facturaId = facturaId; }
    public Long getRecepcionId() { return recepcionId; }
    public void setRecepcionId(Long recepcionId) { this.recepcionId = recepcionId; }
}
