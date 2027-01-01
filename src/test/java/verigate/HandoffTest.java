package verigate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static verigate.Decision.Verdict.*;
import static org.junit.jupiter.api.Assertions.*;

class HandoffTest {
    @TempDir Path root;
    private final Policy policy = new Policy("REQ-1", "2", "unit", List.of("Fee#threshold"), List.of(), "none");
    private final Policy.Inputs inputs = new Policy.Inputs(policy, "a".repeat(64), "b".repeat(64));

    @Test void exportUsesAllowlistAndNeverApprovesRelease() throws Exception {
        var decision = new Decision();
        decision.outcomes(policy, new Results(List.of("Fee#threshold"), List.of("Fee#threshold"),
                List.of(), List.of(), List.of()), 0);
        var record = Handoff.create(inputs, "c".repeat(40), UUID.randomUUID(), 1, decision,
                new Results(List.of("Fee#threshold"), List.of("Fee#threshold"), List.of(), List.of(), List.of()));
        Path file = Handoff.write(root, "candidate.json", record);
        String json = Files.readString(file);
        assertTrue(json.contains("ALLOW_TEST_GATE_ONLY"));
        assertTrue(json.contains("PENDING"));
        assertFalse(Handoff.reviewMatches(record, record.manualReview()));
        assertFalse(json.contains(root.toString()));
        assertThrows(IllegalArgumentException.class, () -> Handoff.write(root, "candidate.json", record));
        assertThrows(IllegalArgumentException.class, () -> Handoff.write(root, "../escape.json", record));
    }

    @Test void manualApprovalMustMatchEveryRevisionBoundField() {
        var d = new Decision();
        d.outcomes(policy, new Results(List.of("Fee#threshold"), List.of("Fee#threshold"),
                List.of(), List.of(), List.of()), 0);
        UUID run = UUID.randomUUID();
        var export = Handoff.create(inputs, "c".repeat(40), run, 7, d, null);
        var review = new Handoff.Review("COMPLETE", "REQ-1", "2", "c".repeat(40), run,
                "a".repeat(64), "APPROVE", "reviewer-1", null);
        assertTrue(Handoff.reviewMatches(export, review));
        assertFalse(Handoff.reviewMatches(export, new Handoff.Review("COMPLETE", "REQ-1", "2",
                "d".repeat(40), run, "a".repeat(64), "APPROVE", "reviewer-1", null)));
        assertFalse(Handoff.reviewMatches(export, new Handoff.Review("COMPLETE", "REQ-1", "2",
                "c".repeat(40), UUID.randomUUID(), "a".repeat(64), "APPROVE", "reviewer-1", null)));
        assertFalse(Handoff.reviewMatches(export, new Handoff.Review("COMPLETE", "REQ-1", "3",
                "c".repeat(40), run, "a".repeat(64), "APPROVE", "reviewer-1", null)));
        assertFalse(Handoff.reviewMatches(export, new Handoff.Review("COMPLETE", "REQ-1", "2",
                "c".repeat(40), run, "z".repeat(64), "APPROVE", "reviewer-1", null)));
        assertFalse(Handoff.reviewMatches(export, new Handoff.Review("COMPLETE", "REQ-1", "2",
                "c".repeat(40), run, "a".repeat(64), "REJECT", "reviewer-1", null)));
    }

    @Test void blockedGateCannotBeApprovedAndReviewerAliasIsRestricted() {
        var d = new Decision();
        d.add(FAILED, "TEST_FAILURE");
        var export = Handoff.create(inputs, "c".repeat(40), UUID.randomUUID(), 1, d, null);
        var review = new Handoff.Review("COMPLETE", "REQ-1", "2", "c".repeat(40), export.runId(),
                "a".repeat(64), "APPROVE", "reviewer-1", null);
        assertFalse(Handoff.reviewMatches(export, review));
        var passed = Handoff.create(inputs, "c".repeat(40), export.runId(), 1, passing(), null);
        assertFalse(Handoff.reviewMatches(passed, new Handoff.Review("COMPLETE", "REQ-1", "2",
                "c".repeat(40), export.runId(), "a".repeat(64), "APPROVE", "someone@example.com", null)));
    }

    @Test void privateReportDiagnosticIsNotCopiedIntoExport() throws Exception {
        String sentinel = "PRIVATE_SENTINEL_STAGE04_7F93";
        byte[] report = ("<testsuite tests=\"1\" failures=\"0\" errors=\"0\" skipped=\"0\">"
                + "<system-out>" + sentinel + "</system-out><testcase classname=\"Fee\" name=\"threshold\"/>"
                + "</testsuite>").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var results = Reports.parse(List.of(report));
        var export = Handoff.create(inputs, "c".repeat(40), UUID.randomUUID(), 1, passing(), results);
        assertFalse(IO.Mapper.JSON.writeValueAsString(export).contains(sentinel));
    }

    private Decision passing() {
        var d = new Decision();
        d.outcomes(policy, new Results(List.of("Fee#threshold"), List.of("Fee#threshold"),
                List.of(), List.of(), List.of()), 0);
        return d;
    }
}
