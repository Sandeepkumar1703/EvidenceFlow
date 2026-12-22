package ef;

import java.util.*;
import static ef.Decision.Verdict.*;

final class Decision {
    enum Verdict {
        UNAVAILABLE, CONFLICTING_EVIDENCE, INTEGRITY_FAILURE, INVALID_EVIDENCE,
        DIRTY_WORKTREE, STALE, MISSING, FAILED, INCOMPLETE, PASS
    }

    private final Map<Verdict, SortedSet<String>> reasons = new TreeMap<>();
    final Set<String> notes = new TreeSet<>();
    private boolean verified;

    void add(Verdict v, String reason) {
        IO.require(v != PASS);
        reasons.computeIfAbsent(v, k -> new TreeSet<>()).add(reason);
    }

    Verdict primary() {
        return reasons.isEmpty() ? (verified ? PASS : UNAVAILABLE) : reasons.keySet().iterator().next();
    }

    Map<Verdict, SortedSet<String>> findings() { return Collections.unmodifiableMap(reasons); }

    void outcomes(Policy policy, Results observed, int exit) {
        if (exit != 0) add(FAILED, "NONZERO_EXIT");
        if (!observed.failed().isEmpty()) add(FAILED, "TEST_FAILURE");
        if (!observed.errors().isEmpty()) add(FAILED, "TEST_ERROR");
        if (exit != 0 && observed.failed().isEmpty() && observed.errors().isEmpty()) add(FAILED, "RUNNER_FAILURE");
        if (observed.executed().isEmpty()) add(INCOMPLETE, "ZERO_EXECUTED");
        var allowed = new HashSet<>(policy.required());
        allowed.addAll(policy.optional());
        var seen = new HashSet<>(observed.executed());
        seen.addAll(observed.skipped());
        for (var id : seen) if (!allowed.contains(id)) add(INCOMPLETE, "UNDECLARED " + id);
        for (var id : policy.required()) {
            if (!seen.contains(id)) add(INCOMPLETE, "MISSING_REQUIRED " + id);
            else if (observed.skipped().contains(id)) add(INCOMPLETE, "SKIPPED_REQUIRED " + id);
        }
        for (var id : policy.optional()) {
            if (!seen.contains(id)) notes.add("ABSENT_OPTIONAL " + id);
            if (observed.skipped().contains(id)) notes.add("SKIPPED_OPTIONAL " + id);
        }
        verified = true;
    }
}
