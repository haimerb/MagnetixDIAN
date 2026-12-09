package com.magnetixdian.application;

import com.magnetixdian.infrastructure.persistence.AsientoContableJpa;
import com.magnetixdian.infrastructure.persistence.AsientoContableRepository;
import com.magnetixdian.infrastructure.persistence.ConciliacionJpa;
import com.magnetixdian.infrastructure.persistence.ConciliacionLineaJpa;
import com.magnetixdian.infrastructure.persistence.ConciliacionRepository;
import com.magnetixdian.infrastructure.persistence.ConciliacionTesoreriaJpa;
import com.magnetixdian.infrastructure.persistence.ConciliacionTesoreriaLineaJpa;
import com.magnetixdian.infrastructure.persistence.ConciliacionTesoreriaRepository;
import com.magnetixdian.infrastructure.persistence.DocumentoRadianJpa;
import com.magnetixdian.infrastructure.persistence.DocumentoRadianRepository;
import com.magnetixdian.interfaces.dto.ConciliacionLineaDto;
import com.magnetixdian.interfaces.dto.LineaConciliacionTesoreriaDto;
import com.magnetixdian.interfaces.dto.MovimientoTesoreriaDto;
import com.magnetixdian.interfaces.dto.ResultadoConciliacionDto;
import com.magnetixdian.interfaces.dto.ResultadoConciliacionTesoreriaDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class ServicioConciliacion {

    private static final String COINCIDE = "COINCIDE";
    private static final String DIFERENCIA = "DIFERENCIA";
    private static final String SIN_ASIENTO = "SIN_ASIENTO";
    private static final String INFO = "INFO";
    private static final String ADVERTENCIA = "ADVERTENCIA";
    private static final String ERROR = "ERROR";
    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final DocumentoRadianRepository documentoRepository;
    private final AsientoContableRepository asientoRepository;
    private final ConciliacionRepository conciliacionRepository;
    private final ConciliacionTesoreriaRepository conciliacionTesoreriaRepository;
    private JdbcTemplate jdbc;

    public ServicioConciliacion(DocumentoRadianRepository documentoRepository,
                                AsientoContableRepository asientoRepository,
                                ConciliacionRepository conciliacionRepository,
                                ConciliacionTesoreriaRepository conciliacionTesoreriaRepository) {
        this.documentoRepository = documentoRepository;
        this.asientoRepository = asientoRepository;
        this.conciliacionRepository = conciliacionRepository;
        this.conciliacionTesoreriaRepository = conciliacionTesoreriaRepository;
    }

    @Autowired(required = false)
    public void setJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public ResultadoConciliacionTesoreriaDto conciliarTesoreria(
            Long empresaId, List<MovimientoTesoreriaDto> movimientosBanco) {
        if (jdbc == null) {
            throw new IllegalStateException("La conciliación de tesorería requiere acceso a base de datos");
        }
        List<MovimientoTesoreriaDto> banco = movimientosBanco == null ? List.of() : movimientosBanco;
        if (banco.isEmpty()) {
            return new ResultadoConciliacionTesoreriaDto(CERO, CERO, CERO, 0, List.of());
        }
        LocalDate desde = banco.stream().map(MovimientoTesoreriaDto::fecha)
                .filter(fecha -> fecha != null).min(LocalDate::compareTo).orElseThrow();
        LocalDate hasta = banco.stream().map(MovimientoTesoreriaDto::fecha)
                .filter(fecha -> fecha != null).max(LocalDate::compareTo).orElseThrow();
        Map<String, MovimientoTesoreriaDto> libros = new LinkedHashMap<>();
        String sql = "SELECT a.fecha, cc.codigo AS cuenta_codigo, a.documento_tipo, a.documento_id,\n"
        + "       l.descripcion, COALESCE(l.debito, 0) - COALESCE(l.credito, 0) AS valor\n"
        + "FROM asiento_contable_linea l\n"
        + "JOIN asiento_contable a ON a.id = l.asiento_contable_id\n"
        + "JOIN cuenta_contable cc ON cc.id = l.cuenta_contable_id\n"
        + "WHERE a.empresa_id = ? AND a.estado = 'CONTABILIZADO'\n"
        + "  AND a.fecha BETWEEN ? AND ?\n"
        + "  AND cc.codigo IN ('110505', '110510')\n"
        + "ORDER BY a.fecha, l.id";
jdbc.query(sql, rs -> {
            LocalDate fecha = rs.getDate("fecha").toLocalDate();
            String cuenta = rs.getString("cuenta_codigo");
            String referencia = rs.getString("documento_tipo") + "-" + rs.getLong("documento_id");
            String clave = clave(fecha, referencia, cuenta);
            libros.merge(clave, new MovimientoTesoreriaDto(fecha, cuenta, null, referencia,
                    rs.getString("descripcion"), "DEBITO", rs.getBigDecimal("valor")),
                    (actual, nuevo) -> new MovimientoTesoreriaDto(actual.fecha(), actual.cuentaCodigo(),
                            actual.terceroDocumento(), actual.referencia(), actual.descripcion(),
                            "DEBITO", actual.valor().add(nuevo.valor())));
        }, empresaId, java.sql.Date.valueOf(desde), java.sql.Date.valueOf(hasta));

        Map<String, MovimientoTesoreriaDto> bancoPorClave = new LinkedHashMap<>();
        for (MovimientoTesoreriaDto movimiento : banco) {
            if (movimiento == null || movimiento.fecha() == null) {
                continue;
            }
            String cuenta = movimiento.cuentaCodigo() == null ? "" : movimiento.cuentaCodigo();
            String referencia = movimiento.referencia() == null ? "" : movimiento.referencia().trim();
            String clave = clave(movimiento.fecha(), referencia, cuenta);
            BigDecimal valor = escala(movimiento.valor() == null ? CERO : movimiento.valor());
            if ("CREDITO".equalsIgnoreCase(movimiento.naturaleza())) {
                valor = valor.negate();
            }
            bancoPorClave.merge(clave, new MovimientoTesoreriaDto(movimiento.fecha(), cuenta,
                    movimiento.terceroDocumento(), referencia, movimiento.descripcion(),
                    movimiento.naturaleza(), valor),
                    (actual, nuevo) -> new MovimientoTesoreriaDto(actual.fecha(), actual.cuentaCodigo(),
                            actual.terceroDocumento(), actual.referencia(), actual.descripcion(),
                            actual.naturaleza(), actual.valor().add(nuevo.valor())));
        }

        Set<String> claves = new LinkedHashSet<>();
        claves.addAll(libros.keySet());
        claves.addAll(bancoPorClave.keySet());
        List<LineaConciliacionTesoreriaDto> lineas = new ArrayList<>();
        int coincidencias = 0;
        BigDecimal totalLibro = CERO;
        BigDecimal totalBanco = CERO;
        for (String clave : claves) {
            MovimientoTesoreriaDto libro = libros.get(clave);
            MovimientoTesoreriaDto extracto = bancoPorClave.get(clave);
            BigDecimal valorLibro = libro == null ? CERO : escala(libro.valor());
            BigDecimal valorBanco = extracto == null ? CERO : escala(extracto.valor());
            totalLibro = totalLibro.add(valorLibro);
            totalBanco = totalBanco.add(valorBanco);
            String estado;
            if (libro != null && extracto != null) {
                boolean coincide = valorLibro.compareTo(valorBanco) == 0;
                estado = coincide ? COINCIDE : DIFERENCIA;
                if (coincide) {
                    coincidencias++;
                }
            } else {
                estado = libro == null ? "SIN_ASIENTO" : "SIN_EXTRACTO";
            }
            MovimientoTesoreriaDto referencia = libro == null ? extracto : libro;
            lineas.add(new LineaConciliacionTesoreriaDto(referencia.fecha(), referencia.referencia(),
                    referencia.cuentaCodigo(), referencia.descripcion(), valorLibro, valorBanco, estado));
        }
        return new ResultadoConciliacionTesoreriaDto(totalLibro, totalBanco,
                totalLibro.subtract(totalBanco), coincidencias, lineas);
    }

    public ConciliacionTesoreriaJpa guardarConciliacionTesoreria(Long empresaId,
                                                                 ResultadoConciliacionTesoreriaDto resultado,
                                                                 List<MovimientoTesoreriaDto> movimientosBanco) {
        if (resultado == null || resultado.lineas() == null || resultado.lineas().isEmpty()) {
            throw new IllegalArgumentException("No hay líneas de conciliación para guardar.");
        }
        ConciliacionTesoreriaJpa conciliacion = new ConciliacionTesoreriaJpa();
        conciliacion.setEmpresaId(empresaId);
        if (movimientosBanco != null && !movimientosBanco.isEmpty()) {
            LocalDate desde = movimientosBanco.stream().map(MovimientoTesoreriaDto::fecha)
                    .filter(java.util.Objects::nonNull).min(LocalDate::compareTo).orElse(null);
            LocalDate hasta = movimientosBanco.stream().map(MovimientoTesoreriaDto::fecha)
                    .filter(java.util.Objects::nonNull).max(LocalDate::compareTo).orElse(null);
            conciliacion.setFechaDesde(desde);
            conciliacion.setFechaHasta(hasta);
        }
        conciliacion.setSaldoLibro(resultado.saldoLibro());
        conciliacion.setSaldoBanco(resultado.saldoBanco());
        conciliacion.setDiferencia(resultado.diferencia());
        conciliacion.setCoincidencias(resultado.coincidencias());

        for (LineaConciliacionTesoreriaDto lineaDto : resultado.lineas()) {
            ConciliacionTesoreriaLineaJpa linea = new ConciliacionTesoreriaLineaJpa();
            linea.setFecha(lineaDto.fecha());
            linea.setReferencia(lineaDto.referencia());
            linea.setCuentaCodigo(lineaDto.cuentaCodigo());
            linea.setDescripcion(lineaDto.descripcion());
            linea.setValorLibro(lineaDto.valorLibro());
            linea.setValorBanco(lineaDto.valorBanco());
            linea.setEstado(lineaDto.estado());
            conciliacion.agregarLinea(linea);
        }

        return conciliacionTesoreriaRepository.saveAndFlush(conciliacion);
    }

    private static String clave(LocalDate fecha, String referencia, String cuenta) {
        return fecha + "|" + (referencia == null ? "" : referencia.trim().toUpperCase(Locale.ROOT))
                + "|" + (cuenta == null ? "" : cuenta.trim());
    }

    public ResultadoConciliacionDto conciliar(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta,
                                              String direccion, String tipoDocumento) {
        List<DocumentoRadianJpa> documentos = documentoRepository.buscar(
                empresaId, direccion, tipoDocumento, null, fechaDesde, fechaHasta);
        List<AsientoContableJpa> asientos = asientoRepository.findByEmpresaIdAndDocumentoTipo(
                empresaId, ServicioDocumentosRadian.TIPO_DOCUMENTO);
        Map<Long, AsientoContableJpa> asientosPorDocumento = new HashMap<>();
        for (AsientoContableJpa asiento : asientos) {
            asientosPorDocumento.putIfAbsent(asiento.getDocumentoId(), asiento);
        }

        ConciliacionJpa conciliacion = new ConciliacionJpa();
        conciliacion.setEmpresaId(empresaId);
        conciliacion.setFechaDesde(fechaDesde);
        conciliacion.setFechaHasta(fechaHasta);
        conciliacion.setTotalDocumentos(documentos.size());

        int coincidencias = 0;
        int diferencias = 0;
        int sinAsiento = 0;
        BigDecimal valorDiferencia = CERO;

        for (DocumentoRadianJpa documento : documentos) {
            AsientoContableJpa asiento = asientosPorDocumento.get(documento.getId());
            boolean documentoDiferente = false;
            if (asiento == null) {
                documentoDiferente = true;
                sinAsiento++;
                conciliacion.agregarLinea(linea(documento, null, SIN_ASIENTO, ERROR,
                        "ASIENTO", CERO, CERO, CERO,
                        "El documento no tiene un asiento contable radicado."));
            } else {
                ValorComparado total = comparar(documento, asiento, "TOTAL",
                        documento.getTotal(), asiento.getValorTotal(), ERROR);
                ValorComparado impuestos = comparar(documento, asiento, "IMPUESTOS",
                        documento.getImpuestos(), asiento.getValorImpuestos(), ADVERTENCIA);
                ValorComparado retenciones = comparar(documento, asiento, "RETENCIONES",
                        documento.getRetenciones(), asiento.getValorRetenciones(), ADVERTENCIA);
                conciliacion.agregarLinea(total.linea());
                conciliacion.agregarLinea(impuestos.linea());
                conciliacion.agregarLinea(retenciones.linea());
                valorDiferencia = valorDiferencia
                        .add(total.diferenciaAbsoluta())
                        .add(impuestos.diferenciaAbsoluta())
                        .add(retenciones.diferenciaAbsoluta());
                documentoDiferente = total.diferente() || impuestos.diferente() || retenciones.diferente();

                if (asiento.getTotalDebito() != null && asiento.getTotalCredito() != null
                        && asiento.getTotalDebito().compareTo(asiento.getTotalCredito()) != 0) {
                    documentoDiferente = true;
                    BigDecimal desbalance = asiento.getTotalDebito()
                            .subtract(asiento.getTotalCredito()).abs();
                    valorDiferencia = valorDiferencia.add(desbalance);
                    conciliacion.agregarLinea(linea(documento, asiento, DIFERENCIA, ERROR,
                            "BALANCE", asiento.getTotalDebito(), asiento.getTotalCredito(), desbalance,
                            "El asiento contable no está balanceado."));
                }
            }
            if (documentoDiferente) {
                diferencias++;
            } else {
                coincidencias++;
            }
        }

        conciliacion.setCoincidencias(coincidencias);
        conciliacion.setDiferencias(diferencias);
        conciliacion.setDocumentosSinAsiento(sinAsiento);
        conciliacion.setValorDiferencia(valorDiferencia);
        ConciliacionJpa guardada = conciliacionRepository.saveAndFlush(conciliacion);
        ConciliacionJpa resultado = guardada == null ? conciliacion : guardada;

        List<ConciliacionLineaDto> lineas = resultado.getLineas().stream()
                .map(ServicioConciliacion::mapear).toList();
        return new ResultadoConciliacionDto(
                resultado.getId(),
                empresaId,
                fechaDesde,
                fechaHasta,
                documentos.size(),
                coincidencias,
                diferencias,
                sinAsiento,
                valorDiferencia,
                lineas);
    }

    private static ValorComparado comparar(DocumentoRadianJpa documento, AsientoContableJpa asiento,
                                           String campo, BigDecimal valorDocumento,
                                           BigDecimal valorAsiento, String severidad) {
        BigDecimal documentoEscalado = escala(valorDocumento);
        BigDecimal asientoEscalado = escala(valorAsiento);
        BigDecimal diferencia = documentoEscalado.subtract(asientoEscalado);
        boolean distinto = diferencia.compareTo(CERO) != 0;
        ConciliacionLineaJpa linea = linea(documento, asiento,
                distinto ? DIFERENCIA : COINCIDE,
                distinto ? severidad : INFO,
                campo,
                documentoEscalado,
                asientoEscalado,
                diferencia.abs(),
                distinto ? "El valor del documento difiere del valor contabilizado."
                        : "El valor del documento coincide con el valor contabilizado.");
        return new ValorComparado(distinto, diferencia.abs(), linea);
    }

    private static ConciliacionLineaJpa linea(DocumentoRadianJpa documento, AsientoContableJpa asiento,
                                              String resultado, String severidad, String campo,
                                              BigDecimal valorDocumento, BigDecimal valorAsiento,
                                              BigDecimal diferencia, String mensaje) {
        ConciliacionLineaJpa linea = new ConciliacionLineaJpa();
        linea.setDocumentoRadianId(documento.getId());
        linea.setConsecutivo(documento.getConsecutivo());
        linea.setAsientoContableId(asiento == null ? null : asiento.getId());
        linea.setResultado(resultado);
        linea.setSeveridad(severidad);
        linea.setCampo(campo);
        linea.setValorDocumento(escala(valorDocumento));
        linea.setValorAsiento(escala(valorAsiento));
        linea.setDiferencia(escala(diferencia));
        linea.setMensaje(mensaje);
        return linea;
    }

    private static ConciliacionLineaDto mapear(ConciliacionLineaJpa linea) {
        return new ConciliacionLineaDto(
                linea.getDocumentoRadianId(),
                linea.getConsecutivo(),
                linea.getAsientoContableId(),
                linea.getResultado(),
                linea.getSeveridad(),
                linea.getCampo(),
                linea.getValorDocumento(),
                linea.getValorAsiento(),
                linea.getDiferencia(),
                linea.getMensaje());
    }

    private static BigDecimal escala(BigDecimal valor) {
        if (valor == null) {
            return CERO;
        }
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private record ValorComparado(boolean diferente, BigDecimal diferenciaAbsoluta,
                                  ConciliacionLineaJpa linea) {
    }
}
