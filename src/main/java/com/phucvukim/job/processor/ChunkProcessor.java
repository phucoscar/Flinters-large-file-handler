package com.phucvukim.job.processor;

import com.phucvukim.model.CampaignStats;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Processes one batch of raw CSV lines and returns a partial aggregation map
 * keyed by campaign_id.
 *
 * <p>Expected column order (0-based):
 * <pre>campaign_id, date, impressions, clicks, spend, conversions</pre>
 *
 * <p>Malformed rows (wrong column count, non-numeric values) are silently skipped.
 */
public class ChunkProcessor implements Callable<Map<String, CampaignStats>> {

    private static final int IDX_CAMPAIGN    = 0;
    private static final int IDX_IMPRESSIONS = 2;
    private static final int IDX_CLICKS      = 3;
    private static final int IDX_SPEND       = 4;
    private static final int IDX_CONVERSIONS = 5;
    private static final int EXPECTED_COLS   = 6;

    private final List<String> lines;

    public ChunkProcessor(List<String> lines) {
        this.lines = lines;
    }

    @Override
    public Map<String, CampaignStats> call() {
        Map<String, CampaignStats> partial = new HashMap<>();

        for (String line : lines) {
            if (line.isBlank()) continue;

            String[] cols = line.split(",", -1);
            if (cols.length != EXPECTED_COLS) continue;

            String campaignId = cols[IDX_CAMPAIGN].trim();
            if (campaignId.isEmpty()) continue;

            try {
                long   impressions = Long.parseLong(cols[IDX_IMPRESSIONS].trim());
                long   clicks      = Long.parseLong(cols[IDX_CLICKS].trim());
                double spend       = Double.parseDouble(cols[IDX_SPEND].trim());
                long   conversions = Long.parseLong(cols[IDX_CONVERSIONS].trim());

                CampaignStats stats = partial.computeIfAbsent(campaignId, CampaignStats::new);
                stats.totalImpressions += impressions;
                stats.totalClicks      += clicks;
                stats.totalSpend       += spend;
                stats.totalConversions += conversions;

            } catch (NumberFormatException e) {
                // malformed row — skip
            }
        }

        return partial;
    }
}
