package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.dto.JobStatusResponse;
import com.example.corpcontactharvester.dto.StartJobRequest;
import com.example.corpcontactharvester.model.CompanyResultRow;
import com.example.corpcontactharvester.model.CompanySeed;
import com.example.corpcontactharvester.model.HarvestJob;
import com.example.corpcontactharvester.model.JobStatus;
import com.example.corpcontactharvester.repository.HarvestJobRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutorService;

@Service
public class JobService {

    private final HarvestJobRepository harvestJobRepository;
    private final ExcelCompanyReader excelCompanyReader;
    private final HarvestPipelineService harvestPipelineService;
    private final ExportService exportService;
    private final ExecutorService harvestExecutor;

    public JobService(
            HarvestJobRepository harvestJobRepository,
            ExcelCompanyReader excelCompanyReader,
            HarvestPipelineService harvestPipelineService,
            ExportService exportService,
            ExecutorService harvestExecutor
    ) {
        this.harvestJobRepository = harvestJobRepository;
        this.excelCompanyReader = excelCompanyReader;
        this.harvestPipelineService = harvestPipelineService;
        this.exportService = exportService;
        this.harvestExecutor = harvestExecutor;
    }

    public HarvestJob startJob(StartJobRequest request) {
        Path inputFile = Path.of(request.getInputFile());
        if (!Files.exists(inputFile)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Файл не найден: " + inputFile);
        }

        HarvestJob job = new HarvestJob(generateJobId(), inputFile.toString());
        harvestJobRepository.save(job);
        harvestExecutor.submit(() -> runJob(job, inputFile, request));
        return job;
    }

    public JobStatusResponse getStatus(String jobId) {
        HarvestJob job = getJob(jobId);
        return new JobStatusResponse(
                job.getJobId(),
                job.getStatus(),
                job.getProcessedCompanies(),
                job.getTotalCompanies(),
                job.getErrorMessage()
        );
    }

    public HarvestJob getJob(String jobId) {
        return harvestJobRepository.findById(jobId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Задача не найдена: " + jobId));
    }

    private void runJob(HarvestJob job, Path inputFile, StartJobRequest request) {
        try {
            job.setStatus(JobStatus.RUNNING);
            List<CompanySeed> companies = excelCompanyReader.read(
                    inputFile,
                    request.getSheetName(),
                    request.getCompanyColumn(),
                    request.getWebsiteColumn()
            );
            job.setTotalCompanies(companies.size());

            int processed = 0;
            for (CompanySeed company : companies) {
                CompanyResultRow row = harvestPipelineService.processCompany(company);
                job.getResults().add(row);
                processed++;
                job.setProcessedCompanies(processed);
            }

            job.setStatus(overallStatus(job.getResults()));
            exportService.export(job);
        } catch (Exception exception) {
            job.setStatus(JobStatus.FAILED);
            job.setErrorMessage(exception.getMessage());
        }
    }

    private JobStatus overallStatus(List<CompanyResultRow> rows) {
        boolean allCompleted = rows.stream().allMatch(row -> row.getProcessingStatus() == JobStatus.COMPLETED);
        return allCompleted ? JobStatus.COMPLETED : JobStatus.COMPLETED_WITH_GAPS;
    }

    private String generateJobId() {
        return "job_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    }
}
