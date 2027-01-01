package verigate;

import java.io.*;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

record ProcessRun(Instant startedAt, Instant endedAt, long elapsedMs, Integer exitCode,
                  byte[] out, byte[] err, boolean truncated, boolean timedOut) {
    private record Capture(byte[] data, boolean truncated) {}

    private static Capture drain(InputStream stream) throws IOException {
        try (stream) {
            byte[] buf = stream.readNBytes(IO.MIB);
            // A short readNBytes already reached EOF. On Linux a timed-out
            // process can close its pipe before a redundant second read.
            return new Capture(buf, buf.length == IO.MIB && stream.transferTo(OutputStream.nullOutputStream()) > 0);
        }
    }

    static ProcessRun execute(Path dir, List<String> command, int seconds)
            throws IOException, InterruptedException {
        var pb = new ProcessBuilder(command).directory(dir.toFile());
        pb.environment().keySet().removeIf(k -> k.startsWith("GIT_") || k.startsWith("MAVEN_")
                || Set.of("_JAVA_OPTIONS", "JDK_JAVA_OPTIONS", "JAVA_TOOL_OPTIONS", "CLASSPATH").contains(k));
        pb.environment().put("GIT_TERMINAL_PROMPT", "0");
        // Two blocking pipes per process. Keep both draining even on a small JVM.
        var pool = Executors.newFixedThreadPool(2, Thread.ofPlatform().daemon().factory());
        Instant start = Instant.now();
        long nanos = System.nanoTime();
        Process process = null;
        try {
            Process started = pb.start();
            process = started;
            started.getOutputStream().close();
            var stdout = pool.submit(() -> drain(started.getInputStream()));
            var stderr = pool.submit(() -> drain(started.getErrorStream()));
            if (!started.waitFor(seconds, TimeUnit.SECONDS)) {
                started.descendants().forEach(ProcessHandle::destroyForcibly);
                started.destroyForcibly();
                if (!started.waitFor(5, TimeUnit.SECONDS)) throw new InterruptedIOException("Timeout process did not terminate");
                Instant end = Instant.now();
                long duration = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - nanos);
                Capture out = stdout.get(5, TimeUnit.SECONDS);
                Capture err = stderr.get(5, TimeUnit.SECONDS);
                return new ProcessRun(start, end, duration, null, out.data, err.data,
                        out.truncated || err.truncated, true);
            }
            Instant end = Instant.now();
            long duration = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - nanos);
            Capture out = stdout.get(5, TimeUnit.SECONDS);
            Capture err = stderr.get(5, TimeUnit.SECONDS);
            return new ProcessRun(start, end, duration, started.exitValue(), out.data, err.data,
                    out.truncated || err.truncated, false);
        } catch (TimeoutException | ExecutionException e) {
            throw new IOException("Process capture unavailable", e);
        } finally {
            if (process != null && process.isAlive()) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
            }
            pool.shutdownNow();
        }
    }
}
