package ef;

import java.util.*;

// One optional process-local trace. No paths, identifiers or payloads.
final class Profile {
    private static final boolean ENABLED = Boolean.getBoolean("ef.profile");
    private static final Map<String,Long> micros = new java.util.concurrent.ConcurrentHashMap<>();
    static long start() { return ENABLED ? System.nanoTime() : 0; }

    static void stop(String phase, long start) {
        if (ENABLED) micros.merge(phase, (System.nanoTime() - start) / 1000, Long::sum);
    }

    static void report(long uptime) {
        if (!ENABLED) return;
        var report = new TreeMap<>(micros);
        report.put("entryUptime", uptime * 1000);
        try { System.err.println(IO.JSON.writeValueAsString(report)); }
        catch (Exception ignored) { /* Diagnostics must not affect eligibility. */ }
    }
}
