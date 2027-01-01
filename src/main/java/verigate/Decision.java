
package verigate;

import java.util.*;
import static verigate.Decision.Verdict.*;

final class Decision {

    enum Verdict {
        UNAVAILABLE,
        CONFLICTING_EVIDENCE,
        INTEGRITY_FAILURE,
        INVALID_EVIDENCE,
        DIRTY_WORKTREE,
        STALE,
        MISSING,
        FAILED,
        INCOMPLETE,
        PASS
    }

    private final Map<Verdict, SortedSet<String>> reasons =
            new TreeMap<>();

    final Set<String> notes = new TreeSet<>();

    private boolean verified;

    void add(Verdict v, String reason) {

        IO.require(v != PASS);

        reasons.computeIfAbsent(
                v,
                k -> new TreeSet<>()
        ).add(reason);
    }

    Verdict primary() {

        return reasons.isEmpty()
                ? (verified ? PASS : UNAVAILABLE)
                : reasons.keySet().iterator().next();
    }

    Map<Verdict, SortedSet<String>> findings() {

        return Collections.unmodifiableMap(reasons);
    }

    // Preserve the native verification interface.
    void outcomes(
            Policy policy,
            Results observed,
            int exit
    ) {

        outcomes(
                policy.required(),
                policy.optional(),
                observed,
                exit
        );
    }

    // Shared outcome evaluation for validated test identities.
    void outcomes(
            List<String> required,
            List<String> optional,
            Results observed,
            int exit
    ) {

        IO.require(required != null && !required.isEmpty());
        IO.require(optional != null);
        IO.require(observed != null);

        // Nonzero runner exit must block verification.
        if (exit != 0) {

            add(FAILED, "NONZERO_EXIT");
        }

        // Assertion failures must block verification.
        if (!observed.failed().isEmpty()) {

            add(FAILED, "TEST_FAILURE");
        }

        // Test errors must block even when exit is zero.
        if (!observed.errors().isEmpty()) {

            add(FAILED, "TEST_ERROR");
        }

        // Distinguish runner failures from test failures.
        if (exit != 0
                && observed.failed().isEmpty()
                && observed.errors().isEmpty()) {

            add(FAILED, "RUNNER_FAILURE");
        }

        // Empty execution cannot establish completeness.
        if (observed.executed().isEmpty()) {

            add(INCOMPLETE, "ZERO_EXECUTED");
        }

        var allowed = new HashSet<>(required);

        allowed.addAll(optional);

        var seen = new HashSet<>(observed.executed());

        seen.addAll(observed.skipped());

        // Unexpected tests must not silently pass.
        for (var id : seen) {

            if (!allowed.contains(id)) {

                add(INCOMPLETE, "UNDECLARED " + id);
            }
        }

        // Every required test must be present and executed.
        for (var id : required) {

            if (!seen.contains(id)) {

                add(INCOMPLETE, "MISSING_REQUIRED " + id);

            } else if (observed.skipped().contains(id)) {

                add(INCOMPLETE, "SKIPPED_REQUIRED " + id);
            }
        }

        // Optional cases retain the existing policy.
        for (var id : optional) {

            if (!seen.contains(id)) {

                notes.add("ABSENT_OPTIONAL " + id);
            }

            if (observed.skipped().contains(id)) {

                notes.add("SKIPPED_OPTIONAL " + id);
            }
        }

        verified = true;
    }
}
