package com.phucvukim.job;

import com.phucvukim.job.aggregator.ResultMerger;
import com.phucvukim.job.reader.ChunkReader;
import com.phucvukim.job.writer.ChunkWriter;
import com.phucvukim.model.CampaignStats;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;

/**
 * Runs the three-step batch job: Read → Process → Write.
 */
public class CsvBatchJob {

    private static final int MAX_IN_FLIGHT_MULTIPLIER = 2;

    private final Path inputPath;
    private final Path ctrOutputPath;
    private final Path cpaOutputPath;

    public CsvBatchJob(Path inputPath, Path ctrOutputPath, Path cpaOutputPath) {
        this.inputPath     = inputPath;
        this.ctrOutputPath = ctrOutputPath;
        this.cpaOutputPath = cpaOutputPath;
    }

    public void run() throws IOException, InterruptedException, ExecutionException {
        int threads   = Runtime.getRuntime().availableProcessors();
        ExecutorService pool      = Executors.newFixedThreadPool(threads);
        Semaphore       semaphore = new Semaphore(threads * MAX_IN_FLIGHT_MULTIPLIER);

        System.out.printf("Using %d threads%n", threads);

        try {
            // Step 1: Read
            List<Future<Map<String, CampaignStats>>> futures =
                    new ChunkReader(inputPath, pool, semaphore).read();

            // Step 2: Process
            Map<String, CampaignStats> global =
                    new ResultMerger().merge(futures);

            // Step 3: Write
            new ChunkWriter(ctrOutputPath, cpaOutputPath).write(global);

        } finally {
            pool.shutdown();
        }
    }
}