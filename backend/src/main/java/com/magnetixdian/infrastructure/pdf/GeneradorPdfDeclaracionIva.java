package com.magnetixdian.infrastructure.pdf;

import com.magnetixdian.domain.rule.NitDigitoVerificacionRegla;
import com.magnetixdian.infrastructure.persistence.DeclaracionImpuestoJpa;
import com.magnetixdian.infrastructure.persistence.EmpresaJpa;
import com.magnetixdian.infrastructure.persistence.EmpresaRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

/**
 * Genera el PDF de la declaración de IVA (código impuesto '01') para presentación.
 */
@Component
public class GeneradorPdfDeclaracionIva implements GeneradorPdfDeclaracion {

    private static final String FORMATO = "1001";
    private static final String VERSION = "1.0";
    private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font HEADER_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
    private static final Font NORMAL_FONT = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font SMALL_FONT = FontFactory.getFont(FontFactory.HELVETICA, 8);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final EmpresaRepository empresaRepository;

    public GeneradorPdfDeclaracionIva(EmpresaRepository empresaRepository) {
        this.empresaRepository = empresaRepository;
    }

    @Override
    public byte[] generar(DeclaracionImpuestoJpa declaracion) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 54, 36);
            PdfWriter.getInstance(document, baos);
            document.open();

            EmpresaJpa empresa = empresaRepository.findById(declaracion.getEmpresaId())
                    .orElseThrow(() -> new IllegalStateException("Empresa no encontrada: " + declaracion.getEmpresaId()));

            // Título
            Paragraph titulo = new Paragraph("DECLARACIÓN DE IVA - FORMATO " + FORMATO, TITLE_FONT);
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(8f);
            document.add(titulo);

            Paragraph version = new Paragraph("Versión " + VERSION, SMALL_FONT);
            version.setAlignment(Element.ALIGN_CENTER);
            version.setSpacingAfter(16f);
            document.add(version);

            // Encabezado - Datos del contribuyente
            PdfPTable encabezadoTable = new PdfPTable(4);
            encabezadoTable.setWidthPercentage(100);
            encabezadoTable.setWidths(new float[]{2f, 3f, 2f, 3f});
            encabezadoTable.setSpacingAfter(12f);

            addCell(encabezadoTable, "Razón Social:", HEADER_FONT);
            addCell(encabezadoTable, empresa.getRazonSocial(), NORMAL_FONT);
            addCell(encabezadoTable, "Tipo Doc:", HEADER_FONT);
            addCell(encabezadoTable, empresa.getTipoDocumento(), NORMAL_FONT);

            addCell(encabezadoTable, "NIT:", HEADER_FONT);
            addCell(encabezadoTable, empresa.getNit(), NORMAL_FONT);
            Integer dv = NitDigitoVerificacionRegla.calcularDv(empresa.getNit());
            addCell(encabezadoTable, "DV:", HEADER_FONT);
            addCell(encabezadoTable, dv != null ? String.valueOf(dv) : "", NORMAL_FONT);

            addCell(encabezadoTable, "Año Gravable:", HEADER_FONT);
            addCell(encabezadoTable, String.valueOf(declaracion.getAnioGravable()), NORMAL_FONT);
            addCell(encabezadoTable, "Periodo:", HEADER_FONT);
            addCell(encabezadoTable, declaracion.getPeriodo(), NORMAL_FONT);

            addCell(encabezadoTable, "Fecha Desde:", HEADER_FONT);
            addCell(encabezadoTable, declaracion.getFechaDesde() != null ? declaracion.getFechaDesde().format(DATE_FMT) : "", NORMAL_FONT);
            addCell(encabezadoTable, "Fecha Hasta:", HEADER_FONT);
            addCell(encabezadoTable, declaracion.getFechaHasta() != null ? declaracion.getFechaHasta().format(DATE_FMT) : "", NORMAL_FONT);

            if (declaracion.getFechaLimite() != null) {
                addCell(encabezadoTable, "Fecha Límite:", HEADER_FONT);
                addCell(encabezadoTable, declaracion.getFechaLimite().format(DATE_FMT), NORMAL_FONT);
                addCell(encabezadoTable, "", NORMAL_FONT);
                addCell(encabezadoTable, "", NORMAL_FONT);
            }

            document.add(encabezadoTable);

            // Detalle - Valores
            PdfPTable detalleTable = new PdfPTable(2);
            detalleTable.setWidthPercentage(100);
            detalleTable.setWidths(new float[]{3f, 2f});
            detalleTable.setSpacingAfter(12f);

            addCell(detalleTable, "Concepto", HEADER_FONT, Element.ALIGN_CENTER);
            addCell(detalleTable, "Valor", HEADER_FONT, Element.ALIGN_CENTER);

            addRow(detalleTable, "Total Causado", declaracion.getTotalCausado());
            addRow(detalleTable, "Total Pagado", declaracion.getTotalPagado());
            addRow(detalleTable, "Saldo a Pagar / Saldo a Favor", declaracion.getSaldo());

            addCell(detalleTable, "Estado", HEADER_FONT);
            addCell(detalleTable, declaracion.getEstado(), NORMAL_FONT, Element.ALIGN_RIGHT);

            document.add(detalleTable);

            // Pie de página
            Paragraph footer = new Paragraph(
                    "Documento generado automáticamente por MagnetixDIAN - " + java.time.LocalDate.now().format(DATE_FMT),
                    SMALL_FONT);
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(24f);
            document.add(footer);

            document.close();
            return baos.toByteArray();
        } catch (DocumentException | java.io.IOException e) {
            throw new IllegalStateException("No se pudo generar el PDF", e);
        }
    }

    private void addCell(PdfPTable table, String text, Font font) {
        addCell(table, text, font, Element.ALIGN_LEFT);
    }

    private void addCell(PdfPTable table, String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(4);
        cell.setBorderWidth(0.5f);
        table.addCell(cell);
    }

    private void addRow(PdfPTable table, String label, BigDecimal value) {
        addCell(table, label, NORMAL_FONT);
        addCell(table, value != null ? value.toPlainString() : "0", NORMAL_FONT, Element.ALIGN_RIGHT);
    }
}