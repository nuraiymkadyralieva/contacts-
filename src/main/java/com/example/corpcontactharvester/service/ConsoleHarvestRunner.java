package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.CompanyResultRow;
import com.example.corpcontactharvester.model.CompanySeed;
import com.example.corpcontactharvester.model.HarvestJob;
import com.example.corpcontactharvester.model.JobStatus;
import com.example.corpcontactharvester.model.RoleContact;
import com.example.corpcontactharvester.model.RoleType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
@ConditionalOnProperty(name = "harvester.console.enabled", havingValue = "true", matchIfMissing = true)
public class ConsoleHarvestRunner implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(ConsoleHarvestRunner.class);

    private final ExcelCompanyReader excelCompanyReader;
    private final ConsoleHarvestPipelineService harvestPipelineService;
    private final ExportService exportService;
    private final ConfigurableApplicationContext applicationContext;
    private final String inputFile;
    private final String sheetName;
    private final String companyColumn;
    private final int limit;

    public ConsoleHarvestRunner(
            ExcelCompanyReader excelCompanyReader,
            ConsoleHarvestPipelineService harvestPipelineService,
            ExportService exportService,
            ConfigurableApplicationContext applicationContext,
            @Value("${harvester.input-file:}") String inputFile,
            @Value("${harvester.sheet-name:Лист1}") String sheetName,
            @Value("${harvester.company-column:Компания}") String companyColumn,
            @Value("${harvester.limit:20}") int limit
    ) {
        this.excelCompanyReader = excelCompanyReader;
        this.harvestPipelineService = harvestPipelineService;
        this.exportService = exportService;
        this.applicationContext = applicationContext;
        this.inputFile = inputFile;
        this.sheetName = sheetName;
        this.companyColumn = companyColumn;
        this.limit = limit;
    }

    @Override
    public void run(String... args) throws Exception {
        Path source = resolveInputFile();
        log.info("Starting console harvest");
        log.info("Input file: {}", source.toAbsolutePath());
        log.info("Sheet: {}, company column: {}, limit: {}", sheetName, companyColumn, limit);
        if (!Files.exists(source)) {
            log.error("Input file not found: {}", source.toAbsolutePath());
            System.err.println("Файл не найден: " + source);
            SpringApplication.exit(applicationContext, () -> 1);
            return;
        }

        List<CompanySeed> companies = excelCompanyReader.read(source, sheetName, companyColumn, null)
                .stream()
                .limit(limit)
                .toList();

        HarvestJob job = new HarvestJob("console_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")), source.toString());
        job.setStatus(JobStatus.RUNNING);
        job.setTotalCompanies(companies.size());

        int processed = 0;
        for (CompanySeed company : companies) {
            log.info("Processing company {} of {}: {}", processed + 1, companies.size(), company.companyName());
            CompanyResultRow row = harvestPipelineService.processCompany(company);
            job.getResults().add(row);
            processed++;
            job.setProcessedCompanies(processed);
            printRow(row, processed);
        }

        job.setStatus(JobStatus.COMPLETED_WITH_GAPS);
        exportService.export(job);

        Path rootXlsx = Path.of("contacts_result.xlsx");
        Path rootCsv = Path.of("contacts_result.csv");
        Files.copy(job.getXlsxExportPath(), rootXlsx, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.copy(job.getCsvExportPath(), rootCsv, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        System.out.println();
        System.out.println("Готово.");
        System.out.println("Excel: " + rootXlsx.toAbsolutePath());
        System.out.println("CSV:   " + rootCsv.toAbsolutePath());
        System.out.println("LOG:   " + Path.of("harvester-debug.log").toAbsolutePath());
        log.info("Exported Excel to {}", rootXlsx.toAbsolutePath());
        log.info("Exported CSV to {}", rootCsv.toAbsolutePath());

        SpringApplication.exit(applicationContext, () -> 0);
    }

    private Path resolveInputFile() {
        if (inputFile != null && !inputFile.isBlank()) {
            return Path.of(inputFile);
        }
        return Path.of(System.getProperty("user.home"), "Documents", "150компаний.xlsx");
    }

    private void printRow(CompanyResultRow row, int index) {
        System.out.println();
        System.out.println("==================================================");
        System.out.println(index + ". Компания: " + row.getCompanyName());
        System.out.println("Сайт: " + safe(row.getWebsite()));
        for (RoleType roleType : RoleType.values()) {
            RoleContact contact = row.getContactsByRole().get(roleType);
            System.out.println("- " + roleType.getDisplayName());
            System.out.println("  ФИО: " + safe(contact.getFullName()));
            System.out.println("  Должность: " + safe(contact.getTitle()));
            System.out.println("  Телефон: " + safe(contact.getMobilePhone()));
            System.out.println("  Источник: " + safe(contact.getSourceUrl()));
            System.out.println("  Статус: " + contact.getStatus());
        }
        RoleContact primaryContact = row.getPrimaryContact().orElse(null);
        System.out.println("Primary mobile: " + (primaryContact == null ? "-" : safe(primaryContact.getMobilePhone())));
        System.out.println("Primary role: " + (primaryContact == null ? "-" : primaryContact.getRoleType().getDisplayName()));
        System.out.println("Primary name: " + (primaryContact == null ? "-" : safe(primaryContact.getFullName())));
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
