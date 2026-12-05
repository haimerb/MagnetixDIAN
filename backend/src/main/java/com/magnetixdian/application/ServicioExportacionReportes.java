package com.magnetixdian.application;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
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
import com.magnetixdian.interfaces.dto.SaldoCuentaDto;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

@Service
public class ServicioExportacionReportes {

    private static final int TAMANO_PAGINA_EXPORT = 200;
    private static final String FORMATO_XLSX = "xlsx";
    private static final String FORMATO_PDF = "pdf";

    private final ServicioReportesContables servicioReportes;

    public ServicioExportacionReportes(ServicioReportesContables servicioReportes) {
        this.servicioReportes = servicioReportes;
    }

    public byte[] exportar(Long empresaId, String reporte, String formato, LocalDate fechaDesde,
                           LocalDate fechaHasta, LocalDate fechaCorte, String codigoCuenta,
                           Long centroCostoId, Long terceroId) {
        return exportar(empresaId, reporte, formato, fechaDesde, fechaHasta, fechaCorte, codigoCuenta,
                centroCostoId, terceroId, null, null, null);
    }

    public byte[] exportar(Long empresaId, String reporte, String formato, LocalDate fechaDesde,
                           LocalDate fechaHasta, LocalDate fechaCorte, String codigoCuenta,
                           Long centroCostoId, Long terceroId, LocalDate fechaComparativa,
                           LocalDate fechaDesdeComparativa, LocalDate fechaHastaComparativa) {
        String formatoNormalizado = normalizarFormato(formato);
        String reporteNormalizado = normalizarReporte(reporte);
        return switch (reporteNormalizado) {
            case "libro-diario" -> exportarLibroDiario(empresaId, formatoNormalizado, fechaDesde, fechaHasta,
                    centroCostoId, terceroId);
            case "libro-mayor" -> exportarLibroMayor(empresaId, formatoNormalizado, fechaDesde, fechaHasta,
                    codigoCuenta, centroCostoId, terceroId);
            case "auxiliares" -> exportarAuxiliares(empresaId, formatoNormalizado, fechaDesde, fechaHasta,
                    codigoCuenta, centroCostoId, terceroId);
            case "balance-comprobacion" -> exportarBalanceComprobacion(empresaId, formatoNormalizado,
                    fechaDesde, fechaHasta);
            case "balance-general" -> exportarBalanceGeneral(empresaId, formatoNormalizado, fechaCorte);
            case "balance-general-niif" -> exportarBalanceGeneralNiif(empresaId, formatoNormalizado, fechaCorte);
            case "balance-general-comparativo" -> exportarBalanceGeneralComparativo(empresaId, formatoNormalizado,
                    fechaCorte, fechaComparativa);
            case "estado-resultados" -> exportarEstadoResultados(empresaId, formatoNormalizado, fechaDesde, fechaHasta);
            case "estado-resultados-niif" -> exportarEstadoResultadosNiif(empresaId, formatoNormalizado,
                    fechaDesde, fechaHasta);
            case "estado-resultados-comparativo" -> exportarEstadoResultadosComparativo(empresaId,
                    formatoNormalizado, fechaDesde, fechaHasta, fechaDesdeComparativa, fechaHastaComparativa);
            case "flujo-efectivo" -> exportarFlujoEfectivo(empresaId, formatoNormalizado, fechaDesde, fechaHasta);
            default -> throw new IllegalArgumentException("Reporte no soportado: " + reporte);
        };
    }

    private byte[] exportarLibroDiario(Long empresaId, String formato, LocalDate fechaDesde, LocalDate fechaHasta,
                                       Long centroCostoId, Long terceroId) {
        List<AsientoContableDto> asientos = obtenerTodasLasPaginas(pagina -> servicioReportes.libroDiario(
                empresaId, fechaDesde, fechaHasta, centroCostoId, terceroId, pagina, TAMANO_PAGINA_EXPORT));
        String titulo = "Libro diario";
        String subtitulo = subtituloRango(fechaDesde, fechaHasta);
        List<String> cabeceras = List.of("Fecha", "Número", "Descripción", "Cuenta", "Nombre cuenta",
                "Detalle línea", "Débito", "Crédito", "Estado");
        List<List<Object>> filas = new ArrayList<>();
        for (AsientoContableDto asiento : asientos) {
            List<AsientoContableLineaDto> lineas = asiento.lineas() == null ? List.of() : asiento.lineas();
            if (lineas.isEmpty()) {
                filas.add(Arrays.asList(asiento.fecha(), asiento.numero(), asiento.descripcion(), "", "", "",
                        asiento.totalDebito(), asiento.totalCredito(), asiento.estado()));
                continue;
            }
            for (AsientoContableLineaDto linea : lineas) {
                filas.add(Arrays.asList(asiento.fecha(), asiento.numero(), asiento.descripcion(),
                        linea.codigoCuenta(), linea.nombreCuenta(), linea.descripcion(),
                        linea.debito(), linea.credito(), asiento.estado()));
            }
        }
        return FORMATO_XLSX.equals(formato)
                ? xlsx(titulo, cabeceras, filas)
                : pdf(titulo, subtitulo, cabeceras, filas, true);
    }

    private byte[] exportarLibroMayor(Long empresaId, String formato, LocalDate fechaDesde, LocalDate fechaHasta,
                                      String codigoCuenta, Long centroCostoId, Long terceroId) {
        List<MovimientoContableDto> movimientos = obtenerTodasLasPaginas(pagina -> servicioReportes.libroMayor(
                empresaId, fechaDesde, fechaHasta, codigoCuenta, centroCostoId, terceroId, pagina, TAMANO_PAGINA_EXPORT));
        return exportarMovimientos("Libro mayor", formato, fechaDesde, fechaHasta, movimientos);
    }

    private byte[] exportarAuxiliares(Long empresaId, String formato, LocalDate fechaDesde, LocalDate fechaHasta,
                                      String codigoCuenta, Long centroCostoId, Long terceroId) {
        List<MovimientoContableDto> movimientos = obtenerTodasLasPaginas(pagina -> servicioReportes.auxiliar(
                empresaId, fechaDesde, fechaHasta, codigoCuenta, centroCostoId, terceroId, pagina, TAMANO_PAGINA_EXPORT));
        return exportarMovimientos("Auxiliares", formato, fechaDesde, fechaHasta, movimientos);
    }

    private byte[] exportarMovimientos(String titulo, String formato, LocalDate fechaDesde, LocalDate fechaHasta,
                                       List<MovimientoContableDto> movimientos) {
        String subtitulo = subtituloRango(fechaDesde, fechaHasta);
        List<String> cabeceras = List.of("Fecha", "Asiento", "Código cuenta", "Nombre cuenta",
                "Descripción", "Débito", "Crédito", "Saldo", "Centro costo", "Tercero");
        List<List<Object>> filas = new ArrayList<>();
        for (MovimientoContableDto m : movimientos) {
            filas.add(Arrays.asList(m.fecha(), m.numeroAsiento(), m.codigoCuenta(), m.nombreCuenta(),
                    m.descripcion(), m.debito(), m.credito(), m.saldo(), m.centroCostoId(), m.terceroId()));
        }
        return FORMATO_XLSX.equals(formato)
                ? xlsx(titulo, cabeceras, filas)
                : pdf(titulo, subtitulo, cabeceras, filas, true);
    }

    private byte[] exportarBalanceComprobacion(Long empresaId, String formato, LocalDate fechaDesde,
                                               LocalDate fechaHasta) {
        BalanceComprobacionDto balance = servicioReportes.balanceComprobacion(empresaId, fechaDesde, fechaHasta);
        String titulo = "Balance de comprobación";
        String subtitulo = subtituloRango(fechaDesde, fechaHasta);
        List<String> cabeceras = List.of("Código", "Nombre", "Tipo", "Naturaleza",
                "Saldo inicial", "Débito", "Crédito", "Saldo final");
        List<List<Object>> filas = new ArrayList<>();
        List<SaldoCuentaDto> cuentas = balance.cuentas() == null ? List.of() : balance.cuentas();
        for (SaldoCuentaDto c : cuentas) {
            filas.add(Arrays.asList(c.codigo(), c.nombre(), c.tipo(), c.naturaleza(),
                    c.saldoInicial(), c.debito(), c.credito(), c.saldoFinal()));
        }
        filas.add(Arrays.asList("TOTAL", "", "", "", balance.totalSaldoInicial(), balance.totalDebito(),
                balance.totalCredito(), balance.totalSaldoFinal()));
        return FORMATO_XLSX.equals(formato)
                ? xlsx(titulo, cabeceras, filas)
                : pdf(titulo, subtitulo, cabeceras, filas, true);
    }

    private byte[] exportarBalanceGeneral(Long empresaId, String formato, LocalDate fechaCorte) {
        LocalDate corte = fechaCorte != null ? fechaCorte : LocalDate.now();
        EstadoFinancieroDto estado = servicioReportes.balanceGeneral(empresaId, corte);
        return exportarEstadoFinanciero(estado, formato, "Corte: " + corte);
    }

    private byte[] exportarEstadoResultados(Long empresaId, String formato, LocalDate fechaDesde, LocalDate fechaHasta) {
        EstadoFinancieroDto estado = servicioReportes.estadoResultados(empresaId, fechaDesde, fechaHasta);
        return exportarEstadoFinanciero(estado, formato, subtituloRango(fechaDesde, fechaHasta));
    }

    private byte[] exportarEstadoResultadosNiif(Long empresaId, String formato, LocalDate fechaDesde,
                                                LocalDate fechaHasta) {
        EstadoResultadosNiifDto estado = servicioReportes.estadoResultadosNiif(empresaId, fechaDesde, fechaHasta);
        String titulo = estado.titulo() == null ? "Estado de resultados NIIF" : estado.titulo();
        String subtitulo = subtituloRango(fechaDesde, fechaHasta);
        List<String> cabeceras = List.of("Grupo", "Código", "Nombre", "Tipo", "Naturaleza",
                "Saldo inicial", "Débito", "Crédito", "Saldo final");
        List<List<Object>> filas = new ArrayList<>();
        List<GrupoEstadoDto> grupos = estado.grupos() == null ? List.of() : estado.grupos();
        for (GrupoEstadoDto grupo : grupos) {
            List<SaldoCuentaDto> cuentas = grupo.cuentas() == null ? List.of() : grupo.cuentas();
            for (SaldoCuentaDto c : cuentas) {
                filas.add(Arrays.asList(grupo.nombre(), c.codigo(), c.nombre(), c.tipo(), c.naturaleza(),
                        c.saldoInicial(), c.debito(), c.credito(), c.saldoFinal()));
            }
            filas.add(Arrays.asList(grupo.nombre(), "TOTAL", "", "", "", null, null, null, grupo.total()));
        }
        filas.add(Arrays.asList("RESUMEN", "Ingresos operacionales", "", "", "", null, null, null,
                estado.totalIngresosOperacionales()));
        filas.add(Arrays.asList("RESUMEN", "Costo de ventas", "", "", "", null, null, null,
                estado.totalCostoVentas()));
        filas.add(Arrays.asList("RESUMEN", "Utilidad bruta", "", "", "", null, null, null,
                estado.utilidadBruta()));
        filas.add(Arrays.asList("RESUMEN", "Gastos operacionales", "", "", "", null, null, null,
                estado.totalGastosOperacionales()));
        filas.add(Arrays.asList("RESUMEN", "Utilidad operacional", "", "", "", null, null, null,
                estado.utilidadOperacional()));
        filas.add(Arrays.asList("RESUMEN", "Gastos no operacionales", "", "", "", null, null, null,
                estado.totalGastosNoOperacionales()));
        filas.add(Arrays.asList("RESUMEN", "Resultado del ejercicio", "", "", "", null, null, null,
                estado.resultadoEjercicio()));
        return FORMATO_XLSX.equals(formato)
                ? xlsx(titulo, cabeceras, filas)
                : pdf(titulo, subtitulo, cabeceras, filas, true);
    }

    private byte[] exportarBalanceGeneralNiif(Long empresaId, String formato, LocalDate fechaCorte) {
        LocalDate corte = fechaCorte != null ? fechaCorte : LocalDate.now();
        EstadoFinancieroNiifDto estado = servicioReportes.balanceGeneralNiif(empresaId, corte);
        String titulo = estado.titulo() == null ? "Balance general NIIF" : estado.titulo();
        String subtitulo = "Corte: " + corte;
        List<String> cabeceras = List.of("Grupo", "Código", "Nombre", "Tipo", "Naturaleza",
                "Saldo inicial", "Débito", "Crédito", "Saldo final");
        List<List<Object>> filas = new ArrayList<>();
        List<GrupoEstadoDto> grupos = estado.grupos() == null ? List.of() : estado.grupos();
        for (GrupoEstadoDto grupo : grupos) {
            List<SaldoCuentaDto> cuentas = grupo.cuentas() == null ? List.of() : grupo.cuentas();
            for (SaldoCuentaDto c : cuentas) {
                filas.add(Arrays.asList(grupo.nombre(), c.codigo(), c.nombre(), c.tipo(), c.naturaleza(),
                        c.saldoInicial(), c.debito(), c.credito(), c.saldoFinal()));
            }
            filas.add(Arrays.asList(grupo.nombre(), "TOTAL", "", "", "", null, null, null, grupo.total()));
        }
        filas.add(Arrays.asList("RESUMEN", "Activo corriente", "", "", "", null, null, null,
                estado.totalActivoCorriente()));
        filas.add(Arrays.asList("RESUMEN", "Activo no corriente", "", "", "", null, null, null,
                estado.totalActivoNoCorriente()));
        filas.add(Arrays.asList("RESUMEN", "Total activo", "", "", "", null, null, null, estado.totalActivo()));
        filas.add(Arrays.asList("RESUMEN", "Pasivo corriente", "", "", "", null, null, null,
                estado.totalPasivoCorriente()));
        filas.add(Arrays.asList("RESUMEN", "Pasivo no corriente", "", "", "", null, null, null,
                estado.totalPasivoNoCorriente()));
        filas.add(Arrays.asList("RESUMEN", "Total pasivo", "", "", "", null, null, null, estado.totalPasivo()));
        filas.add(Arrays.asList("RESUMEN", "Patrimonio", "", "", "", null, null, null, estado.totalPatrimonio()));
        filas.add(Arrays.asList("RESUMEN", "Resultado del ejercicio", "", "", "", null, null, null,
                estado.resultadoEjercicio()));
        filas.add(Arrays.asList("RESUMEN", "Pasivo + patrimonio + resultado", "", "", "", null, null, null,
                estado.totalPasivoPatrimonio()));
        filas.add(Arrays.asList("RESUMEN", "Ecuación", "", "", "", null, null, null,
                estado.ecuacionCuadra() ? "CUADRA" : "NO CUADRA"));
        return FORMATO_XLSX.equals(formato)
                ? xlsx(titulo, cabeceras, filas)
                : pdf(titulo, subtitulo, cabeceras, filas, true);
    }

    private byte[] exportarBalanceGeneralComparativo(Long empresaId, String formato, LocalDate fechaCorte,
                                                     LocalDate fechaComparativa) {
        LocalDate corte = fechaCorte != null ? fechaCorte : LocalDate.now();
        LocalDate comparativo = fechaComparativa != null ? fechaComparativa : corte.minusYears(1);
        EstadoFinancieroComparativoDto estado = servicioReportes.balanceGeneralComparativo(
                empresaId, null, corte, null, comparativo);
        return exportarEstadoComparativo(estado, formato, "Corte actual: " + corte + " | Corte anterior: " + comparativo);
    }

    private byte[] exportarEstadoResultadosComparativo(Long empresaId, String formato, LocalDate fechaDesde,
                                                       LocalDate fechaHasta, LocalDate fechaDesdeComparativa,
                                                       LocalDate fechaHastaComparativa) {
        LocalDate desde = fechaDesde != null ? fechaDesde : LocalDate.now().withDayOfMonth(1);
        LocalDate hasta = fechaHasta != null ? fechaHasta : LocalDate.now();
        LocalDate desdeComparativo = fechaDesdeComparativa != null ? fechaDesdeComparativa : desde.minusYears(1);
        LocalDate hastaComparativo = fechaHastaComparativa != null ? fechaHastaComparativa : hasta.minusYears(1);
        EstadoFinancieroComparativoDto estado = servicioReportes.estadoResultadosComparativo(
                empresaId, desde, hasta, desdeComparativo, hastaComparativo);
        String subtitulo = "Actual: " + desde + " a " + hasta + " | Anterior: "
                + desdeComparativo + " a " + hastaComparativo;
        return exportarEstadoComparativo(estado, formato, subtitulo);
    }

    private byte[] exportarEstadoComparativo(EstadoFinancieroComparativoDto estado, String formato,
                                             String subtitulo) {
        String titulo = estado.titulo() == null ? "Estado financiero comparativo" : estado.titulo();
        List<String> cabeceras = List.of("Grupo", "Código", "Nombre", "Saldo actual", "Saldo anterior",
                "Variación");
        List<List<Object>> filas = new ArrayList<>();
        List<GrupoEstadoComparativoDto> grupos = estado.grupos() == null ? List.of() : estado.grupos();
        for (GrupoEstadoComparativoDto grupo : grupos) {
            List<CuentaComparativaDto> cuentas = grupo.cuentas() == null ? List.of() : grupo.cuentas();
            for (CuentaComparativaDto c : cuentas) {
                filas.add(Arrays.asList(grupo.nombre(), c.codigo(), c.nombre(), c.saldoActual(),
                        c.saldoComparativo(), variacion(c.saldoActual(), c.saldoComparativo())));
            }
            filas.add(Arrays.asList(grupo.nombre(), "TOTAL", "", grupo.totalActual(),
                    grupo.totalComparativo(), variacion(grupo.totalActual(), grupo.totalComparativo())));
        }
        filas.add(Arrays.asList("TOTAL", "", "", estado.totalActual(), estado.totalComparativo(),
                variacion(estado.totalActual(), estado.totalComparativo())));
        return FORMATO_XLSX.equals(formato)
                ? xlsx(titulo, cabeceras, filas)
                : pdf(titulo, subtitulo, cabeceras, filas, true);
    }

    private static BigDecimal variacion(BigDecimal actual, BigDecimal comparativo) {
        BigDecimal valorActual = actual == null ? BigDecimal.ZERO : actual;
        BigDecimal valorComparativo = comparativo == null ? BigDecimal.ZERO : comparativo;
        return valorActual.subtract(valorComparativo);
    }

    private byte[] exportarEstadoFinanciero(EstadoFinancieroDto estado, String formato, String subtitulo) {
        String titulo = estado.titulo() == null ? "Estado financiero" : estado.titulo();
        List<String> cabeceras = List.of("Grupo", "Código", "Nombre", "Tipo", "Naturaleza",
                "Saldo inicial", "Débito", "Crédito", "Saldo final");
        List<List<Object>> filas = new ArrayList<>();
        List<GrupoEstadoDto> grupos = estado.grupos() == null ? List.of() : estado.grupos();
        for (GrupoEstadoDto grupo : grupos) {
            List<SaldoCuentaDto> cuentas = grupo.cuentas() == null ? List.of() : grupo.cuentas();
            for (SaldoCuentaDto c : cuentas) {
                filas.add(Arrays.asList(grupo.nombre(), c.codigo(), c.nombre(), c.tipo(), c.naturaleza(),
                        c.saldoInicial(), c.debito(), c.credito(), c.saldoFinal()));
            }
            filas.add(Arrays.asList(grupo.nombre(), "TOTAL", "", "", "", null, null, null, grupo.total()));
        }
        filas.add(Arrays.asList("TOTAL", "", "", "", "", null, null, null, estado.total()));
        return FORMATO_XLSX.equals(formato)
                ? xlsx(titulo, cabeceras, filas)
                : pdf(titulo, subtitulo, cabeceras, filas, true);
    }

    private byte[] exportarFlujoEfectivo(Long empresaId, String formato, LocalDate fechaDesde, LocalDate fechaHasta) {
        FlujoEfectivoDto flujo = servicioReportes.flujoEfectivo(empresaId, fechaDesde, fechaHasta);
        String titulo = "Flujo de efectivo";
        String subtitulo = subtituloRango(fechaDesde, fechaHasta);
        List<String> cabeceras = List.of("Fecha", "Asiento", "Código cuenta", "Nombre cuenta",
                "Descripción", "Débito", "Crédito", "Saldo");
        List<List<Object>> filas = new ArrayList<>();
        List<MovimientoContableDto> movimientos = flujo.movimientos() == null ? List.of() : flujo.movimientos();
        for (MovimientoContableDto m : movimientos) {
            filas.add(Arrays.asList(m.fecha(), m.numeroAsiento(), m.codigoCuenta(), m.nombreCuenta(),
                    m.descripcion(), m.debito(), m.credito(), m.saldo()));
        }
        filas.add(Arrays.asList("TOTAL", "", "", "", "Entradas", flujo.entradas(), null, null));
        filas.add(Arrays.asList("TOTAL", "", "", "", "Salidas", null, flujo.salidas(), null));
        filas.add(Arrays.asList("TOTAL", "", "", "", "Neto", null, null, flujo.neto()));
        return FORMATO_XLSX.equals(formato)
                ? xlsx(titulo, cabeceras, filas)
                : pdf(titulo, subtitulo, cabeceras, filas, true);
    }

    private <T> List<T> obtenerTodasLasPaginas(Function<Integer, PaginaDto<T>> proveedor) {
        List<T> resultado = new ArrayList<>();
        int pagina = 0;
        PaginaDto<T> actual;
        do {
            actual = proveedor.apply(pagina);
            if (actual == null || actual.contenido() == null) {
                break;
            }
            resultado.addAll(actual.contenido());
            pagina++;
        } while (pagina < actual.totalPaginas());
        return resultado;
    }

    private static String normalizarFormato(String formato) {
        String normalizado = formato == null ? FORMATO_XLSX : formato.trim().toLowerCase(Locale.ROOT);
        if (!FORMATO_XLSX.equals(normalizado) && !FORMATO_PDF.equals(normalizado)) {
            throw new IllegalArgumentException("Formato no soportado: " + formato);
        }
        return normalizado;
    }

    private static String normalizarReporte(String reporte) {
        if (reporte == null || reporte.isBlank()) {
            throw new IllegalArgumentException("Reporte no soportado: " + reporte);
        }
        return reporte.trim().toLowerCase(Locale.ROOT);
    }

    private static String subtituloRango(LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaDesde == null && fechaHasta == null) {
            return "Sin rango de fechas";
        }
        return "Desde: " + valorTexto(fechaDesde) + " | Hasta: " + valorTexto(fechaHasta);
    }

    private byte[] xlsx(String titulo, List<String> cabeceras, List<List<Object>> filas) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sanitizarNombreHoja(titulo));
            CellStyle estiloCabecera = estiloCabecera(workbook);
            CellStyle estiloFecha = workbook.createCellStyle();
            estiloFecha.setDataFormat(workbook.getCreationHelper().createDataFormat().getFormat("yyyy-mm-dd"));

            int filaIdx = 0;
            Row filaCabecera = sheet.createRow(filaIdx++);
            for (int i = 0; i < cabeceras.size(); i++) {
                Cell cell = filaCabecera.createCell(i);
                cell.setCellValue(cabeceras.get(i));
                cell.setCellStyle(estiloCabecera);
            }

            for (List<Object> filaDatos : filas) {
                Row row = sheet.createRow(filaIdx++);
                for (int i = 0; i < cabeceras.size(); i++) {
                    Object valor = i < filaDatos.size() ? filaDatos.get(i) : null;
                    Cell cell = row.createCell(i);
                    escribirCelda(cell, valor, estiloFecha);
                }
            }

            sheet.createFreezePane(0, 1);
            ajustarColumnas(sheet, cabeceras.size());
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el archivo XLSX", e);
        }
    }

    private byte[] pdf(String titulo, String subtitulo, List<String> cabeceras, List<List<Object>> filas,
                       boolean apaisado) {
        Document document = new Document(apaisado ? PageSize.A4.rotate() : PageSize.A4, 36, 36, 36, 36);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            BaseFont helvetica = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            Font fuenteTitulo = new Font(helvetica, 14, Font.BOLD);
            Font fuenteSubtitulo = new Font(helvetica, 9, Font.NORMAL);
            Font fuenteCabecera = new Font(helvetica, 8, Font.BOLD);
            Font fuenteCelda = new Font(helvetica, 8, Font.NORMAL);

            document.add(new Paragraph(titulo, fuenteTitulo));
            document.add(new Paragraph(subtitulo == null ? "" : subtitulo, fuenteSubtitulo));
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(cabeceras.size());
            table.setWidthPercentage(100);
            for (String cabecera : cabeceras) {
                PdfPCell header = new PdfPCell(new Phrase(cabecera, fuenteCabecera));
                header.setHorizontalAlignment(Element.ALIGN_CENTER);
                header.setGrayFill(0.9f);
                table.addCell(header);
            }
            for (List<Object> fila : filas) {
                for (int i = 0; i < cabeceras.size(); i++) {
                    Object valor = i < fila.size() ? fila.get(i) : null;
                    PdfPCell cell = new PdfPCell(new Phrase(valorTexto(valor), fuenteCelda));
                    if (valor instanceof BigDecimal || valor instanceof Integer || valor instanceof Long) {
                        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    }
                    table.addCell(cell);
                }
            }
            document.add(table);
            document.close();
            return out.toByteArray();
        } catch (DocumentException | IOException e) {
            throw new IllegalStateException("No se pudo generar el archivo PDF", e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    private static CellStyle estiloCabecera(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        XSSFFont font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private static void escribirCelda(Cell cell, Object valor, CellStyle estiloFecha) {
        if (valor == null) {
            cell.setBlank();
            return;
        }
        if (valor instanceof BigDecimal bd) {
            cell.setCellValue(bd.doubleValue());
            return;
        }
        if (valor instanceof Integer i) {
            cell.setCellValue(i.doubleValue());
            return;
        }
        if (valor instanceof Long l) {
            cell.setCellValue(l.doubleValue());
            return;
        }
        if (valor instanceof LocalDate fecha) {
            cell.setCellValue(fecha);
            cell.setCellStyle(estiloFecha);
            return;
        }
        cell.setCellValue(String.valueOf(valor));
    }

    private static void ajustarColumnas(Sheet sheet, int columnas) {
        for (int i = 0; i < columnas; i++) {
            sheet.autoSizeColumn(i);
            int actual = sheet.getColumnWidth(i);
            int minimo = 2500;
            int maximo = 8000;
            sheet.setColumnWidth(i, Math.min(Math.max(actual + 512, minimo), maximo));
        }
    }

    private static String sanitizarNombreHoja(String titulo) {
        String limpio = titulo == null ? "Reporte" : titulo.replaceAll("[\\\\/*?:\\[\\]]", " ");
        return limpio.length() > 31 ? limpio.substring(0, 31) : limpio;
    }

    private static String valorTexto(Object valor) {
        if (valor == null) {
            return "";
        }
        if (valor instanceof LocalDate fecha) {
            return fecha.toString();
        }
        if (valor instanceof BigDecimal bd) {
            return bd.stripTrailingZeros().toPlainString();
        }
        return String.valueOf(valor);
    }
}
