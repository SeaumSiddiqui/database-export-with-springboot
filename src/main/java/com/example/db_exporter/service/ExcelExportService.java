package com.example.db_exporter.service;

import com.example.db_exporter.model.Book;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;

@Service
public class ExcelExportService {
    private final BookService bookService;

    public ExcelExportService(BookService bookService) {
        this.bookService = bookService;
    }

    public ByteArrayInputStream exportAsStream(List<String> headers) {
        List<Book> data = bookService.findAllBooks();
        Workbook workbook = exportDynamic(data, headers);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.write(out);
            workbook.close();
            return new ByteArrayInputStream(out.toByteArray());
        } catch (IOException e) {
            throw new RuntimeException("Failed to export", e);
        }

    }

    public Workbook exportDynamic(List<?> data, List<String> fields) {

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Export");

        // Create bold header style
        CellStyle headerStyle = createHeaderStyle(workbook);

        // HEADER ROW
        Row headerRow = sheet.createRow(0);

        for (int i = 0; i < fields.size(); i++) {
            String raw = fields.get(i);
            String pretty = beautifyHeader(raw);

            Cell cell = headerRow.createCell(i);
            cell.setCellValue(pretty);
            cell.setCellStyle(headerStyle);
        }

        // BODY (direct field access only – no nested paths)
        for (int rowIndex = 0; rowIndex < data.size(); rowIndex++) {
            Row row = sheet.createRow(rowIndex + 1);
            Object item = data.get(rowIndex);

            for (int col = 0; col < fields.size(); col++) {
                String fieldName = fields.get(col);
                Object val = readDirectField(item, fieldName);

                row.createCell(col).setCellValue(
                        val != null ? val.toString() : ""
                );
            }
        }

        // Auto-size columns
        for (int col = 0; col < fields.size(); col++) {
            sheet.autoSizeColumn(col);
        }

        return workbook;
    }

    private Object readDirectField(Object obj, String fieldName) {
        try {
            Field field = obj.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(obj);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            return null;
        }
    }

    // Helpers
    private String beautifyHeader(String raw) {
        // Take only the last part after dot-notation
        String clean = raw.contains(".")
                ? raw.substring(raw.lastIndexOf(".") + 1)
                : raw;

        // Insert spaces before capitals: fathersName → fathers Name
        clean = clean.replaceAll("([A-Z])", " $1").trim();

        // Capitalize first letter
        return clean.substring(0, 1).toUpperCase() + clean.substring(1);
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

}
