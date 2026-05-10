AI Assistant: Claude Sonnet 4.6 (claude.ai/code)

**Prompt 1**
I have a ~1GB CSV file with schema: campaign_id, date, impressions, clicks,
spend, conversions. need to build a Java 17 CLI app (Maven) that reads it
and aggregates by campaign_id: total_impressions, total_clicks, total_spend,
total_conversions, CTR = total_clicks/total_impressions,
CPA = total_spend/total_conversions (skip CPA if conversions = 0).

output: top10_ctr.csv (top 10 highest CTR) and top10_cpa.csv (top 10 lowest CPA,
exclude campaigns with zero conversions).

file is too large to load into RAM so use chunk-based parallel processing.
clean code, handle malformed rows and missing files.

**Prompt 2**
Please refactor the source with a clear batch job structure with three explicit
steps: Read, Process, Write. But keep the chunk based parallel processing logic
as before.

**Prompt 3**
The output files are missing the CPA column in top10_ctr.csv and CTR column in
top10_cpa.csv. Both files should have all 7 columns:
campaign_id, total_impressions, total_clicks, total_spend, total_conversions, CTR, CPA.
Headers should be uppercase (CTR, CPA).

**Prompt 4**
The expected output format uses tab-separated values and different decimal precision:
CTR with 4 decimal places, CPA with 2 decimal places.
→ Switched to tab delimiter, then switched back to comma (CSV) after realizing
tab causes all columns to merge into one cell in Excel.

**Prompt 5**
Create a README.md with: setup instructions, how to run, libraries used,
processing time, peak memory usage, and project structure.

**Prompt 6**
Add unit tests and integration tests using JUnit 5 to verify correctness:
parsing valid/malformed rows, aggregation across chunks, top-N ranking,
and zero-conversion exclusion.