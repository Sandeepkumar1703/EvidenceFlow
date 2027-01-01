
package verigate;

import java.nio.charset.StandardCharsets;
import java.util.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UploadSummaryTest {

    private static final String A = "Test#alpha";
    private static final String B = "Test#beta";
    private static final String C = "Test#gamma";
    private static final String D = "Test#delta";
    private static final String E = "Test#extra";

    private static final String REPO =
            "https://github.com/team/project";

    private static final String SHA =
            "1".repeat(40);

    private static final String XML =
            "<testsuite tests='1' failures='0' "
            + "errors='0' skipped='0'>"
            + "<testcase classname='Test' name='alpha'/>"
            + "</testsuite>";

    private static List<String> sorted(
            Collection<String> ids
    ) {

        return ids.stream().sorted().toList();
    }

    private static Results results(
            List<String> passed,
            List<String> failed,
            List<String> errors,
            List<String> skipped
    ) {

        var executed = new ArrayList<String>();

        executed.addAll(passed);
        executed.addAll(failed);
        executed.addAll(errors);

        return new Results(
                sorted(executed),
                sorted(passed),
                sorted(failed),
                sorted(errors),
                sorted(skipped)
        );
    }

    private static String b64(byte[] data) {

        return Base64.getEncoder()
                .encodeToString(data);
    }

    private static Upload.Result review(
            String target,
            String uploadedXml
    ) throws Exception {

        byte[] original =
                XML.getBytes(StandardCharsets.UTF_8);

        byte[] uploaded =
                uploadedXml.getBytes(
                        StandardCharsets.UTF_8
                );

        var artifact = new Reports.Artifact(
                "reports/TEST-A.xml",
                original.length,
                IO.sha(original)
        );

        var manifest = new Upload.Claim(
                1,
                REPO,
                "main",
                SHA,
                0,
                List.of(artifact)
        );

        var request = new Upload.Request(
                "project",
                REPO,
                "main",
                target,
                List.of(A),
                b64(IO.encode(manifest)),
                List.of(
                        new Upload.FilePart(
                                "TEST-A.xml",
                                b64(uploaded)
                        )
                )
        );

        return Upload.review(
                IO.encode(request)
        );
    }

    private static void assertUnavailable(
            UploadSummary summary,
            int required
    ) {

        assertNotNull(summary);

        assertEquals(required, summary.required());

        assertNull(summary.observed());
        assertNull(summary.executed());
        assertNull(summary.passed());
        assertNull(summary.failed());
        assertNull(summary.errors());
        assertNull(summary.skipped());
        assertNull(summary.missing());
        assertNull(summary.undeclared());
        assertNull(summary.requiredExecuted());
        assertNull(summary.requiredSkipped());
        assertNull(summary.coverageBasisPoints());
    }

    @Test
    void completePassingSuiteHasFullCoverage() {

        var summary = UploadSummary.from(
                List.of(A, B),
                results(
                        List.of(A, B),
                        List.of(),
                        List.of(),
                        List.of()
                )
        );

        assertEquals(2, summary.required());
        assertEquals(2, summary.observed());
        assertEquals(2, summary.executed());
        assertEquals(2, summary.passed());
        assertEquals(0, summary.failed());
        assertEquals(0, summary.errors());
        assertEquals(0, summary.skipped());
        assertEquals(0, summary.missing());
        assertEquals(0, summary.undeclared());
        assertEquals(2, summary.requiredExecuted());
        assertEquals(0, summary.requiredSkipped());

        assertEquals(
                10000,
                summary.coverageBasisPoints()
        );
    }

    @Test
    void failuresAndErrorsCountAsExecuted() {

        var summary = UploadSummary.from(
                List.of(A, B, C),
                results(
                        List.of(A),
                        List.of(B),
                        List.of(C),
                        List.of()
                )
        );

        assertEquals(3, summary.observed());
        assertEquals(3, summary.executed());
        assertEquals(1, summary.passed());
        assertEquals(1, summary.failed());
        assertEquals(1, summary.errors());
        assertEquals(0, summary.skipped());

        // Execution coverage is not the pass rate.
        assertEquals(
                10000,
                summary.coverageBasisPoints()
        );
    }

    @Test
    void missingAndSkippedAreDifferent() {

        var summary = UploadSummary.from(
                List.of(A, B, C),
                results(
                        List.of(A),
                        List.of(),
                        List.of(),
                        List.of(B)
                )
        );

        assertEquals(3, summary.required());
        assertEquals(2, summary.observed());
        assertEquals(1, summary.executed());
        assertEquals(1, summary.skipped());
        assertEquals(1, summary.missing());
        assertEquals(0, summary.undeclared());
        assertEquals(1, summary.requiredExecuted());
        assertEquals(1, summary.requiredSkipped());

        assertEquals(
                3333,
                summary.coverageBasisPoints()
        );
    }

    @Test
    void undeclaredTestsDoNotInflateCoverage() {

        var summary = UploadSummary.from(
                List.of(A, B, C, D),
                results(
                        List.of(A, E),
                        List.of(),
                        List.of(),
                        List.of(B)
                )
        );

        assertEquals(4, summary.required());
        assertEquals(3, summary.observed());
        assertEquals(2, summary.executed());
        assertEquals(2, summary.passed());
        assertEquals(1, summary.skipped());
        assertEquals(2, summary.missing());
        assertEquals(1, summary.undeclared());
        assertEquals(1, summary.requiredExecuted());
        assertEquals(1, summary.requiredSkipped());

        assertEquals(
                2500,
                summary.coverageBasisPoints()
        );
    }

    @Test
    void vynkLikeCoverageIsRoundedCorrectly() {

        var required = new ArrayList<String>();
        var passed = new ArrayList<String>();
        var skipped = new ArrayList<String>();

        for (int i = 1; i <= 47; i++) {

            String id = "Test#case" + i;

            required.add(id);

            if (i <= 2) {
                passed.add(id);
            } else {
                skipped.add(id);
            }
        }

        var summary = UploadSummary.from(
                required,
                results(
                        passed,
                        List.of(),
                        List.of(),
                        skipped
                )
        );

        assertEquals(47, summary.required());
        assertEquals(47, summary.observed());
        assertEquals(2, summary.executed());
        assertEquals(2, summary.passed());
        assertEquals(45, summary.skipped());
        assertEquals(0, summary.missing());
        assertEquals(0, summary.undeclared());
        assertEquals(2, summary.requiredExecuted());
        assertEquals(45, summary.requiredSkipped());

        assertEquals(
                426,
                summary.coverageBasisPoints()
        );
    }

    @Test
    void unavailableEvidenceUsesNullCounters()
            throws Exception {

        var summary = UploadSummary.unavailable(
                List.of(A, B)
        );

        assertUnavailable(summary, 2);

        String json = RecordJson.render(summary);

        assertTrue(
                json.contains("\"required\":2")
        );

        for (String field : List.of(
                "observed",
                "executed",
                "passed",
                "failed",
                "errors",
                "skipped",
                "missing",
                "undeclared",
                "requiredExecuted",
                "requiredSkipped",
                "coverageBasisPoints"
        )) {

            assertTrue(
                    json.contains(
                            "\"" + field + "\":null"
                    ),
                    "Expected null field: " + field
            );
        }
    }

    @Test
    void validUploadExposesCountersButBlocksRelease()
            throws Exception {

        var result = review(SHA, XML);

        assertEquals(
                "CONSISTENT",
                result.verdict()
        );

        assertEquals("BLOCK", result.gate());

        assertEquals(
                "UNAUTHENTICATED_UPLOAD",
                result.provenance()
        );

        var summary = result.summary();

        assertNotNull(summary);
        assertEquals(1, summary.required());
        assertEquals(1, summary.observed());
        assertEquals(1, summary.executed());
        assertEquals(1, summary.passed());
        assertEquals(0, summary.failed());
        assertEquals(0, summary.errors());
        assertEquals(0, summary.skipped());
        assertEquals(0, summary.missing());
        assertEquals(0, summary.undeclared());

        assertEquals(
                10000,
                summary.coverageBasisPoints()
        );

        String json = new String(
                IO.encode(result),
                StandardCharsets.UTF_8
        );

        assertTrue(json.contains("\"summary\""));

        assertTrue(
                json.contains("\"coverageBasisPoints\"")
        );
    }

    @Test
    void staleAndTamperedUploadsHideObservedCounts()
            throws Exception {

        var stale = review(
                "2".repeat(40),
                XML
        );

        assertEquals("STALE", stale.verdict());
        assertEquals("BLOCK", stale.gate());

        assertUnavailable(stale.summary(), 1);

        var tampered = review(
                SHA,
                XML + " "
        );

        assertEquals(
                "INTEGRITY_FAILURE",
                tampered.verdict()
        );

        assertEquals("BLOCK", tampered.gate());

        assertUnavailable(tampered.summary(), 1);
    }
}
