package com.magnetixdian.infrastructure.integracion.erp.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "erp_conciliacion_bancaria", indexes = {
        @Index(name = "idx_erp_conciliacion_cuenta", columnList = "cuenta_bancaria_id"),
        @Index(name = "idx_erp_conciliacion_fecha", columnList = "fecha"),
        @Index(name = "idx_erp_conciliacion_estado", columnList = "estado")
})
public class ErpConciliacionBancariaJpa extends ErpBaseJpa {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(name = "cuenta_bancaria_id", nullable = false)
    private Long cuentaBancariaId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "saldo_banco", nullable = false, precision = 18, scale = 2)
    private BigDecimal saldoBanco;

    @Column(name = "saldo_libro", nullable = false, precision = 18, scale = 2)
    private BigDecimal saldoLibro;

    @Column(name = "diferencia", nullable = false, precision = 18, scale = 2)
    private BigDecimal diferencia;

    @Column(length = 20)
    private String estado = "PENDIENTE";

    @Column(length = 1000)
    private String observaciones;

    @OneToMany(mappedBy = "conciliacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ErpConciliacionLineaJpa> lineas = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEmpresaId() { return empresaId; }
    public void setEmpresaId(Long empresaId) { this.empresaId = empresaId; }
    public Long getCuentaBancariaId() { return cuentaBancariaId; }
    public void setCuentaBancariaId(Long cuentaBancariaId) { this.cuentaBancariaId = cuentaBancariaId; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public BigDecimal getSaldoBanco() { return saldoBanco; }
    public void setSaldoBanco(BigDecimal saldoBanco) { this.saldoBanco = saldoBanco; }
    public BigDecimal getSaldoLibro() { return saldoLibro; }
    public void setSaldoLibro(BigDecimal saldoLibro) { this.saldoLibro = saldoLibro; }
    public BigDecimal getDiferencia() { return diferencia; }
    public void setDiferencia(BigDecimal diferencia) { this.diferencia = diferencia; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public List<ErpConciliacionLineaJpa> getLineas() { return lineas; }
    public void setLineas(List<ErpConciliacionLineaJpa> lineas) { this.lineas = lineas; }
    public void agregarLinea(ErpConciliacionLineaJpa linea) {
        linea.setConciliacion(this);
        this.lineas.add(linea);
    }
}