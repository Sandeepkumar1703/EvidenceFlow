
package verigate;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DecisionTest {

    private static final String ID = "ExampleTest#check";

    private Policy policy() {
        return new Policy(
                "app",
                "1",
                "suite",
                List.of(ID),
                List.of(),
                "none"
        );
    }

    @Test
    void testErrorBlocksEvenWithZeroExit() {

        var results = new Results(
                List.of(ID),
                List.of(),
                List.of(),
                List.of(ID),
                List.of()
        );

        var decision = new Decision();

        decision.outcomes(policy(), results, 0);

        assertEquals(
                Decision.Verdict.FAILED,
                decision.primary()
        );

        assertTrue(
                decision.findings()
                        .get(Decision.Verdict.FAILED)
                        .contains("TEST_ERROR")
        );
    }

    @Test
    void assertionFailureBlocksEvenWithZeroExit() {

        var results = new Results(
                List.of(ID),
                List.of(),
                List.of(ID),
                List.of(),
                List.of()
        );

        var decision = new Decision();

        decision.outcomes(policy(), results, 0);

        assertEquals(
                Decision.Verdict.FAILED,
                decision.primary()
        );

        assertTrue(
                decision.findings()
                        .get(Decision.Verdict.FAILED)
                        .contains("TEST_FAILURE")
        );
    }

    @Test
    void skippedRequiredTestBlocks() {

        var results = new Results(
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(ID)
        );

        var decision = new Decision();

        decision.outcomes(policy(), results, 0);

        assertEquals(
                Decision.Verdict.INCOMPLETE,
                decision.primary()
        );
    }

    @Test
    void completePassingSuitePasses() {

        var results = new Results(
                List.of(ID),
                List.of(ID),
                List.of(),
                List.of(),
                List.of()
        );

        var decision = new Decision();

        decision.outcomes(policy(), results, 0);

        assertEquals(
                Decision.Verdict.PASS,
                decision.primary()
        );

        assertTrue(decision.findings().isEmpty());
    }

    @Test
    void nonzeroExitBlocksPassingReports() {

        var results = new Results(
                List.of(ID),
                List.of(ID),
                List.of(),
                List.of(),
                List.of()
        );

        var decision = new Decision();

        decision.outcomes(policy(), results, 1);

        assertEquals(
                Decision.Verdict.FAILED,
                decision.primary()
        );

        assertTrue(
                decision.findings()
                        .get(Decision.Verdict.FAILED)
                        .contains("RUNNER_FAILURE")
        );
    }
}
