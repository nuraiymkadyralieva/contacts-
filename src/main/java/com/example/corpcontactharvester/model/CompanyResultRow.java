package com.example.corpcontactharvester.model;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public class CompanyResultRow {

    private final String companyName;
    private String website;
    private JobStatus processingStatus;
    private Instant checkedAt;
    private final Map<RoleType, RoleContact> contactsByRole;

    public CompanyResultRow(String companyName) {
        this.companyName = companyName;
        this.processingStatus = JobStatus.PENDING;
        this.contactsByRole = new EnumMap<>(RoleType.class);
        for (RoleType roleType : RoleType.values()) {
            this.contactsByRole.put(roleType, new RoleContact(roleType));
        }
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public JobStatus getProcessingStatus() {
        return processingStatus;
    }

    public void setProcessingStatus(JobStatus processingStatus) {
        this.processingStatus = processingStatus;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }

    public void setCheckedAt(Instant checkedAt) {
        this.checkedAt = checkedAt;
    }

    public Map<RoleType, RoleContact> getContactsByRole() {
        return contactsByRole;
    }

    public Optional<RoleContact> getPrimaryContact() {
        for (RoleType roleType : RoleType.values()) {
            RoleContact contact = contactsByRole.get(roleType);
            if (contact != null && contact.getMobilePhone() != null && !contact.getMobilePhone().isBlank()) {
                return Optional.of(contact);
            }
        }
        return Optional.empty();
    }
}
