package com.phucvukim.job.writer;

import com.phucvukim.model.CampaignStats;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Step 3 — Write.
 *
 * <p>Ranks campaigns by CTR and CPA, then writes the top-10 results
 * to the configured output files.
 */
public class ChunkWriter {

    private static final int TOP_N = 10;

    private final Path ctrOutputPath;
    private final Path cpaOutputPath;

    public ChunkWriter(Path ctrOutputPath, Path cpaOutputPath) {
        this.ctrOutputPath = ctrOutputPath;
        this.cpaOutputPath = cpaOutputPath;
    }

    public void write(Map<String, CampaignStats> global) throws IOException {
        writeRanking(ctrOutputPath, rankByCtr(global));
        writeRanking(cpaOutputPath, rankByCpa(global));
    }

    private List<CampaignStats> rankByCtr(Map<String, CampaignStats> global) {
        return global.values().stream()
                .sorted(Comparator.comparingDouble(CampaignStats::getCtr).reversed())
                .limit(TOP_N)
                .toList();
    }

    private List<CampaignStats> rankByCpa(Map<String, CampaignStats> global) {
        return global.values().stream()
                .filter(s -> s.totalConversions > 0)
                .sorted(Comparator.comparingDouble(CampaignStats::getCpa))
                .limit(TOP_N)
                .toList();
    }

    private void writeRanking(Path outputPath, List<CampaignStats> ranked) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write("campaign_id,total_impressions,total_clicks,total_spend,total_conversions,CTR,CPA");
            writer.newLine();
            for (CampaignStats s : ranked) {
                String cpa = Double.isNaN(s.getCpa()) ? "N/A" : String.format("%.2f", s.getCpa());
                writer.write(String.format("%s,%d,%d,%.2f,%d,%.4f,%s",
                        s.campaignId, s.totalImpressions, s.totalClicks,
                        s.totalSpend, s.totalConversions, s.getCtr(), cpa));
                writer.newLine();
            }
        }
        System.out.printf("[Write]   Written %s (%d rows)%n", outputPath, ranked.size());
    }
}
