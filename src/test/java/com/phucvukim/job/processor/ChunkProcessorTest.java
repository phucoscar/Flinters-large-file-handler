package com.phucvukim.job.processor;

import com.phucvukim.model.CampaignStats;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ChunkProcessorTest {

    @Test
    void parsesValidRowCorrectly() {
        List<String> lines = List.of("CMP001,2024-01-01,1000,50,200.00,10");

        Map<String, CampaignStats> result = new ChunkProcessor(lines).call();

        CampaignStats stats = result.get("CMP001");
        assertNotNull(stats);
        assertEquals(1000, stats.totalImpressions);
        assertEquals(50,   stats.totalClicks);
        assertEquals(200.0, stats.totalSpend, 0.001);
        assertEquals(10,   stats.totalConversions);
    }

    @Test
    void aggregatesMultipleRowsForSameCampaign() {
        List<String> lines = List.of(
            "CMP001,2024-01-01,1000,50,200.00,10",
            "CMP001,2024-01-02,2000,80,300.00,15"
        );

        Map<String, CampaignStats> result = new ChunkProcessor(lines).call();

        CampaignStats stats = result.get("CMP001");
        assertEquals(3000, stats.totalImpressions);
        assertEquals(130,  stats.totalClicks);
        assertEquals(500.0, stats.totalSpend, 0.001);
        assertEquals(25,   stats.totalConversions);
    }

    @Test
    void skipsBlankLines() {
        List<String> lines = List.of("", "   ", "CMP001,2024-01-01,1000,50,200.00,10");

        Map<String, CampaignStats> result = new ChunkProcessor(lines).call();

        assertEquals(1, result.size());
    }

    @Test
    void skipsMalformedRowWithWrongColumnCount() {
        List<String> lines = List.of("CMP001,2024-01-01,1000,50");

        Map<String, CampaignStats> result = new ChunkProcessor(lines).call();

        assertTrue(result.isEmpty());
    }

    @Test
    void skipsRowWithNonNumericValues() {
        List<String> lines = List.of("CMP001,2024-01-01,abc,50,200.00,10");

        Map<String, CampaignStats> result = new ChunkProcessor(lines).call();

        assertTrue(result.isEmpty());
    }

    @Test
    void skipsRowWithEmptyCampaignId() {
        List<String> lines = List.of(",2024-01-01,1000,50,200.00,10");

        Map<String, CampaignStats> result = new ChunkProcessor(lines).call();

        assertTrue(result.isEmpty());
    }

    @Test
    void handlesDifferentCampaignsInSameChunk() {
        List<String> lines = List.of(
            "CMP001,2024-01-01,1000,50,200.00,10",
            "CMP002,2024-01-01,2000,100,400.00,20"
        );

        Map<String, CampaignStats> result = new ChunkProcessor(lines).call();

        assertEquals(2, result.size());
        assertNotNull(result.get("CMP001"));
        assertNotNull(result.get("CMP002"));
    }
}
