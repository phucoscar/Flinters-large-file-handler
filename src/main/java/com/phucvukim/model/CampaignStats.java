package com.phucvukim.model;

/**
 * Accumulates aggregate metrics for a single campaign.
 * Not thread-safe — each chunk produces its own instance;
 * merging happens only on the main thread.
 */
public class CampaignStats {

    public final String campaignId;
    public long   totalImpressions;
    public long   totalClicks;
    public double totalSpend;
    public long   totalConversions;

    public CampaignStats(String campaignId) {
        this.campaignId = campaignId;
    }

    /** Absorbs another partial result for the same campaign. */
    public void merge(CampaignStats other) {
        this.totalImpressions += other.totalImpressions;
        this.totalClicks      += other.totalClicks;
        this.totalSpend       += other.totalSpend;
        this.totalConversions += other.totalConversions;
    }

    /** CTR = clicks / impressions. Returns 0 when impressions == 0. */
    public double getCtr() {
        return totalImpressions == 0 ? 0.0 : (double) totalClicks / totalImpressions;
    }

    /**
     * CPA = spend / conversions.
     * Returns {@link Double#NaN} when conversions == 0 (caller must exclude from ranking).
     */
    public double getCpa() {
        return totalConversions == 0 ? Double.NaN : totalSpend / totalConversions;
    }
}