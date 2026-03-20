package com.example.corpcontactharvester.repository;

import com.example.corpcontactharvester.model.HarvestJob;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class HarvestJobRepository {

    private final Map<String, HarvestJob> jobs = new ConcurrentHashMap<>();

    public HarvestJob save(HarvestJob job) {
        jobs.put(job.getJobId(), job);
        return job;
    }

    public Optional<HarvestJob> findById(String jobId) {
        return Optional.ofNullable(jobs.get(jobId));
    }
}
