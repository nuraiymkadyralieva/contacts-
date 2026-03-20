package com.example.corpcontactharvester.model;

public class RoleContact {

    private final RoleType roleType;
    private String fullName;
    private String title;
    private String mobilePhone;
    private String sourceUrl;
    private RoleStatus status;

    public RoleContact(RoleType roleType) {
        this.roleType = roleType;
        this.status = RoleStatus.NOT_FOUND;
    }

    public RoleType getRoleType() {
        return roleType;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMobilePhone() {
        return mobilePhone;
    }

    public void setMobilePhone(String mobilePhone) {
        this.mobilePhone = mobilePhone;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public RoleStatus getStatus() {
        return status;
    }

    public void setStatus(RoleStatus status) {
        this.status = status;
    }
}
