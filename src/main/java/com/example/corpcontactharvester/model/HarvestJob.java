package com.example.corpcontactharvester.model;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class HarvestJob {

    private final String jobId;
    private final String inputFile;
    private final Instant createdAt;
    private volatile JobStatus status;
    private volatile int totalCompanies;
    private volatile int processedCompanies;
    private volatile String errorMessage;
    private volatile Path xlsxExportPath;
    private volatile Path csvExportPath;
    private final List<CompanyResultRow> results;

    public HarvestJob(String jobId, String inputFile) {
        this.jobId = jobId;
        this.inputFile = inputFile;
        this.createdAt = Instant.now();
        this.status = JobStatus.PENDING;
        this.results = new ArrayList<>();
    }

    public String getJobId() {
        return jobId;
    }

    public String getInputFile() {
        return inputFile;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    public int getTotalCompanies() {
        return totalCompanies;
    }

    public void setTotalCompanies(int totalCompanies) {
        this.totalCompanies = totalCompanies;
    }

    public int getProcessedCompanies() {
        return processedCompanies;
    }

    public void setProcessedCompanies(int processedCompanies) {
        this.processedCompanies = processedCompanies;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Path getXlsxExportPath() {
        return xlsxExportPath;
    }

    public void setXlsxExportPath(Path xlsxExportPath) {
        this.xlsxExportPath = xlsxExportPath;
    }

    public Path getCsvExportPath() {
        return csvExportPath;
    }

    public void setCsvExportPath(Path csvExportPath) {
        this.csvExportPath = csvExportPath;
    }

    public List<CompanyResultRow> getResults() {
        return results;
    }
}
