package com.phucvukim.job.aggregator;

import com.phucvukim.model.CampaignStats;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

/**
 * Step 2 — Process.
 *
 * <p>Awaits all chunk futures and merges their partial aggregation maps
 * into a single global map.
 */
public class ResultMerger {

    public Map<String, CampaignStats> merge(List<Future<Map<String, CampaignStats>>> futures)
            throws InterruptedException, ExecutionException {

        Map<String, CampaignStats> global = new HashMap<>();

        for (Future<Map<String, CampaignStats>> future : futures) {
            future.get().forEach((id, stats) ->
                global.merge(id, stats, (existing, incoming) -> {
                    existing.merge(incoming);
                    return existing;
                }));
        }

        System.out.printf("[Process] %,d campaigns aggregated%n", global.size());
        return global;
    }
}
