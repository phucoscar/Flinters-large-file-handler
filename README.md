# Large File Handler — Campaign CSV Aggregator

A Java 17 CLI application that reads a ~1GB campaign CSV file, aggregates metrics by `campaign_id`, and outputs the top 10 campaigns by CTR and lowest CPA.

---

## Setup

**Requirements:**
- Java 17+
- Maven 3.6+

**Build:**
```bash
mvn package -q
```

This produces `target/large-file-handler.jar`.

**Run tests:**
```bash
mvn test
```

---

## How to Run

```bash
java -jar target/large-file-handler.jar <input.csv> [output_dir]
```

**Example:**
```bash
java -jar target/large-file-handler.jar ad_data.csv results/
```

**Arguments:**
| Argument | Required | Description |
|---|---|---|
| `input.csv` | Yes | Path to the campaign CSV file |
| `output_dir` | No | Output directory (default: current directory) |

**Output files written to `output_dir`:**
- `top10_ctr.csv` — Top 10 campaigns by highest CTR
- `top10_cpa.csv` — Top 10 campaigns by lowest CPA (zero-conversion campaigns excluded)

---

## Output Format

Both files share the same 7-column format:

```
campaign_id,total_impressions,total_clicks,total_spend,total_conversions,CTR,CPA
```

---

## Libraries Used

No external dependencies — Java standard library only:

| Package | Usage |
|---|---|
| `java.nio.file` | File I/O |
| `java.io` | Buffered reading/writing |
| `java.util.concurrent` | Thread pool, semaphore, futures |
| `java.util.stream` | Sorting and filtering results |

---

## Performance (1GB file — 26,843,544 rows)

| Metric | Value |
|---|---|
| Processing time | ~5 seconds |
| Threads | 8 (= CPU cores) |
| Chunk size | 50,000 lines per chunk |
| Max chunks in RAM at once | 16 (= threads × 2) |

**Memory strategy:** A semaphore limits the number of chunks queued at any moment to `threads × 2`, so heap usage stays bounded regardless of file size. The file is never fully loaded into memory.

---

## Project Structure

```
src/main/java/com/phucvukim/
├── CsvAggregatorApp.java          # CLI entry point
├── model/
│   └── CampaignStats.java         # Data model
└── job/
    ├── CsvBatchJob.java           # Orchestrator: Read → Process → Write
    ├── aggregator/
    │   └── ResultMerger.java      # Step 2: merge partial maps into global map
    ├── processor/
    │   └── ChunkProcessor.java    # Chunk worker: parse lines → partial map
    ├── reader/
    │   └── ChunkReader.java       # Step 1: stream file, submit chunks
    └── writer/
        └── ChunkWriter.java       # Step 3: rank and write CSV output
```

---

## Design Decisions

**Chunk-based streaming instead of loading the full file**
The file is ~1GB which exceeds typical heap limits. Reading line-by-line and batching into 50,000-line chunks keeps memory usage bounded regardless of file size.

**Semaphore for backpressure**
Without a limit, the reader thread would enqueue hundreds of chunks before workers finish processing them, exhausting heap memory. A semaphore capped at `threads × 2` ensures at most 16 chunks exist in memory at once — enough to keep all threads busy without unbounded growth.

**Fixed thread pool sized to CPU cores**
I/O is handled by the main thread; workers do pure CPU work (string parsing, arithmetic). Sizing the pool to `availableProcessors()` avoids context-switch overhead from having more threads than cores.

**Merging on the main thread, not in workers**
Each worker returns an independent partial map. Merging happens sequentially on the main thread after all futures complete. This avoids shared mutable state and the need for thread-safe data structures in the hot path.

**No external dependencies**
The entire solution uses only the Java standard library (`java.util.concurrent`, `java.nio.file`, `java.util.stream`). This keeps the JAR small and eliminates dependency management overhead.
