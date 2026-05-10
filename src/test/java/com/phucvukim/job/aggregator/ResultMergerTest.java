package com.phucvukim.job.aggregator;

import com.phucvukim.model.CampaignStats;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class ResultMergerTest {

    @Test
    void mergesPartialMapsFromMultipleChunks() throws Exception {
        CampaignStats chunk1 = new CampaignStats("CMP001");
        chunk1.totalImpressions = 1000;
        chunk1.totalClicks      = 50;
        chunk1.totalSpend       = 200.0;
        chunk1.totalConversions = 10;

        CampaignStats chunk2 = new CampaignStats("CMP001");
        chunk2.totalImpressions = 2000;
        chunk2.totalClicks      = 80;
        chunk2.totalSpend       = 300.0;
        chunk2.totalConversions = 15;

        Future<Map<String, CampaignStats>> f1 = CompletableFuture.completedFuture(Map.of("CMP001", chunk1));
        Future<Map<String, CampaignStats>> f2 = CompletableFuture.completedFuture(Map.of("CMP001", chunk2));

        Map<String, CampaignStats> global = new ResultMerger().merge(List.of(f1, f2));

        CampaignStats merged = global.get("CMP001");
        assertNotNull(merged);
        assertEquals(3000,  merged.totalImpressions);
        assertEquals(130,   merged.totalClicks);
        assertEquals(500.0, merged.totalSpend, 0.001);
        assertEquals(25,    merged.totalConversions);
    }

    @Test
    void keepsCampaignsSeparateWhenDifferentIds() throws Exception {
        CampaignStats stats1 = new CampaignStats("CMP001");
        stats1.totalImpressions = 1000;

        CampaignStats stats2 = new CampaignStats("CMP002");
        stats2.totalImpressions = 2000;

        Future<Map<String, CampaignStats>> f1 = CompletableFuture.completedFuture(Map.of("CMP001", stats1));
        Future<Map<String, CampaignStats>> f2 = CompletableFuture.completedFuture(Map.of("CMP002", stats2));

        Map<String, CampaignStats> global = new ResultMerger().merge(List.of(f1, f2));

        assertEquals(2, global.size());
        assertEquals(1000, global.get("CMP001").totalImpressions);
        assertEquals(2000, global.get("CMP002").totalImpressions);
    }
}
