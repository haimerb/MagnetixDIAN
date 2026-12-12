package com.magnetixdian.application;

import com.magnetixdian.infrastructure.persistence.AsientoContableJpa;
import com.magnetixdian.infrastructure.persistence.AsientoContableLineaJpa;
import com.magnetixdian.infrastructure.persistence.AsientoContableRepository;
import com.magnetixdian.infrastructure.persistence.CuentaContableJpa;
import com.magnetixdian.interfaces.dto.AsientoContableDto;
import com.magnetixdian.interfaces.dto.AsientoContableLineaDto;
import com.magnetixdian.interfaces.dto.BalanceComprobacionDto;
import com.magnetixdian.interfaces.dto.CuentaComparativaDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroComparativoDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroNiifDto;
import com.magnetixdian.interfaces.dto.EstadoResultadosNiifDto;
import com.magnetixdian.interfaces.dto.FlujoEfectivoDto;
import com.magnetixdian.interfaces.dto.GrupoEstadoComparativoDto;
import com.magnetixdian.interfaces.dto.GrupoEstadoDto;
import com.magnetixdian.interfaces.dto.MovimientoContableDto;
import com.magnetixdian.interfaces.dto.PaginaDto;
import com.magnetixdian.interfaces.dto.ResumenContableDto;
import com.magnetixdian.interfaces.dto.SaldoCuentaDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ServicioReportesContables {

    private static final Set<String> ESTADOS_VALIDOS = Set.of("CONTABILIZADO", "APROBADO", "CERRADO");
    private static final Set<String> ACTIVO_CORRIENTE = Set.of("11", "12", "13", "14");
    private static final Set<String> PASIVO_CORRIENTE = Set.of("21", "22", "23", "24");
    private static final int TAMANO_MAXIMO = 200;
    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final AsientoContableRepository asientoRepository;
    private final ServicioPlanCuentas servicioPlanCuentas;
    private JdbcTemplate jdbc;

    public ServicioReportesContables(AsientoContableRepository asientoRepository,
                                     ServicioPlanCuentas servicioPlanCuentas) {
        this.asientoRepository = asientoRepository;
        this.servicioPlanCuentas = servicioPlanCuentas;
    }

    @Autowired(required = false)
    public void setJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ResumenContableDto> resumenPorCuenta(Long empresaId, LocalDate fechaDesde,
                                                     LocalDate fechaHasta) {
        if (jdbc == null) {
            throw new IllegalStateException("El reporte SQL requiere acceso a base de datos");
        }
        return jdbc.query("""
                SELECT cc.codigo, cc.nombre,
                       SUM(COALESCE(l.debito, 0)) AS debito,
                       SUM(COALESCE(l.credito, 0)) AS credito,
                       SUM(CASE WHEN cc.naturaleza = 'ACREEDORA'
                                THEN COALESCE(l.credito, 0) - COALESCE(l.debito, 0)
                                ELSE COALESCE(l.debito, 0) - COALESCE(l.credito, 0) END) AS saldo,
                       COUNT(DISTINCT a.id) AS cantidad
                FROM asiento_contable_linea l
                JOIN asiento_contable a ON a.id = l.asiento_contable_id
                JOIN cuenta_contable cc ON cc.id = l.cuenta_contable_id
                WHERE a.empresa_id = ? AND a.estado IN ('CONTABILIZADO', 'APROBADO', 'CERRADO')
                  AND (CAST(? AS DATE) IS NULL OR a.fecha >= CAST(? AS DATE))
                  AND (CAST(? AS DATE) IS NULL OR a.fecha <= CAST(? AS DATE))
                GROUP BY cc.codigo, cc.nombre, cc.naturaleza
                ORDER BY cc.codigo
                """, (rs, fila) -> new ResumenContableDto(
                rs.getString("codigo"), rs.getString("nombre"), rs.getBigDecimal("debito"),
                rs.getBigDecimal("credito"), rs.getBigDecimal("saldo"), rs.getInt("cantidad")),
                empresaId, fechaDesde, fechaDesde, fechaHasta, fechaHasta);
    }

    public List<ResumenContableDto> resumenPorTercero(Long empresaId, LocalDate fechaDesde,
                                                      LocalDate fechaHasta) {
        if (jdbc == null) {
            throw new IllegalStateException("El reporte SQL requiere acceso a base de datos");
        }
        return jdbc.query("""
                SELECT COALESCE(tc.numero_documento, 'SIN_TERCERO') AS codigo,
                       COALESCE(tc.nombre, 'Sin tercero') AS nombre,
                       SUM(COALESCE(l.debito, 0)) AS debito,
                       SUM(COALESCE(l.credito, 0)) AS credito,
                       SUM(COALESCE(l.debito, 0) - COALESCE(l.credito, 0)) AS saldo,
                       COUNT(DISTINCT a.id) AS cantidad
                FROM asiento_contable_linea l
                JOIN asiento_contable a ON a.id = l.asiento_contable_id
                LEFT JOIN tercero_contable tc ON tc.id = l.tercero_id
                WHERE a.empresa_id = ? AND a.estado IN ('CONTABILIZADO', 'APROBADO', 'CERRADO')
                  AND (CAST(? AS DATE) IS NULL OR a.fecha >= CAST(? AS DATE))
                  AND (CAST(? AS DATE) IS NULL OR a.fecha <= CAST(? AS DATE))
                GROUP BY tc.numero_documento, tc.nombre
                ORDER BY COALESCE(tc.numero_documento, 'SIN_TERCERO')
                """, (rs, fila) -> new ResumenContableDto(
                rs.getString("codigo"), rs.getString("nombre"), rs.getBigDecimal("debito"),
                rs.getBigDecimal("credito"), rs.getBigDecimal("saldo"), rs.getInt("cantidad")),
                empresaId, fechaDesde, fechaDesde, fechaHasta, fechaHasta);
    }

    public PaginaDto<AsientoContableDto> libroDiario(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta,
                                                     Long centroCostoId, Long terceroId, int pagina, int tamano) {
        List<AsientoContableDto> asientos = asientosOrdenados(empresaId, fechaDesde, fechaHasta).stream()
                .filter(asiento -> !lineasFiltradas(asiento, null, centroCostoId, terceroId).isEmpty())
                .map(asiento -> mapear(asiento, centroCostoId, terceroId))
                .toList();
        return paginar(asientos, pagina, tamano);
    }

    public PaginaDto<MovimientoContableDto> libroMayor(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta,
                                                       String codigoCuenta, Long centroCostoId, Long terceroId,
                                                       int pagina, int tamano) {
        return paginar(movimientos(empresaId, fechaDesde, fechaHasta, codigoCuenta,
                centroCostoId, terceroId), pagina, tamano);
    }

    public PaginaDto<MovimientoContableDto> auxiliar(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta,
                                                     String codigoCuenta, Long centroCostoId, Long terceroId,
                                                     int pagina, int tamano) {
        return libroMayor(empresaId, fechaDesde, fechaHasta, codigoCuenta,
                centroCostoId, terceroId, pagina, tamano);
    }

    public BalanceComprobacionDto balanceComprobacion(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta) {
        Map<String, CuentaContableJpa> cuentas = servicioPlanCuentas.asegurar(empresaId);
        Map<String, BigDecimal> iniciales = fechaDesde == null
                ? new HashMap<>()
                : saldosPorCuenta(empresaId, null, fechaDesde.minusDays(1));
        Map<String, BigDecimal> finales = saldosPorCuenta(empresaId, null, fechaHasta);
        Map<String, BigDecimal[]> movimientos = new HashMap<>();
        for (AsientoContableJpa asiento : asientosOrdenados(empresaId, fechaDesde, fechaHasta)) {
            for (AsientoContableLineaJpa linea : asiento.getLineas()) {
                BigDecimal[] totales = movimientos.computeIfAbsent(
                        linea.getCuentaContable().getCodigo(), clave -> new BigDecimal[]{CERO, CERO});
                totales[0] = totales[0].add(escala(linea.getDebito()));
                totales[1] = totales[1].add(escala(linea.getCredito()));
            }
        }
        List<SaldoCuentaDto> filas = new ArrayList<>();
        BigDecimal totalInicial = CERO;
        BigDecimal totalDebito = CERO;
        BigDecimal totalCredito = CERO;
        BigDecimal totalFinal = CERO;
        for (CuentaContableJpa cuenta : cuentas.values().stream()
                .sorted(Comparator.comparing(CuentaContableJpa::getCodigo)).toList()) {
            String codigo = cuenta.getCodigo();
            BigDecimal[] moved = movimientos.getOrDefault(codigo, new BigDecimal[]{CERO, CERO});
            BigDecimal inicial = iniciales.getOrDefault(codigo, CERO);
            BigDecimal saldoFinal = finales.getOrDefault(codigo, CERO);
            BigDecimal debito = moved[0];
            BigDecimal credito = moved[1];
            if (inicial.signum() == 0 && debito.signum() == 0 && credito.signum() == 0
                    && saldoFinal.signum() == 0) {
                continue;
            }
            filas.add(new SaldoCuentaDto(codigo, cuenta.getNombre(), cuenta.getTipo(), cuenta.getNaturaleza(),
                    inicial, debito, credito, saldoFinal));
            totalInicial = totalInicial.add(inicial);
            totalDebito = totalDebito.add(debito);
            totalCredito = totalCredito.add(credito);
            totalFinal = totalFinal.add(saldoFinal);
        }
        return new BalanceComprobacionDto(filas, totalInicial, totalDebito, totalCredito, totalFinal);
    }

    public EstadoFinancieroDto balanceGeneral(Long empresaId, LocalDate fechaCorte) {
        Map<String, CuentaContableJpa> cuentas = servicioPlanCuentas.asegurar(empresaId);
        Map<String, BigDecimal> saldos = saldosPorCuenta(empresaId, null, fechaCorte);
        List<GrupoEstadoDto> grupos = List.of(
                grupo("Activos", "ACTIVO", cuentas, saldos),
                grupo("Pasivos", "PASIVO", cuentas, saldos),
                grupo("Patrimonio", "PATRIMONIO", cuentas, saldos));
        BigDecimal totalActivos = grupos.get(0).total();
        return new EstadoFinancieroDto("Balance general", null, fechaCorte, grupos, totalActivos);
    }

    public EstadoFinancieroNiifDto balanceGeneralNiif(Long empresaId, LocalDate fechaCorte) {
        Map<String, CuentaContableJpa> cuentas = servicioPlanCuentas.asegurar(empresaId);
        Map<String, BigDecimal> saldos = saldosPorCuenta(empresaId, null, fechaCorte);
        Map<String, BigDecimal> saldosEjercicio = saldosPorCuenta(empresaId,
                LocalDate.of(fechaCorte.getYear(), 1, 1), fechaCorte);

        GrupoEstadoDto activoCorriente = grupoFiltrado("Activo corriente", cuentas, saldos,
                cuenta -> "ACTIVO".equals(cuenta.getTipo())
                        && ACTIVO_CORRIENTE.contains(prefijo(cuenta.getCodigo())));
        GrupoEstadoDto activoNoCorriente = grupoFiltrado("Activo no corriente", cuentas, saldos,
                cuenta -> "ACTIVO".equals(cuenta.getTipo())
                        && !ACTIVO_CORRIENTE.contains(prefijo(cuenta.getCodigo())));
        GrupoEstadoDto pasivoCorriente = grupoFiltrado("Pasivo corriente", cuentas, saldos,
                cuenta -> "PASIVO".equals(cuenta.getTipo())
                        && PASIVO_CORRIENTE.contains(prefijo(cuenta.getCodigo())));
        GrupoEstadoDto pasivoNoCorriente = grupoFiltrado("Pasivo no corriente", cuentas, saldos,
                cuenta -> "PASIVO".equals(cuenta.getTipo())
                        && !PASIVO_CORRIENTE.contains(prefijo(cuenta.getCodigo())));
        GrupoEstadoDto patrimonio = grupoFiltrado("Patrimonio", cuentas, saldos,
                cuenta -> "PATRIMONIO".equals(cuenta.getTipo()));
        GrupoEstadoDto ingresos = grupoFiltrado("Ingresos", cuentas, saldosEjercicio,
                cuenta -> "INGRESO".equals(cuenta.getTipo()));
        GrupoEstadoDto gastos = grupoFiltrado("Gastos", cuentas, saldosEjercicio,
                cuenta -> "EGRESO".equals(cuenta.getTipo()));

        BigDecimal totalActivo = activoCorriente.total().add(activoNoCorriente.total());
        BigDecimal totalPasivo = pasivoCorriente.total().add(pasivoNoCorriente.total());
        BigDecimal totalPatrimonio = patrimonio.total();
        BigDecimal totalPasivoPatrimonio = totalPasivo.add(totalPatrimonio);
        BigDecimal resultadoEjercicio = ingresos.total().subtract(gastos.total());
        boolean ecuacionCuadra = totalActivo.compareTo(totalPasivoPatrimonio.add(resultadoEjercicio)) == 0;

        return new EstadoFinancieroNiifDto("Balance general NIIF", fechaCorte,
                totalActivo, totalPasivo, totalPatrimonio, totalPasivoPatrimonio, resultadoEjercicio,
                ecuacionCuadra, activoCorriente.total(), activoNoCorriente.total(),
                pasivoCorriente.total(), pasivoNoCorriente.total(),
                List.of(activoCorriente, activoNoCorriente, pasivoCorriente, pasivoNoCorriente, patrimonio));
    }

    public EstadoFinancieroComparativoDto balanceGeneralComparativo(Long empresaId,
                                                                    LocalDate desdeActual,
                                                                    LocalDate hastaActual,
                                                                    LocalDate desdeComparativo,
                                                                    LocalDate hastaComparativo) {
        return comparar("Balance general comparativo", desdeActual, hastaActual,
                desdeComparativo, hastaComparativo,
                balanceGeneral(empresaId, hastaActual), balanceGeneral(empresaId, hastaComparativo));
    }

    public EstadoFinancieroComparativoDto estadoResultadosComparativo(Long empresaId,
                                                                      LocalDate fechaDesde,
                                                                      LocalDate fechaHasta,
                                                                      LocalDate fechaDesdeComparativa,
                                                                      LocalDate fechaHastaComparativa) {
        return comparar("Estado de resultados comparativo", fechaDesde, fechaHasta,
                fechaDesdeComparativa, fechaHastaComparativa,
                estadoResultados(empresaId, fechaDesde, fechaHasta),
                estadoResultados(empresaId, fechaDesdeComparativa, fechaHastaComparativa));
    }

    public EstadoFinancieroDto estadoResultados(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta) {
        Map<String, CuentaContableJpa> cuentas = servicioPlanCuentas.asegurar(empresaId);
        Map<String, BigDecimal> saldos = saldosPorCuenta(empresaId, fechaDesde, fechaHasta);
        GrupoEstadoDto ingresos = grupo("Ingresos", "INGRESO", cuentas, saldos);
        GrupoEstadoDto gastos = grupo("Gastos", "EGRESO", cuentas, saldos);
        return new EstadoFinancieroDto("Estado de resultados", fechaDesde, fechaHasta,
                List.of(ingresos, gastos), ingresos.total().subtract(gastos.total()));
    }

    public EstadoResultadosNiifDto estadoResultadosNiif(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta) {
        Map<String, CuentaContableJpa> cuentas = servicioPlanCuentas.asegurar(empresaId);
        Map<String, BigDecimal> saldos = saldosPorCuenta(empresaId, fechaDesde, fechaHasta);
        GrupoEstadoDto ingresos = grupo("Ingresos", "INGRESO", cuentas, saldos);
        GrupoEstadoDto gastos = grupo("Gastos", "EGRESO", cuentas, saldos);
        GrupoEstadoDto ingresosOperacionales = grupoFiltrado("Ingresos operacionales", cuentas, saldos,
                cuenta -> "INGRESO".equals(cuenta.getTipo()) && clase(cuenta.getCodigo()).equals("4"));
        GrupoEstadoDto costoVentas = grupoFiltrado("Costo de ventas", cuentas, saldos,
                cuenta -> "EGRESO".equals(cuenta.getTipo()) && clase(cuenta.getCodigo()).equals("5"));
        GrupoEstadoDto gastosOperacionales = grupoFiltrado("Gastos operacionales", cuentas, saldos,
                cuenta -> "EGRESO".equals(cuenta.getTipo()) && clase(cuenta.getCodigo()).equals("6"));
        GrupoEstadoDto gastosNoOperacionales = grupoFiltrado("Gastos no operacionales", cuentas, saldos,
                cuenta -> "EGRESO".equals(cuenta.getTipo())
                        && !Set.of("5", "6").contains(clase(cuenta.getCodigo())));
        BigDecimal utilidadBruta = ingresosOperacionales.total().subtract(costoVentas.total());
        BigDecimal utilidadOperacional = utilidadBruta.subtract(gastosOperacionales.total());
        BigDecimal resultadoEjercicio = ingresos.total().subtract(gastos.total());
        return new EstadoResultadosNiifDto("Estado de resultados NIIF", fechaDesde, fechaHasta,
                ingresos.total(), ingresosOperacionales.total(), costoVentas.total(), utilidadBruta,
                gastosOperacionales.total(), utilidadOperacional, gastosNoOperacionales.total(),
                resultadoEjercicio,
                List.of(ingresosOperacionales, costoVentas, gastosOperacionales, gastosNoOperacionales));
    }

    public FlujoEfectivoDto flujoEfectivo(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta) {
        List<MovimientoContableDto> movimientos = new ArrayList<>();
        BigDecimal entradas = CERO;
        BigDecimal salidas = CERO;
        BigDecimal acumulado = CERO;
        for (AsientoContableJpa asiento : asientosOrdenados(empresaId, fechaDesde, fechaHasta)) {
            for (AsientoContableLineaJpa linea : lineasFiltradas(asiento, null, null, null)) {
                String codigo = linea.getCuentaContable().getCodigo();
                if (!codigo.startsWith("11")) {
                    continue;
                }
                BigDecimal debito = escala(linea.getDebito());
                BigDecimal credito = escala(linea.getCredito());
                acumulado = acumulado.add(debito.subtract(credito));
                entradas = entradas.add(debito);
                salidas = salidas.add(credito);
                movimientos.add(new MovimientoContableDto(codigo, linea.getCuentaContable().getNombre(),
                        asiento.getFecha(), asiento.getNumero(), linea.getDescripcion(),
                        debito, credito, acumulado, linea.getCentroCostoId(), linea.getTerceroId()));
            }
        }
        return new FlujoEfectivoDto(fechaDesde, fechaHasta, movimientos, entradas, salidas,
                entradas.subtract(salidas));
    }

    private List<MovimientoContableDto> movimientos(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta,
                                                    String codigoCuenta, Long centroCostoId, Long terceroId) {
        Map<String, BigDecimal> saldos = new HashMap<>();
        List<MovimientoContableDto> movimientos = new ArrayList<>();
        for (AsientoContableJpa asiento : asientosOrdenados(empresaId, fechaDesde, fechaHasta)) {
            for (AsientoContableLineaJpa linea : lineasFiltradas(asiento, codigoCuenta, centroCostoId, terceroId)) {
                CuentaContableJpa cuenta = linea.getCuentaContable();
                BigDecimal saldo = saldos.getOrDefault(cuenta.getCodigo(), CERO)
                        .add(importe(cuenta, linea.getDebito(), linea.getCredito()));
                saldos.put(cuenta.getCodigo(), saldo);
                movimientos.add(new MovimientoContableDto(cuenta.getCodigo(), cuenta.getNombre(),
                        asiento.getFecha(), asiento.getNumero(), linea.getDescripcion(),
                        escala(linea.getDebito()), escala(linea.getCredito()), saldo,
                        linea.getCentroCostoId(), linea.getTerceroId()));
            }
        }
        return movimientos;
    }

    private Map<String, BigDecimal> saldosPorCuenta(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta) {
        Map<String, BigDecimal> saldos = new HashMap<>();
        for (AsientoContableJpa asiento : asientosOrdenados(empresaId, fechaDesde, fechaHasta)) {
            for (AsientoContableLineaJpa linea : asiento.getLineas()) {
                CuentaContableJpa cuenta = linea.getCuentaContable();
                saldos.merge(cuenta.getCodigo(),
                        importe(cuenta, linea.getDebito(), linea.getCredito()), BigDecimal::add);
            }
        }
        return saldos;
    }

    @Transactional(readOnly = true)
    public PaginaDto<MovimientoContableDto> reportePorTerceroConAsiento(Long empresaId, LocalDate fechaDesde,
                                                                          LocalDate fechaHasta, int pagina, int tamano) {
        if (jdbc == null) {
            throw new IllegalStateException("El reporte SQL requiere acceso a base de datos");
        }
        List<MovimientoContableDto> lista = jdbc.query("""
                SELECT a.id AS asiento_id,
                       cc.codigo AS codigo_cuenta,
                       cc.nombre AS nombre_cuenta,
                       l.descripcion,
                       a.fecha,
                       a.numero AS numero_asiento,
                       COALESCE(tc.numero_documento, 'SIN_TERCERO') AS tercero_codigo,
                       tc.nombre AS tercero_nombre,
                       l.debito,
                       l.credito,
                       l.centro_costo_id,
                       l.base_imponible,
                       l.impuesto_codigo,
                       CASE WHEN cc.naturaleza = 'ACREEDORA'
                              THEN COALESCE(l.credito, 0) - COALESCE(l.debito, 0)
                              ELSE COALESCE(l.debito, 0) - COALESCE(l.credito, 0) END AS saldo
                FROM asiento_contable_linea l
                JOIN asiento_contable a ON a.id = l.asiento_contable_id
                LEFT JOIN tercero tc ON tc.id = a.tercero_id
                WHERE a.empresa_id = ? AND a.estado IN ('CONTABILIZADO', 'APROBADO', 'CERRADO')
                  AND (CAST(? AS DATE) IS NULL OR a.fecha >= CAST(? AS DATE))
                  AND (CAST(? AS DATE) IS NULL OR a.fecha <= CAST(? AS DATE))
                ORDER BY a.fecha DESC, a.numero DESC
                """, (rs, row) -> new MovimientoContableDto(
                rs.getString("codigo_cuenta"),
                rs.getString("nombre_cuenta"),
                rs.getDate("fecha").toLocalDate(),
                rs.getString("numero_asiento"),
                rs.getString("descripcion"),
                rs.getBigDecimal("debito"),
                rs.getBigDecimal("credito"),
                rs.getBigDecimal("saldo"),
                rs.getLong("centro_costo_id"),
                rs.getLong("tercero_codigo"),
                rs.getLong("asiento_id"),
                rs.getString("tercero_nombre"))
                , empresaId, fechaDesde, fechaDesde, fechaHasta)
                .stream().collect(Collectors.toList());
        return paginar(lista, pagina, tamano);
    }

    private GrupoEstadoDto grupo(String nombre, String tipo, Map<String, CuentaContableJpa> cuentas,
                                 Map<String, BigDecimal> saldos) {
        List<SaldoCuentaDto> filas = new ArrayList<>();
        BigDecimal total = CERO;
        for (CuentaContableJpa cuenta : cuentas.values().stream()
                .filter(cuenta -> tipo.equals(cuenta.getTipo()))
                .sorted(Comparator.comparing(CuentaContableJpa::getCodigo)).toList()) {
            BigDecimal saldo = saldos.getOrDefault(cuenta.getCodigo(), CERO);
            if (saldo.signum() == 0) {
                continue;
            }
            filas.add(new SaldoCuentaDto(cuenta.getCodigo(), cuenta.getNombre(), cuenta.getTipo(),
                    cuenta.getNaturaleza(), CERO, CERO, CERO, saldo));
            total = total.add(saldo);
        }
        return new GrupoEstadoDto(nombre, filas, total);
    }

    private GrupoEstadoDto grupoFiltrado(String nombre, Map<String, CuentaContableJpa> cuentas,
                                         Map<String, BigDecimal> saldos,
                                         Predicate<CuentaContableJpa> filtro) {
        List<SaldoCuentaDto> filas = new ArrayList<>();
        BigDecimal total = CERO;
        for (CuentaContableJpa cuenta : cuentas.values().stream()
                .filter(filtro)
                .sorted(Comparator.comparing(CuentaContableJpa::getCodigo)).toList()) {
            BigDecimal saldo = saldos.getOrDefault(cuenta.getCodigo(), CERO);
            if (saldo.signum() == 0) {
                continue;
            }
            filas.add(new SaldoCuentaDto(cuenta.getCodigo(), cuenta.getNombre(), cuenta.getTipo(),
                    cuenta.getNaturaleza(), CERO, CERO, CERO, saldo));
            total = total.add(saldo);
        }
        return new GrupoEstadoDto(nombre, filas, total);
    }

    private EstadoFinancieroComparativoDto comparar(String titulo,
                                                    LocalDate desdeActual,
                                                    LocalDate hastaActual,
                                                    LocalDate desdeComparativo,
                                                    LocalDate hastaComparativo,
                                                    EstadoFinancieroDto actual,
                                                    EstadoFinancieroDto comparativo) {
        Map<String, GrupoEstadoDto> actualPorNombre = actual.grupos().stream()
                .collect(Collectors.toMap(GrupoEstadoDto::nombre, grupo -> grupo,
                        (primero, segundo) -> primero, LinkedHashMap::new));
        Map<String, GrupoEstadoDto> comparativoPorNombre = comparativo.grupos().stream()
                .collect(Collectors.toMap(GrupoEstadoDto::nombre, grupo -> grupo,
                        (primero, segundo) -> primero, LinkedHashMap::new));

        LinkedHashSet<String> nombres = new LinkedHashSet<>(actualPorNombre.keySet());
        nombres.addAll(comparativoPorNombre.keySet());

        List<GrupoEstadoComparativoDto> grupos = nombres.stream()
                .map(nombre -> compararGrupo(nombre, actualPorNombre.get(nombre),
                        comparativoPorNombre.get(nombre)))
                .toList();

        return new EstadoFinancieroComparativoDto(titulo, desdeActual, hastaActual,
                desdeComparativo, hastaComparativo, grupos, total(actual), total(comparativo));
    }

    private GrupoEstadoComparativoDto compararGrupo(String nombre,
                                                    GrupoEstadoDto actual,
                                                    GrupoEstadoDto comparativo) {
        Map<String, SaldoCuentaDto> cuentasActual = indexar(actual);
        Map<String, SaldoCuentaDto> cuentasComparativo = indexar(comparativo);
        TreeSet<String> codigos = new TreeSet<>(cuentasActual.keySet());
        codigos.addAll(cuentasComparativo.keySet());

        List<CuentaComparativaDto> filas = codigos.stream()
                .map(codigo -> {
                    SaldoCuentaDto filaActual = cuentasActual.get(codigo);
                    SaldoCuentaDto filaComparativa = cuentasComparativo.get(codigo);
                    String nombreCuenta = filaActual != null ? filaActual.nombre() : filaComparativa.nombre();
                    return new CuentaComparativaDto(codigo, nombreCuenta,
                            saldoFinal(filaActual), saldoFinal(filaComparativa));
                })
                .toList();

        return new GrupoEstadoComparativoDto(nombre, filas, total(actual), total(comparativo));
    }

    private static Map<String, SaldoCuentaDto> indexar(GrupoEstadoDto grupo) {
        if (grupo == null) {
            return Map.of();
        }
        return grupo.cuentas().stream()
                .collect(Collectors.toMap(SaldoCuentaDto::codigo, cuenta -> cuenta,
                        (primero, segundo) -> primero, LinkedHashMap::new));
    }

    private static BigDecimal total(GrupoEstadoDto grupo) {
        return grupo == null ? CERO : grupo.total();
    }

    private static BigDecimal total(EstadoFinancieroDto estado) {
        return estado == null ? CERO : estado.total();
    }

    private static BigDecimal saldoFinal(SaldoCuentaDto cuenta) {
        return cuenta == null ? CERO : cuenta.saldoFinal();
    }

    private static String prefijo(String codigo) {
        if (codigo == null) {
            return "";
        }
        return codigo.length() >= 2 ? codigo.substring(0, 2) : codigo;
    }

    private static String clase(String codigo) {
        if (codigo == null || codigo.isEmpty()) {
            return "";
        }
        return codigo.substring(0, 1);
    }

    private List<AsientoContableJpa> asientosOrdenados(Long empresaId, LocalDate fechaDesde, LocalDate fechaHasta) {
        return asientoRepository.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream()
                .filter(asiento -> enRango(asiento.getFecha(), fechaDesde, fechaHasta))
                .filter(asiento -> ESTADOS_VALIDOS.contains(asiento.getEstado()))
                .sorted(Comparator.comparing(AsientoContableJpa::getFecha)
                        .thenComparing(AsientoContableJpa::getNumero,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private static List<AsientoContableLineaJpa> lineasFiltradas(AsientoContableJpa asiento, String codigoCuenta,
                                                                 Long centroCostoId, Long terceroId) {
        return asiento.getLineas().stream()
                .filter(linea -> codigoCuenta == null
                        || codigoCuenta.equals(linea.getCuentaContable().getCodigo()))
                .filter(linea -> centroCostoId == null || centroCostoId.equals(linea.getCentroCostoId()))
                .filter(linea -> terceroId == null || terceroId.equals(linea.getTerceroId()))
                .sorted(Comparator.comparingInt(AsientoContableLineaJpa::getNumeroLinea))
                .toList();
    }

    private static AsientoContableDto mapear(AsientoContableJpa asiento, Long centroCostoId, Long terceroId) {
        List<AsientoContableLineaDto> lineas = lineasFiltradas(asiento, null, centroCostoId, terceroId).stream()
                .map(linea -> new AsientoContableLineaDto(linea.getId(),
                        linea.getCuentaContable().getCodigo(),
                        linea.getCuentaContable().getNombre(),
                        linea.getDescripcion(),
                        escala(linea.getDebito()),
                        escala(linea.getCredito())))
                .toList();
        BigDecimal debito = lineas.stream().map(AsientoContableLineaDto::debito)
                .reduce(CERO, BigDecimal::add);
        BigDecimal credito = lineas.stream().map(AsientoContableLineaDto::credito)
                .reduce(CERO, BigDecimal::add);
        return new AsientoContableDto(asiento.getId(), asiento.getEmpresaId(), asiento.getNumero(),
                asiento.getFecha(), asiento.getDescripcion(), asiento.getDocumentoTipo(),
                asiento.getDocumentoId(), asiento.getTipoEvento(), asiento.getOrigen(),
                asiento.getOrigenId(), asiento.getEstado(), debito, credito, asiento.getValorTotal(),
                asiento.getValorImpuestos(), asiento.getValorRetenciones(), asiento.getCreatedAt(), lineas);
    }

    private static boolean enRango(LocalDate fecha, LocalDate fechaDesde, LocalDate fechaHasta) {
        return fecha != null
                && (fechaDesde == null || !fecha.isBefore(fechaDesde))
                && (fechaHasta == null || !fecha.isAfter(fechaHasta));
    }

    private static BigDecimal importe(CuentaContableJpa cuenta, BigDecimal debito, BigDecimal credito) {
        BigDecimal debitoEscalado = escala(debito);
        BigDecimal creditoEscalado = escala(credito);
        if ("ACREEDORA".equals(cuenta.getNaturaleza())) {
            return creditoEscalado.subtract(debitoEscalado);
        }
        return debitoEscalado.subtract(creditoEscalado);
    }

    private static BigDecimal escala(BigDecimal valor) {
        if (valor == null) {
            return CERO;
        }
        return valor.setScale(2, RoundingMode.HALF_UP);
    }


@Transactional(readOnly = true)
    public List<MovimientoContableDto> reporteLineasDetalladas(Long empresaId, LocalDate fechaDesde,
                                                               LocalDate fechaHasta) {
        if (jdbc == null) {
            throw new IllegalStateException("El reporte SQL requiere acceso a base de datos");
        }
        return jdbc.query("""
                SELECT l.id,
                       cc.codigo AS codigo_cuenta,
                       cc.nombre AS nombre_cuenta,
                       l.descripcion,
                       l.centro_costo_id,
                       l.tercero_id,
                       l.base_imponible,
                       l.impuesto_codigo,
                       l.debito,
                       l.credito,
                       a.numero AS numero_asiento,
                       a.fecha AS fecha_asiento
                FROM asiento_contable_linea l
                JOIN asiento_contable a ON a.id = l.asiento_contable_id
                JOIN cuenta_contable cc ON cc.id = l.cuenta_contable_id
                WHERE a.empresa_id = ? AND a.estado IN ('CONTABILIZADO', 'APROBADO', 'CERRADO')
                  AND (CAST(? AS DATE) IS NULL OR a.fecha >= CAST(? AS DATE))
                  AND (CAST(? AS DATE) IS NULL OR a.fecha <= CAST(? AS DATE))
                ORDER BY a.fecha DESC, a.numero DESC
                """, (rs, row) -> new MovimientoContableDto(
                rs.getString("codigo_cuenta"),
                rs.getString("nombre_cuenta"),
                null,
                null,
                rs.getString("descripcion"),
                rs.getBigDecimal("debito"),
                rs.getBigDecimal("credito"),
                null,
                rs.getLong("centro_costo_id"),
                rs.getLong("tercero_id"))
                , empresaId, fechaDesde, fechaDesde, fechaHasta);
    }

    private static <T> PaginaDto<T> paginar(List<T> contenido, int pagina, int tamano) {
        int paginaNormalizada = Math.max(pagina, 0);
        int tamanoNormalizado = Math.min(Math.max(tamano, 1), TAMANO_MAXIMO);
        int desde = Math.min(paginaNormalizada * tamanoNormalizado, contenido.size());
        int hasta = Math.min(desde + tamanoNormalizado, contenido.size());
        int totalPaginas = (int) Math.ceil((double) contenido.size() / tamanoNormalizado);
        return new PaginaDto<>(contenido.subList(desde, hasta), paginaNormalizada, tamanoNormalizado,
                contenido.size(), totalPaginas, paginaNormalizada == 0,
                totalPaginas == 0 || paginaNormalizada >= totalPaginas - 1);
    }
}
