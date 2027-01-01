package verigate;

import org.junit.jupiter.api.Test;
import java.util.*;
import static verigate.Decision.Verdict.*;
import static org.junit.jupiter.api.Assertions.*;

class HumanHandoffTest {
    @Test void readableDecisionKeepsBothRevisionNamesReasonCodesAndAction() throws Exception {
        record Scenario(Decision.Verdict verdict, String code, String explanation, String next) {}
        var scenarios = List.of(
                new Scenario(STALE, "OTHER_REVISION", "saved run tested a different commit", "complete declared suite"),
                new Scenario(INCOMPLETE, "START_WITHOUT_COMPLETION", "run started but has no completion record", "complete declared suite"),
                new Scenario(FAILED, "TEST_FAILURE", "test assertions failed", "correct the test or runner failure"));
        for (var scenario : scenarios) {
            var engine = new Engine();
            String target = "a".repeat(40), tested = "b".repeat(40);
            engine.output.put("operation", "verify");
            engine.output.put("target", target);
            engine.output.put("tested", tested);
            engine.output.put("verdict", scenario.verdict());
            engine.output.put("findings", Map.of(scenario.verdict(), new TreeSet<>(Set.of(scenario.code()))));
            engine.output.put("gate", "BLOCK");
            engine.output.put("action", "technical action supplied by the decision engine");
            String jsonBefore = engine.render(true);
            String human = engine.render(false);
            assertTrue(human.contains("Target SHA (revision being checked): " + target));
            assertTrue(human.contains("Tested SHA (revision covered by the saved run): " + tested));
            assertTrue(human.contains("Verdict: " + scenario.verdict()));
            assertTrue(human.contains(scenario.code()));
            assertTrue(human.contains(scenario.explanation()));
            assertTrue(human.contains("Next action:"));
            assertTrue(human.contains(scenario.next()));
            assertEquals(jsonBefore, engine.render(true));
            assertFalse(jsonBefore.contains("Target SHA (revision being checked)"));
        }
    }

    @Test void readableExportExplainsTheReviewTupleWithoutChangingJsonOrExportRecord() throws Exception {
        var policy = new Policy("REQ-1", "2", "unit", List.of("Fee#threshold"), List.of(), "none");
        var inputs = new Policy.Inputs(policy, "a".repeat(64), "b".repeat(64));
        var results = new Results(List.of("Fee#threshold"), List.of("Fee#threshold"), List.of(), List.of(), List.of());
        var decision = new Decision();
        decision.outcomes(policy, results, 0);
        UUID run = UUID.randomUUID();
        String candidate = "c".repeat(40), tested = "c".repeat(40);
        var record = Handoff.create(inputs, candidate, run, 7, decision, results);
        String recordBefore = IO.Mapper.JSON.writeValueAsString(record);
        var engine = new Engine();
        engine.output.put("operation", "export");
        engine.output.put("candidate", candidate);
        engine.output.put("testVerdict", PASS);
        engine.output.put("gate", "ALLOW_TEST_GATE_ONLY");
        engine.output.put("export", "candidate.json");
        engine.output.put("manualReview", "PENDING");
        engine.output.put("releaseApproval", "NOT_GRANTED");
        engine.rememberExportForHuman(record, tested);

        String json = engine.render(true);
        String human = engine.render(false);
        assertEquals(IO.Mapper.JSON.writeValueAsString(engine.output), json);
        assertEquals(recordBefore, IO.Mapper.JSON.writeValueAsString(record));
        assertTrue(human.contains("Candidate SHA (revision being handed off): " + candidate));
        assertTrue(human.contains("Tested SHA (revision covered by the saved run): " + tested));
        assertTrue(human.contains("Requirement: REQ-1 version 2"));
        assertTrue(human.contains("Run ID: " + run));
        assertTrue(human.contains("Policy SHA: " + inputs.policySha256()));
        assertTrue(human.contains("Manual review: PENDING"));
        assertTrue(human.contains("Release approval: NOT_GRANTED"));
        assertTrue(human.contains("does not approve release"));
    }
}
