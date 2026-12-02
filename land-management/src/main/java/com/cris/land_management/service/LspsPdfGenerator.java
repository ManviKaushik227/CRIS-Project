package com.cris.land_management.service;

import com.cris.land_management.dto.ReportTable;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Builds a landscape PDF from one fresh API response. Wide reports are split into column groups so
 * every field stays readable; the key (first) column repeats in each group. Header rows repeat on
 * each page and every page is numbered.
 */
@Component
public class LspsPdfGenerator {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
    private static final int MAX_COLS_PER_GROUP = 8;

    public byte[] generate(String title, ReportTable table) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 24, 24, 36, 40);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            writer.setPageEvent(new PageNumbers());
            doc.open();

            Font titleFont = new Font(Font.HELVETICA, 14, Font.BOLD);
            Font metaFont = new Font(Font.HELVETICA, 8, Font.NORMAL, Color.DARK_GRAY);
            Font headFont = new Font(Font.HELVETICA, 8, Font.BOLD);
            Font cellFont = new Font(Font.HELVETICA, 8, Font.NORMAL);

            doc.add(new Paragraph(title, titleFont));
            Paragraph meta = new Paragraph("Generated on: " + LocalDateTime.now().format(STAMP)
                    + "    Records: " + table.getRows().size(), metaFont);
            meta.setSpacingAfter(8);
            doc.add(meta);

            List<String> cols = table.getColumns();
            if (cols.isEmpty()) {
                doc.add(new Paragraph("No records found.", cellFont));
            } else {
                int perGroup = Math.min(MAX_COLS_PER_GROUP, cols.size());
                int others = Math.max(1, perGroup - 1);
                int groups = cols.size() <= perGroup ? 1 : (int) Math.ceil((cols.size() - 1) / (double) others);

                for (int g = 0; g < groups; g++) {
                    List<String> part;
                    if (groups == 1) {
                        part = cols;
                    } else {
                        int from = 1 + g * others;
                        int to = Math.min(cols.size(), from + others);
                        part = new java.util.ArrayList<>();
                        part.add(cols.get(0));
                        part.addAll(cols.subList(from, to));
                        Paragraph gp = new Paragraph("Columns part " + (g + 1) + " of " + groups, metaFont);
                        gp.setSpacingBefore(g == 0 ? 0 : 12);
                        gp.setSpacingAfter(4);
                        doc.add(gp);
                    }
                    doc.add(buildTable(part, table, headFont, cellFont));
                    if (g < groups - 1) {
                        doc.newPage();
                    }
                }
            }
            doc.close();
            return out.toByteArray();
        } catch (DocumentException | java.io.IOException e) {
            throw new LspsReportException(500, "Unable to generate the PDF file at present.", e);
        }
    }

    private PdfPTable buildTable(List<String> part, ReportTable table, Font headFont, Font cellFont) {
        PdfPTable t = new PdfPTable(part.size());
        t.setWidthPercentage(100);
        t.setHeaderRows(1);
        t.setSplitRows(true);
        for (String c : part) {
            PdfPCell h = new PdfPCell(new Phrase(ReportTable.label(c), headFont));
            h.setBackgroundColor(new Color(0xE0, 0xE0, 0xE0));
            h.setPadding(3);
            t.addCell(h);
        }
        for (Map<String, String> row : table.getRows()) {
            for (String c : part) {
                PdfPCell cell = new PdfPCell(new Phrase(row.getOrDefault(c, ""), cellFont));
                cell.setPadding(3);
                t.addCell(cell);
            }
        }
        return t;
    }

    /** Adds "Page N" at the bottom of every page. */
    private static final class PageNumbers extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            Phrase p = new Phrase("Page " + writer.getPageNumber(), new Font(Font.HELVETICA, 8));
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_CENTER, p,
                    (document.right() + document.left()) / 2, document.bottom() - 18, 0);
        }
    }
}
