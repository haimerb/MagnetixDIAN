package com.magnetixdian.infrastructure.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "conciliacion_tesoreria")
public class ConciliacionTesoreriaJpa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(name = "fecha_desde")
    private LocalDate fechaDesde;

    @Column(name = "fecha_hasta")
    private LocalDate fechaHasta;

    @Column(name = "saldo_libro", nullable = false, precision = 18, scale = 2)
    private BigDecimal saldoLibro = BigDecimal.ZERO;

    @Column(name = "saldo_banco", nullable = false, precision = 18, scale = 2)
    private BigDecimal saldoBanco = BigDecimal.ZERO;

    @Column(name = "diferencia", nullable = false, precision = 18, scale = 2)
    private BigDecimal diferencia = BigDecimal.ZERO;

    @Column(name = "coincidencias", nullable = false)
    private int coincidencias;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @OneToMany(mappedBy = "conciliacion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ConciliacionTesoreriaLineaJpa> lineas = new ArrayList<>();

    public void agregarLinea(ConciliacionTesoreriaLineaJpa linea) {
        linea.setConciliacion(this);
        this.lineas.add(linea);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getEmpresaId() {
        return empresaId;
    }

    public void setEmpresaId(Long empresaId) {
        this.empresaId = empresaId;
    }

    public LocalDate getFechaDesde() {
        return fechaDesde;
    }

    public void setFechaDesde(LocalDate fechaDesde) {
        this.fechaDesde = fechaDesde;
    }

    public LocalDate getFechaHasta() {
        return fechaHasta;
    }

    public void setFechaHasta(LocalDate fechaHasta) {
        this.fechaHasta = fechaHasta;
    }

    public BigDecimal getSaldoLibro() {
        return saldoLibro;
    }

    public void setSaldoLibro(BigDecimal saldoLibro) {
        this.saldoLibro = saldoLibro;
    }

    public BigDecimal getSaldoBanco() {
        return saldoBanco;
    }

    public void setSaldoBanco(BigDecimal saldoBanco) {
        this.saldoBanco = saldoBanco;
    }

    public BigDecimal getDiferencia() {
        return diferencia;
    }

    public void setDiferencia(BigDecimal diferencia) {
        this.diferencia = diferencia;
    }

    public int getCoincidencias() {
        return coincidencias;
    }

    public void setCoincidencias(int coincidencias) {
        this.coincidencias = coincidencias;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<ConciliacionTesoreriaLineaJpa> getLineas() {
        return lineas;
    }

    public void setLineas(List<ConciliacionTesoreriaLineaJpa> lineas) {
        this.lineas = lineas;
    }
}