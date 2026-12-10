package com.magnetixdian.infrastructure.integracion.erp.persistence;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "erp_lead", indexes = {
        @Index(name = "idx_erp_lead_cliente", columnList = "cliente_id"),
        @Index(name = "idx_erp_lead_estado", columnList = "estado")
})
public class ErpLeadJpa extends ErpBaseJpa {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40, unique = true)
    private String numero;

    @Column(name = "cliente_id", length = 80)
    private String clienteId;

    @Column(name = "cliente_nombre", length = 200)
    private String clienteNombre;

    @Column(name = "cliente_email", length = 200)
    private String clienteEmail;

    @Column(name = "cliente_telefono", length = 50)
    private String clienteTelefono;

    @Column(name = "cliente_direccion", length = 500)
    private String clienteDireccion;

    @Column(length = 20)
    private String estado = "NUEVO";

    @Column(name = "fuente", length = 50)
    private String fuente;

    @Column(name = "asignado_a", length = 100)
    private String asignadoA;

    @Column(name = "fecha_estimada_cierre")
    private LocalDate fechaEstimadaCierre;

    @Column(length = 1000)
    private String observaciones;

    @Column(name = "fecha_primer_contacto")
    private LocalDate fechaPrimerContacto;

    @Column(name = "fecha_ultimo_contacto")
    private LocalDateTime fechaUltimoContacto;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getClienteId() { return clienteId; }
    public void setClienteId(String clienteId) { this.clienteId = clienteId; }
    public String getClienteNombre() { return clienteNombre; }
    public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }
    public String getClienteEmail() { return clienteEmail; }
    public void setClienteEmail(String clienteEmail) { this.clienteEmail = clienteEmail; }
    public String getClienteTelefono() { return clienteTelefono; }
    public void setClienteTelefono(String clienteTelefono) { this.clienteTelefono = clienteTelefono; }
    public String getClienteDireccion() { return clienteDireccion; }
    public void setClienteDireccion(String clienteDireccion) { this.clienteDireccion = clienteDireccion; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getFuente() { return fuente; }
    public void setFuente(String fuente) { this.fuente = fuente; }
    public String getAsignadoA() { return asignadoA; }
    public void setAsignadoA(String asignadoA) { this.asignadoA = asignadoA; }
    public LocalDate getFechaEstimadaCierre() { return fechaEstimadaCierre; }
    public void setFechaEstimadaCierre(LocalDate fechaEstimadaCierre) { this.fechaEstimadaCierre = fechaEstimadaCierre; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public LocalDate getFechaPrimerContacto() { return fechaPrimerContacto; }
    public void setFechaPrimerContacto(LocalDate fechaPrimerContacto) { this.fechaPrimerContacto = fechaPrimerContacto; }
    public LocalDateTime getFechaUltimoContacto() { return fechaUltimoContacto; }
    public void setFechaUltimoContacto(LocalDateTime fechaUltimoContacto) { this.fechaUltimoContacto = fechaUltimoContacto; }
}