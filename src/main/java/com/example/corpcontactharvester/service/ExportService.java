package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.CompanyResultRow;
import com.example.corpcontactharvester.model.HarvestJob;
import com.example.corpcontactharvester.model.RoleContact;
import com.example.corpcontactharvester.model.RoleType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExportService {

    public void export(HarvestJob job) throws IOException {
        Path exportDir = Path.of("build", "exports", job.getJobId());
        Files.createDirectories(exportDir);
        Path xlsxPath = exportDir.resolve("result.xlsx");
        Path csvPath = exportDir.resolve("result.csv");

        writeXlsx(job.getResults(), xlsxPath);
        writeCsv(job.getResults(), csvPath);

        job.setXlsxExportPath(xlsxPath);
        job.setCsvExportPath(csvPath);
    }

    private void writeXlsx(List<CompanyResultRow> rows, Path path) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             OutputStream outputStream = Files.newOutputStream(path)) {
            Sheet sheet = workbook.createSheet("results");
            Row header = sheet.createRow(0);
            List<String> headers = headers();
            for (int i = 0; i < headers.size(); i++) {
                header.createCell(i).setCellValue(headers.get(i));
            }
            for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
                writeDataRow(sheet.createRow(rowIndex + 1), rows.get(rowIndex));
            }
            workbook.write(outputStream);
        }
    }

    private void writeCsv(List<CompanyResultRow> rows, Path path) throws IOException {
        StringBuilder builder = new StringBuilder();
        builder.append(String.join(",", headers())).append(System.lineSeparator());
        for (CompanyResultRow row : rows) {
            builder.append(String.join(",", csvValues(row))).append(System.lineSeparator());
        }
        Files.writeString(path, builder.toString(), StandardCharsets.UTF_8);
    }

    private void writeDataRow(Row excelRow, CompanyResultRow row) {
        List<String> values = rawValues(row);
        for (int i = 0; i < values.size(); i++) {
            excelRow.createCell(i).setCellValue(values.get(i));
        }
    }

    private List<String> csvValues(CompanyResultRow row) {
        return rawValues(row).stream()
                .map(value -> "\"" + value.replace("\"", "\"\"") + "\"")
                .toList();
    }

    private List<String> rawValues(CompanyResultRow row) {
        List<String> values = new ArrayList<>();
        values.add(safe(row.getCompanyName()));
        values.add(safe(row.getWebsite()));
        values.add(row.getProcessingStatus().name());
        values.add(row.getCheckedAt() == null ? "" : row.getCheckedAt().toString());
        for (RoleType roleType : RoleType.values()) {
            RoleContact contact = row.getContactsByRole().get(roleType);
            values.add(safe(contact.getFullName()));
            values.add(safe(contact.getTitle()));
            values.add(contact.getStatus().name());
        }
        RoleContact primaryContact = row.getPrimaryContact().orElse(null);
        values.add(primaryContact == null ? "" : safe(primaryContact.getMobilePhone()));
        values.add(primaryContact == null ? "" : safe(primaryContact.getRoleType().getCode()));
        values.add(primaryContact == null ? "" : safe(primaryContact.getFullName()));
        values.add(primaryContact == null ? "" : safe(primaryContact.getSourceUrl()));
        return values;
    }

    private List<String> headers() {
        List<String> headers = new ArrayList<>();
        headers.add("company_name");
        headers.add("company_website");
        headers.add("processing_status");
        headers.add("checked_at");
        for (RoleType roleType : RoleType.values()) {
            String code = roleType.getCode();
            headers.add(code + "_name");
            headers.add(code + "_title");
            headers.add(code + "_status");
        }
        headers.add("primary_mobile");
        headers.add("primary_mobile_role");
        headers.add("primary_mobile_contact_name");
        headers.add("primary_mobile_source");
        return headers;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
