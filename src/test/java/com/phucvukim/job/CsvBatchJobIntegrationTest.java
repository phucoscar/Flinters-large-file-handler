package com.phucvukim.job;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvBatchJobIntegrationTest {

    @Test
    void producesCorrectTop10CtrAndCpaFiles(@TempDir Path tempDir) throws Exception {
        // Arrange — write a small CSV with known data
        Path input = tempDir.resolve("test.csv");
        Files.write(input, List.of(
            "campaign_id,date,impressions,clicks,spend,conversions",
            "CMP001,2024-01-01,1000,50,200.00,10",   // CTR=0.05  CPA=20.00
            "CMP002,2024-01-01,2000,60,300.00,15",   // CTR=0.03  CPA=20.00
            "CMP003,2024-01-01,5000,100,500.00,25",  // CTR=0.02  CPA=20.00
            "CMP004,2024-01-01,1000,0,100.00,0"      // CTR=0.00  CPA=N/A (excluded from CPA)
        ));

        Path ctrOutput = tempDir.resolve("top10_ctr.csv");
        Path cpaOutput = tempDir.resolve("top10_cpa.csv");

        // Act
        new CsvBatchJob(input, ctrOutput, cpaOutput).run();

        // Assert — CTR file
        List<String> ctrLines = Files.readAllLines(ctrOutput);
        assertEquals("campaign_id,total_impressions,total_clicks,total_spend,total_conversions,CTR,CPA",
                ctrLines.get(0));
        // CMP001 has highest CTR (0.05) — must be first
        assertTrue(ctrLines.get(1).startsWith("CMP001,"));

        // Assert — CPA file
        List<String> cpaLines = Files.readAllLines(cpaOutput);
        assertEquals("campaign_id,total_impressions,total_clicks,total_spend,total_conversions,CTR,CPA",
                cpaLines.get(0));
        // CMP004 must be excluded (zero conversions)
        cpaLines.stream().skip(1).forEach(line ->
            assertFalse(line.startsWith("CMP004,"), "CMP004 has zero conversions and must be excluded"));
        // Only 3 campaigns have conversions
        assertEquals(4, cpaLines.size()); // header + 3 data rows
    }

    @Test
    void handlesFileWithNoHeader(@TempDir Path tempDir) throws Exception {
        Path input = tempDir.resolve("test.csv");
        Files.write(input, List.of(
            "CMP001,2024-01-01,1000,50,200.00,10"
        ));

        Path ctrOutput = tempDir.resolve("top10_ctr.csv");
        Path cpaOutput = tempDir.resolve("top10_cpa.csv");

        new CsvBatchJob(input, ctrOutput, cpaOutput).run();

        List<String> ctrLines = Files.readAllLines(ctrOutput);
        assertEquals(2, ctrLines.size()); // header + 1 data row
        assertTrue(ctrLines.get(1).startsWith("CMP001,"));
    }

    @Test
    void handlesMalformedRowsGracefully(@TempDir Path tempDir) throws Exception {
        Path input = tempDir.resolve("test.csv");
        Files.write(input, List.of(
            "campaign_id,date,impressions,clicks,spend,conversions",
            "CMP001,2024-01-01,1000,50,200.00,10",
            "BADROW,missing,columns",
            ",2024-01-01,1000,50,200.00,10",
            "CMP002,2024-01-01,not_a_number,50,200.00,10"
        ));

        Path ctrOutput = tempDir.resolve("top10_ctr.csv");
        Path cpaOutput = tempDir.resolve("top10_cpa.csv");

        new CsvBatchJob(input, ctrOutput, cpaOutput).run();

        List<String> ctrLines = Files.readAllLines(ctrOutput);
        // Only CMP001 is valid
        assertEquals(2, ctrLines.size());
        assertTrue(ctrLines.get(1).startsWith("CMP001,"));
    }
}
