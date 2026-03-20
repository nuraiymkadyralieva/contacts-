package com.example.corpcontactharvester.controller;

import com.example.corpcontactharvester.dto.JobStartResponse;
import com.example.corpcontactharvester.dto.JobStatusResponse;
import com.example.corpcontactharvester.dto.StartJobRequest;
import com.example.corpcontactharvester.model.HarvestJob;
import com.example.corpcontactharvester.service.JobService;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/api/v1/jobs")
public class HarvestJobController {

    private final JobService jobService;

    public HarvestJobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping("/start")
    public JobStartResponse start(@Valid @RequestBody StartJobRequest request) {
        HarvestJob job = jobService.startJob(request);
        return new JobStartResponse(job.getJobId(), job.getStatus());
    }

    @GetMapping("/{jobId}/status")
    public JobStatusResponse status(@PathVariable String jobId) {
        return jobService.getStatus(jobId);
    }

    @GetMapping("/{jobId}/results")
    public HarvestJob results(@PathVariable String jobId) {
        return jobService.getJob(jobId);
    }

    @GetMapping("/{jobId}/export.xlsx")
    public ResponseEntity<Resource> downloadXlsx(@PathVariable String jobId) {
        HarvestJob job = jobService.getJob(jobId);
        return download(job.getXlsxExportPath(), "result.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    @GetMapping("/{jobId}/export.csv")
    public ResponseEntity<Resource> downloadCsv(@PathVariable String jobId) {
        HarvestJob job = jobService.getJob(jobId);
        return download(job.getCsvExportPath(), "result.csv", "text/csv");
    }

    private ResponseEntity<Resource> download(Path filePath, String fileName, String contentType) {
        if (filePath == null || !Files.exists(filePath)) {
            throw new ResponseStatusException(NOT_FOUND, "Файл экспорта еще не готов");
        }
        Resource resource = new FileSystemResource(filePath);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .body(resource);
    }
}
