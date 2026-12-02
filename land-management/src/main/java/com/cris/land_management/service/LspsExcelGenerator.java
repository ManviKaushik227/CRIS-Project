package com.cris.land_management.service;

import com.cris.land_management.dto.ReportTable;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** Builds an .xlsx from one fresh API response. Streaming writer, so large reports stay light. */
@Component
public class LspsExcelGenerator {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    public byte[] generate(String title, ReportTable table) {
        try (SXSSFWorkbook wb = new SXSSFWorkbook(100); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            org.apache.poi.ss.usermodel.Sheet sheet = wb.createSheet("Report");
            List<String> cols = table.getColumns();

            Font bold = wb.createFont();
            bold.setBold(true);
            CellStyle titleStyle = wb.createCellStyle();
            Font big = wb.createFont();
            big.setBold(true);
            big.setFontHeightInPoints((short) 14);
            titleStyle.setFont(big);

            CellStyle head = wb.createCellStyle();
            head.setFont(bold);
            head.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            head.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            head.setBorderBottom(BorderStyle.THIN);
            head.setWrapText(true);

            CellStyle wrap = wb.createCellStyle();
            wrap.setWrapText(true);
            wrap.setVerticalAlignment(VerticalAlignment.TOP);

            CellStyle num = wb.createCellStyle();
            num.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));

            Row r0 = sheet.createRow(0);
            Cell t = r0.createCell(0);
            t.setCellValue(title);
            t.setCellStyle(titleStyle);
            sheet.createRow(1).createCell(0).setCellValue("Generated on: " + LocalDateTime.now().format(STAMP));

            int headerRow = 3;
            Row hr = sheet.createRow(headerRow);
            for (int c = 0; c < cols.size(); c++) {
                Cell cell = hr.createCell(c);
                cell.setCellValue(ReportTable.label(cols.get(c)));
                cell.setCellStyle(head);
            }

            int rowIdx = headerRow + 1;
            for (Map<String, String> row : table.getRows()) {
                Row xr = sheet.createRow(rowIdx++);
                for (int c = 0; c < cols.size(); c++) {
                    String v = row.getOrDefault(cols.get(c), "");
                    Cell cell = xr.createCell(c);
                    if (isPlainNumber(v)) {
                        cell.setCellValue(new BigDecimal(v).doubleValue());
                        if (v.contains(".")) {
                            cell.setCellStyle(num);
                        }
                    } else {
                        cell.setCellValue(safeText(v));
                        cell.setCellStyle(wrap);
                    }
                }
            }

            sheet.createFreezePane(0, headerRow + 1);
            if (!cols.isEmpty()) {
                sheet.setAutoFilter(new CellRangeAddress(headerRow, Math.max(headerRow, rowIdx - 1), 0, cols.size() - 1));
            }
            for (int c = 0; c < cols.size(); c++) {
                sheet.setColumnWidth(c, widthFor(cols.get(c), table, c));
            }

            wb.write(out);
            wb.dispose();
            return out.toByteArray();
        } catch (IOException e) {
            throw new LspsReportException(500, "Unable to generate the Excel file at present.", e);
        }
    }

    /** Numbers only when they are plain digits that survive the round trip; IDs with leading zeros stay text. */
    private static boolean isPlainNumber(String v) {
        if (v.isEmpty() || v.length() > 15) return false;
        if (!v.matches("-?(0|[1-9]\\d*)(\\.\\d+)?")) return false;
        return true;
    }

    /** Stops spreadsheet formula injection: text starting with = + - @ is stored as text, not a formula. */
    private static String safeText(String v) {
        if (v.length() > 32000) v = v.substring(0, 32000);
        if (!v.isEmpty() && "=+@".indexOf(v.charAt(0)) >= 0) return "'" + v;
        return v;
    }

    private static int widthFor(String col, ReportTable table, int idx) {
        int max = ReportTable.label(col).length();
        int sample = Math.min(table.getRows().size(), 200);
        for (int i = 0; i < sample; i++) {
            max = Math.max(max, table.getRows().get(i).getOrDefault(col, "").length());
        }
        return Math.min(Math.max(max + 2, 10), 60) * 256;
    }
}
