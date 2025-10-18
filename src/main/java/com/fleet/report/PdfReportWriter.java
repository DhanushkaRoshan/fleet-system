package com.fleet.report;

import com.fleet.domain.Organization;
import com.fleet.dto.SpendReport;
import com.fleet.repository.projection.CostByType;
import com.fleet.repository.projection.CostByVehicle;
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
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

/**
 * Renders the spend report as a PDF with OpenPDF. The legacy version streamed iText 5
 * straight from a servlet; here the bytes are built in memory and handed to the
 * controller, which keeps the generation testable.
 */
@Component
public class PdfReportWriter {

    private static final Color INK = new Color(0x0F, 0x17, 0x2A);
    private static final Color MUTED = new Color(0x64, 0x74, 0x8B);
    private static final Color HEADER_BG = new Color(0xF1, 0xF5, 0xF9);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm");

    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, INK);
    private static final Font SUBTITLE = FontFactory.getFont(FontFactory.HELVETICA, 10, MUTED);
    private static final Font SECTION = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, INK);
    private static final Font TH = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, INK);
    private static final Font TD = FontFactory.getFont(FontFactory.HELVETICA, 9, INK);
    private static final Font TOTAL = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, INK);

    public byte[] spendReport(SpendReport report, Organization organization) {
        Document document = new Document(PageSize.A4, 40, 40, 44, 40);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            document.add(paragraph(organization == null ? "Fleet Management" : organization.getName(), TITLE));
            document.add(paragraph("Fleet spend report - " + report.filter().describe(), SUBTITLE));
            document.add(paragraph("Generated " + LocalDateTime.now().format(STAMP), SUBTITLE));
            document.add(spacer());

            document.add(paragraph("Total spend: " + money(report.total()), SECTION));
            document.add(spacer());

            if (!report.byType().isEmpty()) {
                document.add(paragraph("By category", SECTION));
                PdfPTable table = table(new float[]{4, 2, 3}, "Category", "Entries", "Total");
                for (CostByType row : report.byType()) {
                    table.addCell(cell(row.getType().getLabel(), Element.ALIGN_LEFT));
                    table.addCell(cell(String.valueOf(row.getEntryCount()), Element.ALIGN_RIGHT));
                    table.addCell(cell(money(row.getTotal()), Element.ALIGN_RIGHT));
                }
                document.add(table);
                document.add(spacer());
            }

            if (!report.byVehicle().isEmpty()) {
                document.add(paragraph("By vehicle", SECTION));
                PdfPTable table = table(new float[]{4, 2, 3}, "Vehicle", "Entries", "Total");
                for (CostByVehicle row : report.byVehicle()) {
                    table.addCell(cell(row.getRegistrationNumber(), Element.ALIGN_LEFT));
                    table.addCell(cell(String.valueOf(row.getEntryCount()), Element.ALIGN_RIGHT));
                    table.addCell(cell(money(row.getTotal()), Element.ALIGN_RIGHT));
                }
                document.add(table);
            }

            if (report.isEmpty()) {
                document.add(paragraph("No records fall in this date range.", SUBTITLE));
            }

            document.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new IllegalStateException("Could not render the PDF report", e);
        }
    }

    private static PdfPTable table(float[] widths, String... headings) throws DocumentException {
        PdfPTable table = new PdfPTable(widths.length);
        table.setWidths(widths);
        table.setWidthPercentage(100);
        table.setSpacingBefore(6);
        for (String heading : headings) {
            PdfPCell cell = new PdfPCell(new Phrase(heading, TH));
            cell.setBackgroundColor(HEADER_BG);
            cell.setPadding(6);
            cell.setBorderColor(Color.WHITE);
            table.addCell(cell);
        }
        table.setHeaderRows(1);
        return table;
    }

    private static PdfPCell cell(String text, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, TD));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(5);
        cell.setBorderColor(new Color(0xE2, 0xE8, 0xF0));
        return cell;
    }

    private static Paragraph paragraph(String text, Font font) {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setSpacingAfter(2);
        return paragraph;
    }

    private static Paragraph spacer() {
        Paragraph paragraph = new Paragraph(" ", TOTAL);
        paragraph.setSpacingAfter(4);
        return paragraph;
    }

    private static String money(BigDecimal value) {
        BigDecimal amount = value == null ? BigDecimal.ZERO : value;
        return String.format("%,.2f", amount);
    }
}
