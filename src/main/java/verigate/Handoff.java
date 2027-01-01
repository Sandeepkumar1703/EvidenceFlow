package verigate;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import static verigate.IO.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

/** Allowlisted release handoff. It records test eligibility and leaves review pending. */
final class Handoff {
    static final class DestinationException extends IllegalArgumentException {
        DestinationException() { super("Unsafe or existing export destination"); }
    }
    record Review(String status, String requirementId, String requirementVersion,
                  String candidateSha256, UUID runId, String policySha256,
                  String decision, String reviewerAlias, String rationale) {}
    record Export(int schemaVersion, String requirementId, String requirementVersion,
                  String suiteId, String candidateSha256, UUID runId, Integer sequence,
                  String policySha256, Decision.Verdict testVerdict, String gate,
                  List<String> requiredCases, List<String> optionalCases,
                  Map<Decision.Verdict,SortedSet<String>> findings, Results results,
                  String exportedAt, Review manualReview) {}

    static Export create(Policy.Inputs inputs, String sha, UUID runId, Integer sequence,
                         Decision decision, Results results) {
        var policy = inputs.suite();
        var review = new Review("PENDING", policy.requirementId(), policy.requirementVersion(),
                sha, runId, inputs.policySha256(), null, null, null);
        return new Export(1, policy.requirementId(), policy.requirementVersion(), policy.suiteId(),
                sha, runId, sequence, inputs.policySha256(), decision.primary(),
                decision.primary() == Decision.Verdict.PASS ? "ALLOW_TEST_GATE_ONLY" : "BLOCK",
                policy.required(), policy.optional(),
                decision.findings(), results, Instant.now().toString(), review);
    }

    static Path write(Path home, String name, Export record) throws IOException {
        if (!name.matches("[A-Za-z0-9][A-Za-z0-9_.-]{0,99}\\.json")
                || name.equals(".") || name.equals("..")) throw new DestinationException();
        Path exports = directory(home.resolve("exports"));
        Path target = exports.resolve(name);
        if (!Files.notExists(target, NOFOLLOW_LINKS)) throw new DestinationException();
        publish(target, encode(record));
        return target;
    }

    static boolean reviewMatches(Export export, Review review) {
        if (review == null || export == null) return false;
        return export.testVerdict() == Decision.Verdict.PASS
                && "APPROVE".equals(review.decision())
                && "COMPLETE".equals(review.status())
                && Objects.equals(review.requirementId(), export.requirementId())
                && Objects.equals(review.requirementVersion(), export.requirementVersion())
                && Objects.equals(review.candidateSha256(), export.candidateSha256())
                && Objects.equals(review.runId(), export.runId())
                && Objects.equals(review.policySha256(), export.policySha256())
                && review.reviewerAlias() != null
                && review.reviewerAlias().matches("[A-Za-z0-9][A-Za-z0-9_.-]{0,39}");
    }

    private Handoff() {}
}
