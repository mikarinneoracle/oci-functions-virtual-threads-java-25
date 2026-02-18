package com.example.fn;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

/**
 * OCI Function (Java 25): simulate work with sleep 1s per call.
 * JSON input: { "vt": 1 } = parallel with virtual threads, { "vt": 0 } = sequential.
 * Optional "count" (default 5) = number of 1-second sleeps to simulate.
 */
public class HelloFunction {

    public static class Input {
        /** 1 = parallel (virtual threads), 0 = sequential */
        public int vt = 0;
        /** Number of 1-second sleeps to simulate (default 5) */
        public int count = 5;
    }

    public static class Result {
        public String mode;
        public int count;
        public long durationMs;
        public String message;
    }

    public Result handleRequest(Input input) {
        if (input == null) input = new Input();
        int vt = input.vt;
        int count = Math.max(1, Math.min(input.count, 20));

        Instant start = Instant.now();
        if (vt == 1) {
            runParallel(count);
        } else {
            runSequential(count);
        }
        long durationMs = Duration.between(start, Instant.now()).toMillis();

        Result result = new Result();
        result.count = count;
        result.durationMs = durationMs;
        result.mode = (vt == 1) ? "parallel" : "sequential";
        result.message = String.format("%d x 1s sleep in %s: %d ms", count, result.mode, durationMs);
        return result;
    }

    private static void sleepOneSecond() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    private void runSequential(int count) {
        for (int i = 0; i < count; i++) {
            sleepOneSecond();
        }
    }

    private void runParallel(int count) {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<? extends Runnable> tasks = IntStream.range(0, count)
                    .mapToObj(n -> (Runnable) HelloFunction::sleepOneSecond)
                    .toList();
            for (Runnable task : tasks) {
                executor.submit(task);
            }
        }
    }
}
