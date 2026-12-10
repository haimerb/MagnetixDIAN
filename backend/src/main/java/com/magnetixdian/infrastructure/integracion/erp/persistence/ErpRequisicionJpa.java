package com.magnetixdian.infrastructure.integracion.erp.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "erp_requisicion", indexes = {
        @Index(name = "idx_erp_requisicion_estado", columnList = "estado"),
        @Index(name = "idx_erp_requisicion_solicitante", columnList = "solicitante_id")
})
public class ErpRequisicionJpa extends ErpBaseJpa {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40, unique = true)
    private String numero;

    @Column(name = "solicitante_id", length = 100)
    private String solicitanteId;

    @Column(name = "solicitante_nombre", length = 200)
    private String solicitanteNombre;

    @Column(name = "centro_costo_id")
    private Long centroCostoId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "fecha_requerida")
    private LocalDate fechaRequerida;

    @Column(length = 20)
    private String estado = "BORRADOR";

    @Column(name = "aprobado_por", length = 100)
    private String aprobadoPor;

    @Column(name = "fecha_aprobacion")
    private LocalDate fechaAprobacion;

    @Column(name = "motivo_rechazo", length = 500)
    private String motivoRechazo;

    @Column(length = 1000)
    private String observaciones;

    @OneToMany(mappedBy = "requisicion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ErpRequisicionLineaJpa> lineas = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getSolicitanteId() { return solicitanteId; }
    public void setSolicitanteId(String solicitanteId) { this.solicitanteId = solicitanteId; }
    public String getSolicitanteNombre() { return solicitanteNombre; }
    public void setSolicitanteNombre(String solicitanteNombre) { this.solicitanteNombre = solicitanteNombre; }
    public Long getCentroCostoId() { return centroCostoId; }
    public void setCentroCostoId(Long centroCostoId) { this.centroCostoId = centroCostoId; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalDate getFechaRequerida() { return fechaRequerida; }
    public void setFechaRequerida(LocalDate fechaRequerida) { this.fechaRequerida = fechaRequerida; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getAprobadoPor() { return aprobadoPor; }
    public void setAprobadoPor(String aprobadoPor) { this.aprobadoPor = aprobadoPor; }
    public LocalDate getFechaAprobacion() { return fechaAprobacion; }
    public void setFechaAprobacion(LocalDate fechaAprobacion) { this.fechaAprobacion = fechaAprobacion; }
    public String getMotivoRechazo() { return motivoRechazo; }
    public void setMotivoRechazo(String motivoRechazo) { this.motivoRechazo = motivoRechazo; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public List<ErpRequisicionLineaJpa> getLineas() { return lineas; }
    public void setLineas(List<ErpRequisicionLineaJpa> lineas) { this.lineas = lineas; }
    public void agregarLinea(ErpRequisicionLineaJpa linea) {
        linea.setRequisicion(this);
        this.lineas.add(linea);
    }
}