package com.gerkovger.hephaestus.aconvert;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;

public final class FfmpegCommandRunner implements AutoCloseable {

    private final ExecutorService executor;

    public FfmpegCommandRunner(int threads) {
        if (threads < 1) {
            throw new IllegalArgumentException("threads must be >= 1");
        }

        this.executor = Executors.newFixedThreadPool(threads);
    }

    public List<Result> runAll(Set<Command> commands) throws InterruptedException {
        List<Future<Result>> futures = new ArrayList<>();

        for (Command command : commands) {
            futures.add(executor.submit(() -> runOne(command)));
        }

        List<Result> results = new ArrayList<>();

        for (Future<Result> future : futures) {
            try {
                results.add(future.get());
            } catch (ExecutionException e) {
                throw new RuntimeException("Command execution failed", e.getCause());
            }
        }

        return results;
    }

    private Result runOne(Command command) throws IOException, InterruptedException {
        long started = System.currentTimeMillis();

        ProcessBuilder pb = new ProcessBuilder(command.cmd());
        pb.redirectErrorStream(true); // ffmpeg usually prints progress to stderr

        Process process = pb.start();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)
        )) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.printf("[%s] %s%n", command.name(), line);
            }
        }

        int exitCode = process.waitFor();
        long duration = System.currentTimeMillis() - started;

        return new Result(
                command.name(),
                command.cmd(),
                exitCode,
                duration
        );
    }

    @Override
    public void close() {
        executor.shutdown();
    }
}