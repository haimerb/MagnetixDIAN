package com.magnetixdian.infrastructure.integracion.erp.persistence;

import jakarta.persistence.*;

@Entity
@Table(name = "erp_bodega", indexes = {
        @Index(name = "idx_erp_bodega_codigo", columnList = "codigo", unique = true),
        @Index(name = "idx_erp_bodega_activa", columnList = "activa")
})
public class ErpBodegaJpa extends ErpBaseJpa {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20, unique = true)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 200)
    private String direccion;

    @Column(name = "responsable_id", length = 100)
    private String responsableId;

    @Column(name = "responsable_nombre", length = 200)
    private String responsableNombre;

    @Column(nullable = false)
    private Boolean activa = true;

    @Column(name = "es_principal", nullable = false)
    private Boolean esPrincipal = false;

    @Column(length = 1000)
    private String observaciones;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getResponsableId() { return responsableId; }
    public void setResponsableId(String responsableId) { this.responsableId = responsableId; }
    public String getResponsableNombre() { return responsableNombre; }
    public void setResponsableNombre(String responsableNombre) { this.responsableNombre = responsableNombre; }
    public Boolean getActiva() { return activa; }
    public void setActiva(Boolean activa) { this.activa = activa; }
    public Boolean getEsPrincipal() { return esPrincipal; }
    public void setEsPrincipal(Boolean esPrincipal) { this.esPrincipal = esPrincipal; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}