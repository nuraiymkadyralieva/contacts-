package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.CompanySeed;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExcelCompanyReaderTest {

    private final ExcelCompanyReader reader = new ExcelCompanyReader();

    @TempDir
    Path tempDir;

    @Test
    void readsCompaniesFromWorkbook() throws Exception {
        Path path = tempDir.resolve("companies.xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             OutputStream outputStream = Files.newOutputStream(path)) {
            var sheet = workbook.createSheet("Лист1");
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("Компания");
            header.createCell(1).setCellValue("Генеральный директор");
            header.createCell(2).setCellValue("Должность");

            var row = sheet.createRow(1);
            row.createCell(0).setCellValue("ПАО Газпром");
            row.createCell(1).setCellValue("Алексей Миллер");
            row.createCell(2).setCellValue("CEO");

            workbook.write(outputStream);
        }

        List<CompanySeed> companies = reader.read(path, "Лист1", "Компания", null);

        assertThat(companies).hasSize(1);
        assertThat(companies.get(0).companyName()).isEqualTo("ПАО Газпром");
        assertThat(companies.get(0).ceoName()).isEqualTo("Алексей Миллер");
    }
}
