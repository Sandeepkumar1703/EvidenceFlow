package verigate;

import java.util.*;
import static verigate.Decision.Verdict.*;

final class History {
    record Row(int sequence, UUID evidenceId, String revision, String requirement, String suite,
               String observedAt, String startedAt, String endedAt, Integer runnerExit,
               String status, String integrity, Decision.Verdict recordedOutcome,
               Decision.Verdict verification, Map<Decision.Verdict,SortedSet<String>> findings,
               String provenance, boolean selected, Results results,
               List<Reports.Artifact> artifacts, String policySha256) {}

    static List<Row> read(Store store, Policy.Inputs inputs, Store.Attempt candidate,
                          String target, int limit) {
        var rows = new ArrayList<Row>();
        for (var attempt : store.newestFirst()) {
            if (rows.size() >= limit) break;
            var view = new Engine();
            view.inspectSafely(attempt, inputs, null);
            var facts = view.validatedManifest();
            var d = view.decision;
            var start = attempt.start();
            boolean current = attempt == candidate && start.commit().equals(target);
            Decision.Verdict recorded = null;
            String status = "UNVERIFIED";
            if (facts != null) {
                var run = new Decision();
                run.outcomes(facts.suite(), facts.results(), facts.execution().exitCode());
                recorded = run.primary();
                status = "COMPLETED";
            } else if (d.findings().containsKey(INCOMPLETE)) status = "INTERRUPTED";
            else if (d.findings().values().stream().anyMatch(set -> set.contains("CAPTURE_STOPPED")))
                status = "STOPPED";
            store.conflicts(attempt,d);
            String integrity = d.findings().containsKey(INTEGRITY_FAILURE) ? "CHANGED"
                    : facts != null ? "MATCH" : "UNKNOWN";
            var x = facts == null ? null : facts.execution();
            rows.add(new Row(start.sequence(), start.evidenceId(), start.commit(), start.requirementId(),
                    start.suiteId(), start.time(), x == null ? null : x.startedAt(),
                    x == null ? null : x.endedAt(), x == null ? null : x.exitCode(),
                    status, integrity, recorded, d.primary(), d.findings(),
                    start.requirementId().startsWith("SYNTHETIC-") ? "SYNTHETIC_LOCAL_RUN" : "LOCAL_RUNNER",
                    current, facts == null ? null : facts.results(), facts == null ? null : facts.artifacts(),
                    start.policySha256()));
        }
        return rows;
    }

    static void attach(Map<String,Object> output, List<Row> rows, Store store, Decision decision, int limit) {
        output.put("currentVerdict", decision.primary());
        output.put("currentFindings", decision.findings());
        output.put("attemptCount", store.newestFirst().size());
        output.put("history", rows);
        output.put("quarantineCount", store.claims().size());
        output.put("quarantinedClaims", store.claims().stream().limit(limit).toList());
        output.put("notice", "Only currentVerdict evaluates the checkout. Imported claims have no execution authority.");
    }
}
