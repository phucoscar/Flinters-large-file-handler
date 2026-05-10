package com.phucvukim.job.reader;

import com.phucvukim.job.processor.ChunkProcessor;
import com.phucvukim.model.CampaignStats;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;

/**
 * Step 1 — Read.
 *
 * <p>Streams the input file line-by-line, batches lines into fixed-size chunks,
 * and submits each chunk to the thread pool for parallel processing.
 * A semaphore limits queued chunks so heap usage stays bounded.
 */
public class ChunkReader {

    /** Lines per chunk — ~5 MB of strings at ~100 bytes/line. */
    private static final int CHUNK_SIZE = 50_000;

    private final Path            inputPath;
    private final ExecutorService pool;
    private final Semaphore       semaphore;

    public ChunkReader(Path inputPath, ExecutorService pool, Semaphore semaphore) {
        this.inputPath = inputPath;
        this.pool      = pool;
        this.semaphore = semaphore;
    }

    public List<Future<Map<String, CampaignStats>>> read()
            throws IOException, InterruptedException {

        List<Future<Map<String, CampaignStats>>> futures = new ArrayList<>();
        long totalLines = 0;

        try (BufferedReader reader = Files.newBufferedReader(inputPath, StandardCharsets.UTF_8)) {
            skipHeaderIfPresent(reader);

            List<String> chunk = new ArrayList<>(CHUNK_SIZE);
            String line;
            while ((line = reader.readLine()) != null) {
                chunk.add(line);
                totalLines++;
                if (chunk.size() == CHUNK_SIZE) {
                    submitChunk(futures, chunk);
                    chunk = new ArrayList<>(CHUNK_SIZE);
                }
            }
            if (!chunk.isEmpty()) {
                submitChunk(futures, chunk);
            }
        }

        System.out.printf("[Read]    %,d lines submitted in %,d chunks (chunk size: %,d)%n",
                totalLines, futures.size(), CHUNK_SIZE);
        return futures;
    }

    /**
     * Peeks at the first line and consumes it only if it is a header.
     * Resets the reader position if the first line is a data row.
     */
    private void skipHeaderIfPresent(BufferedReader reader) throws IOException {
        reader.mark(8192);
        String firstLine = reader.readLine();
        if (firstLine == null || !isHeader(firstLine)) {
            reader.reset();
        }
    }

    /**
     * Returns true if the impressions column (index 2) is non-numeric,
     * which indicates a header row rather than a data row.
     */
    private boolean isHeader(String line) {
        String[] cols = line.split(",", -1);
        if (cols.length < 3) return false;
        try {
            Long.parseLong(cols[2].trim());
            return false;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    /**
     * Acquires a semaphore permit and submits the chunk to the pool.
     * The permit is released inside the task after processing finishes,
     * throttling the reader so it never queues too many chunks at once.
     */
    private void submitChunk(List<Future<Map<String, CampaignStats>>> futures,
                             List<String> chunk) throws InterruptedException {
        semaphore.acquire();
        List<String> snapshot = chunk;
        futures.add(pool.submit(() -> {
            try {
                return new ChunkProcessor(snapshot).call();
            } finally {
                semaphore.release();
            }
        }));
    }
}