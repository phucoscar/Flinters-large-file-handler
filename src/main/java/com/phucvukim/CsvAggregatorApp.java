package com.phucvukim;

import com.phucvukim.job.CsvBatchJob;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * CLI entry point.
 *
 * <pre>
 * Usage:
 *   java -jar large-file-handler.jar &lt;input.csv&gt; [output_dir]
 *
 * Arguments:
 *   input.csv   — path to the ~1 GB campaign CSV file
 *   output_dir  — optional directory for output files (default: current directory)
 *
 * Outputs written to output_dir:
 *   top10_ctr.csv  — top 10 campaigns by highest CTR
 *   top10_cpa.csv  — top 10 campaigns by lowest CPA (zero-conversion campaigns excluded)
 * </pre>
 */
public class CsvAggregatorApp {

    public static void main(String[] args) {
        validateArgs(args);

        Path inputPath = Path.of(args[0]);
        validateInputFile(inputPath);

        Path outputDir = args.length >= 2 ? Path.of(args[1]) : Path.of(".");
        validateOutputDir(outputDir);

        Path ctrOutput = outputDir.resolve("top10_ctr.csv");
        Path cpaOutput = outputDir.resolve("top10_cpa.csv");

        System.out.printf("Input:  %s%n", inputPath.toAbsolutePath());
        System.out.printf("Output: %s, %s%n", ctrOutput.toAbsolutePath(), cpaOutput.toAbsolutePath());

        long startMs = System.currentTimeMillis();
        try {
            new CsvBatchJob(inputPath, ctrOutput, cpaOutput).run();
        } catch (Exception e) {
            System.err.printf("Fatal error: %s%n", e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
        long elapsed = System.currentTimeMillis() - startMs;
        System.out.printf("Done in %.2f seconds%n", elapsed / 1000.0);
    }

    private static void validateArgs(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java -jar large-file-handler.jar <input.csv> [output_dir]");
            System.exit(1);
        }
    }

    private static void validateInputFile(Path inputPath) {
        if (!Files.exists(inputPath) || !Files.isRegularFile(inputPath)) {
            System.err.printf("Error: input file not found: %s%n", inputPath.toAbsolutePath());
            System.exit(1);
        }
    }

    private static void validateOutputDir(Path outputDir) {
        if (!Files.exists(outputDir)) {
            try {
                Files.createDirectories(outputDir);
            } catch (Exception e) {
                System.err.printf("Error: cannot create output directory: %s%n", outputDir.toAbsolutePath());
                System.exit(1);
            }
        }
        if (!Files.isDirectory(outputDir)) {
            System.err.printf("Error: output path is not a directory: %s%n", outputDir.toAbsolutePath());
            System.exit(1);
        }
    }
}
