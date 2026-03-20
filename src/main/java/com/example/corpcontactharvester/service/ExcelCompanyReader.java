package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.CompanySeed;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ExcelCompanyReader {

    public List<CompanySeed> read(Path inputFile, String sheetName, String companyColumn, String websiteColumn) throws IOException {
        try (InputStream inputStream = Files.newInputStream(inputFile);
             Workbook workbook = new XSSFWorkbook(inputStream)) {
            Sheet sheet = workbook.getSheet(sheetName);
            if (sheet == null) {
                throw new IllegalArgumentException("Лист не найден: " + sheetName);
            }

            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                throw new IllegalArgumentException("В Excel отсутствует строка заголовков");
            }

            Map<String, Integer> columns = mapHeaderIndexes(headerRow);
            Integer companyIndex = columns.get(companyColumn.trim().toLowerCase(Locale.ROOT));
            if (companyIndex == null) {
                throw new IllegalArgumentException("Колонка компании не найдена: " + companyColumn);
            }

            Integer websiteIndex = websiteColumn == null ? null : columns.get(websiteColumn.trim().toLowerCase(Locale.ROOT));
            Integer ceoIndex = columns.get("генеральный директор");
            Integer titleIndex = columns.get("должность");

            DataFormatter formatter = new DataFormatter();
            List<CompanySeed> companies = new ArrayList<>();
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) {
                    continue;
                }
                String companyName = formatter.formatCellValue(row.getCell(companyIndex)).trim();
                if (companyName.isBlank()) {
                    continue;
                }
                String website = websiteIndex == null ? null : formatter.formatCellValue(row.getCell(websiteIndex)).trim();
                String ceoName = ceoIndex == null ? null : formatter.formatCellValue(row.getCell(ceoIndex)).trim();
                String ceoTitle = titleIndex == null ? null : formatter.formatCellValue(row.getCell(titleIndex)).trim();
                companies.add(new CompanySeed(companyName, blankToNull(website), blankToNull(ceoName), blankToNull(ceoTitle)));
            }
            return companies;
        }
    }

    private Map<String, Integer> mapHeaderIndexes(Row headerRow) {
        Map<String, Integer> indexes = new HashMap<>();
        DataFormatter formatter = new DataFormatter();
        for (Cell cell : headerRow) {
            String value = formatter.formatCellValue(cell).trim().toLowerCase(Locale.ROOT);
            if (!value.isBlank()) {
                indexes.put(value, cell.getColumnIndex());
            }
        }
        return indexes;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
