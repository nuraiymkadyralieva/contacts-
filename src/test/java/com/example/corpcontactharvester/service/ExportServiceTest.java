package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.CompanyResultRow;
import com.example.corpcontactharvester.model.HarvestJob;
import com.example.corpcontactharvester.model.JobStatus;
import com.example.corpcontactharvester.model.RoleContact;
import com.example.corpcontactharvester.model.RoleStatus;
import com.example.corpcontactharvester.model.RoleType;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;

class ExportServiceTest {

    private final ExportService exportService = new ExportService();

    @Test
    void createsXlsxAndCsvExports() throws Exception {
        HarvestJob job = new HarvestJob("job_test_export", "input.xlsx");
        CompanyResultRow row = new CompanyResultRow("ООО Ромашка");
        row.setProcessingStatus(JobStatus.COMPLETED_WITH_GAPS);
        RoleContact ceo = row.getContactsByRole().get(RoleType.CEO);
        ceo.setFullName("Иванов Иван Иванович");
        ceo.setTitle("Генеральный директор");
        ceo.setMobilePhone("+79161234567");
        ceo.setSourceUrl("https://romashka.ru/about");
        ceo.setStatus(RoleStatus.FOUND);
        job.getResults().add(row);

        exportService.export(job);

        assertThat(Files.exists(job.getXlsxExportPath())).isTrue();
        assertThat(Files.exists(job.getCsvExportPath())).isTrue();
    }
}
