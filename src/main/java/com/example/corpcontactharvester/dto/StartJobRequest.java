package com.example.corpcontactharvester.dto;

import jakarta.validation.constraints.NotBlank;

public class StartJobRequest {

    @NotBlank
    private String inputFile;
    private String sheetName = "Лист1";
    private String companyColumn = "Компания";
    private String websiteColumn;

    public String getInputFile() {
        return inputFile;
    }

    public void setInputFile(String inputFile) {
        this.inputFile = inputFile;
    }

    public String getSheetName() {
        return sheetName;
    }

    public void setSheetName(String sheetName) {
        this.sheetName = sheetName;
    }

    public String getCompanyColumn() {
        return companyColumn;
    }

    public void setCompanyColumn(String companyColumn) {
        this.companyColumn = companyColumn;
    }

    public String getWebsiteColumn() {
        return websiteColumn;
    }

    public void setWebsiteColumn(String websiteColumn) {
        this.websiteColumn = websiteColumn;
    }
}
