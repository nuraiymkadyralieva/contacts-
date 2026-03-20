package com.example.corpcontactharvester.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HarvestJobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @TempDir
    Path tempDir;

    @Test
    void startsJobAndReturnsStatus() throws Exception {
        Path inputFile = tempDir.resolve("companies.xlsx");
        createWorkbook(inputFile);

        String body = objectMapper.writeValueAsString(Map.of(
                "inputFile", inputFile.toString(),
                "sheetName", "Лист1",
                "companyColumn", "Компания"
        ));

        String response = mockMvc.perform(post("/api/v1/jobs/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String jobId = objectMapper.readTree(response).get("jobId").asText();

        mockMvc.perform(get("/api/v1/jobs/" + jobId + "/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value(jobId));
    }

    private void createWorkbook(Path path) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             OutputStream outputStream = Files.newOutputStream(path)) {
            var sheet = workbook.createSheet("Лист1");
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("Компания");
            header.createCell(1).setCellValue("Генеральный директор");
            header.createCell(2).setCellValue("Должность");

            var row = sheet.createRow(1);
            row.createCell(0).setCellValue("ПАО Газпром");
            row.createCell(1).setCellValue("Алексей Миллер");
            row.createCell(2).setCellValue("CEO");

            workbook.write(outputStream);
        }
    }
}
