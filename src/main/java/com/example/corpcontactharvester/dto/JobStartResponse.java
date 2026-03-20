package com.example.corpcontactharvester.dto;

import com.example.corpcontactharvester.model.JobStatus;

public record JobStartResponse(String jobId, JobStatus status) {
}
