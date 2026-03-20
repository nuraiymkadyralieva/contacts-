package com.example.corpcontactharvester.dto;

import com.example.corpcontactharvester.model.JobStatus;

public record JobStatusResponse(
        String jobId,
        JobStatus status,
        int processedCompanies,
        int totalCompanies,
        String errorMessage
) {
}
