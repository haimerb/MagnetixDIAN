package com.magnetixdian.infrastructure.integracion.erp.persistence;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "erp_oportunidad", indexes = {
        @Index(name = "idx_erp_oportunidad_lead", columnList = "lead_id"),
        @Index(name = "idx_erp_oportunidad_estado", columnList = "estado"),
        @Index(name = "idx_erp_oportunidad_fecha_cierre", columnList = "fecha_estimada_cierre")
})
public class ErpOportunidadJpa extends ErpBaseJpa {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40, unique = true)
    private String numero;

    @Column(name = "lead_id")
    private Long leadId;

    @Column(name = "cliente_id", length = 80)
    private String clienteId;

    @Column(name = "cliente_nombre", length = 200)
    private String clienteNombre;

    @Column(name = "nombre", length = 200, nullable = false)
    private String nombre;

    @Column(length = 20)
    private String estado = "ABIERTA";

    @Column(name = "fecha_estimada_cierre")
    private LocalDate fechaEstimadaCierre;

    @Column(name = "valor_estimado", nullable = false, precision = 18, scale = 2)
    private BigDecimal valorEstimado = BigDecimal.ZERO;

    @Column(name = "probabilidad", nullable = false, precision = 5, scale = 2)
    private BigDecimal probabilidad = BigDecimal.ZERO;

    @Column(name = "etapa", length = 50)
    private String etapa;

    @Column(name = "producto_interes", length = 500)
    private String productoInteres;

    @Column(name = "asignado_a", length = 100)
    private String asignadoA;

    @Column(name = "fecha_cierre_real")
    private LocalDate fechaCierreReal;

    @Column(name = "motivo_perdida", length = 500)
    private String motivoPerdida;

    @Column(length = 1000)
    private String observaciones;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Long getLeadId() { return leadId; }
    public void setLeadId(Long leadId) { this.leadId = leadId; }
    public String getClienteId() { return clienteId; }
    public void setClienteId(String clienteId) { this.clienteId = clienteId; }
    public String getClienteNombre() { return clienteNombre; }
    public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public LocalDate getFechaEstimadaCierre() { return fechaEstimadaCierre; }
    public void setFechaEstimadaCierre(LocalDate fechaEstimadaCierre) { this.fechaEstimadaCierre = fechaEstimadaCierre; }
    public BigDecimal getValorEstimado() { return valorEstimado; }
    public void setValorEstimado(BigDecimal valorEstimado) { this.valorEstimado = valorEstimado; }
    public BigDecimal getProbabilidad() { return probabilidad; }
    public void setProbabilidad(BigDecimal probabilidad) { this.probabilidad = probabilidad; }
    public String getEtapa() { return etapa; }
    public void setEtapa(String etapa) { this.etapa = etapa; }
    public String getProductoInteres() { return productoInteres; }
    public void setProductoInteres(String productoInteres) { this.productoInteres = productoInteres; }
    public String getAsignadoA() { return asignadoA; }
    public void setAsignadoA(String asignadoA) { this.asignadoA = asignadoA; }
    public LocalDate getFechaCierreReal() { return fechaCierreReal; }
    public void setFechaCierreReal(LocalDate fechaCierreReal) { this.fechaCierreReal = fechaCierreReal; }
    public String getMotivoPerdida() { return motivoPerdida; }
    public void setMotivoPerdida(String motivoPerdida) { this.motivoPerdida = motivoPerdida; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}