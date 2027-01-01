
package verigate;

import java.nio.charset.StandardCharsets;
import java.util.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UploadTest {

    private static final String REPO =
            "https://github.com/team/project";

    private static final String SHA =
            "1".repeat(40);

    private static final String XML =
            "<testsuite tests='1' failures='0' errors='0' skipped='0'>"
            + "<testcase classname='Test' name='works'>"
            + "</testcase></testsuite>";

    private static String b64(byte[] data) {

        return Base64.getEncoder().encodeToString(data);
    }

    private static byte[] bytes(String text) {

        return text.getBytes(StandardCharsets.UTF_8);
    }

    private Upload.Result check(
            String xml,
            String repo,
            String target,
            String... copies
    ) throws Exception {

        return checkRequired(
                xml,
                repo,
                target,
                List.of("Test#works"),
                0,
                copies
        );
    }

    private Upload.Result checkRequired(
            String xml,
            String repo,
            String target,
            List<String> required,
            int exit,
            String... copies
    ) throws Exception {

        byte[] content = bytes(xml);

        var artifact = new Reports.Artifact(
                "reports/TEST-A.xml",
                content.length,
                IO.sha(content)
        );

        var manifest = new Upload.Claim(
                1,
                REPO,
                "main",
                SHA,
                exit,
                List.of(artifact)
        );

        var files = Arrays.stream(copies)
                .map(s -> new Upload.FilePart(
                        "TEST-A.xml",
                        b64(bytes(s))
                ))
                .toList();

        return Upload.review(
                IO.encode(
                        new Upload.Request(
                                "project",
                                repo,
                                "main",
                                target,
                                required,
                                b64(IO.encode(manifest)),
                                files
                        )
                )
        );
    }

    private Upload.Result review(
            String xml,
            List<String> required
    ) throws Exception {

        return checkRequired(
                xml,
                REPO,
                SHA,
                required,
                0,
                xml
        );
    }

    private static String report(
            int tests,
            int failures,
            int errors,
            int skipped,
            String cases
    ) {

        return "<testsuite tests='" + tests
                + "' failures='" + failures
                + "' errors='" + errors
                + "' skipped='" + skipped
                + "'>"
                + cases
                + "</testsuite>";
    }

    private static String testcase(
            String name,
            String outcome
    ) {

        return "<testcase classname='Test' name='"
                + name
                + "'>"
                + outcome
                + "</testcase>";
    }

    private static void assertBlocked(
            Upload.Result result,
            String verdict
    ) {

        assertEquals(verdict, result.verdict());

        assertEquals("BLOCK", result.gate());

        assertEquals(
                "UNAUTHENTICATED_UPLOAD",
                result.provenance()
        );
    }

    // Existing regression tests.

    @Test
    void consistentIsNeverTrusted() throws Exception {

        var result = check(XML, REPO, SHA, XML);

        assertBlocked(result, "CONSISTENT");
        assertEquals(List.of("Test#works"), result.observed());
        assertNull(check(XML, REPO, "2".repeat(40), XML).observed());

        assertEquals(
                "STALE",
                check(
                        XML,
                        REPO,
                        "2".repeat(40),
                        XML
                ).verdict()
        );
    }

    @Test
    void inventoryConflicts() throws Exception {

        assertEquals(
                "INTEGRITY_FAILURE",
                check(XML, REPO, SHA).verdict()
        );

        assertEquals(
                "INTEGRITY_FAILURE",
                check(XML, REPO, SHA, XML + " ").verdict()
        );

        assertEquals(
                "INVALID_EVIDENCE",
                check(XML, REPO, SHA, XML, XML).verdict()
        );

        assertEquals(
                "CONFLICTING_EVIDENCE",
                check(
                        XML,
                        REPO,
                        SHA,
                        XML,
                        XML + " "
                ).verdict()
        );

        assertEquals(
                "CONFLICTING_EVIDENCE",
                check(
                        XML,
                        REPO + "2",
                        SHA,
                        XML
                ).verdict()
        );
    }

    @Test
    void incompleteOrFailed() throws Exception {

        String other = XML.replace("works", "other");

        String fail = XML
                .replace("failures='0'", "failures='1'")
                .replace(
                        "</testcase>",
                        "<failure/></testcase>"
                );

        String skip = XML
                .replace("skipped='0'", "skipped='1'")
                .replace(
                        "</testcase>",
                        "<skipped/></testcase>"
                );

        assertEquals(
                "INCOMPLETE",
                check(other, REPO, SHA, other).verdict()
        );

        assertEquals(
                "INCOMPLETE",
                check(skip, REPO, SHA, skip).verdict()
        );

        assertEquals(
                "FAILED",
                check(fail, REPO, SHA, fail).verdict()
        );
    }

    @Test
    void rejectUnsafe() {

        String bad =
                "<!DOCTYPE x SYSTEM 'file:///invalid'>"
                + XML;

        assertThrows(
                IllegalArgumentException.class,
                () -> check(bad, REPO, SHA, bad)
        );

        for (String url : List.of(
                "http://localhost",
                "https://github.com@localhost/a/b",
                REPO + "/..",
                REPO + "?x"
        )) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> check(XML, url, SHA, XML)
            );
        }

        assertThrows(
                IllegalArgumentException.class,
                () -> Upload.review(new byte[IO.MIB + 1])
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> Upload.review(bytes("{}"))
        );
    }

    // New upload compatibility regression tests.

    @Test
    void skippedIntAggregateIsIncomplete() throws Exception {

        String xml = report(
                2, 0, 0, 1,
                testcase("works", "")
                + testcase("quantity(int)", "<skipped/>")
        );

        var result = review(
                xml,
                List.of(
                        "Test#works",
                        "Test#quantity(int)"
                )
        );

        assertBlocked(result, "INCOMPLETE");

        assertTrue(
                result.findings()
                        .get(Decision.Verdict.INCOMPLETE)
                        .contains(
                                "SKIPPED_REQUIRED Test#quantity(int)"
                        )
        );
    }

    @Test
    void skippedStringAggregateIsIncomplete() throws Exception {

        String xml = report(
                1, 0, 0, 1,
                testcase("validate(String)", "<skipped/>")
        );

        var result = review(
                xml,
                List.of("Test#validate(String)")
        );

        assertBlocked(result, "INCOMPLETE");

        assertTrue(
                result.findings()
                        .get(Decision.Verdict.INCOMPLETE)
                        .contains(
                                "SKIPPED_REQUIRED Test#validate(String)"
                        )
        );
    }

    @Test
    void indexedIntInvocationsAreConsistent() throws Exception {

        String xml = report(
                2, 0, 0, 0,
                testcase("quantity(int)[1]", "")
                + testcase("quantity(int)[2]", "")
        );

        var result = review(
                xml,
                List.of(
                        "Test#quantity(int)[1]",
                        "Test#quantity(int)[2]"
                )
        );

        assertBlocked(result, "CONSISTENT");

        assertTrue(result.findings().isEmpty());
    }

    @Test
    void aggregateCannotClaimExecution() {

        for (String signature : List.of("int", "String")) {

            String name = "quantity(" + signature + ")";

            for (String outcome : List.of(
                    "",
                    "<failure/>",
                    "<error/>"
            )) {

                String xml = report(
                        1,
                        outcome.equals("<failure/>") ? 1 : 0,
                        outcome.equals("<error/>") ? 1 : 0,
                        0,
                        testcase(name, outcome)
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> review(
                                xml,
                                List.of("Test#" + name)
                        )
                );
            }
        }
    }

    @Test
    void mixedAggregateAndIndexedAreRejected() {

        String xml = report(
                2, 0, 0, 1,
                testcase("quantity(int)", "<skipped/>")
                + testcase("quantity(int)[1]", "")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> Reports.parseUpload(
                        List.of(bytes(xml))
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> review(
                        xml,
                        List.of(
                                "Test#quantity(int)",
                                "Test#quantity(int)[1]"
                        )
                )
        );
    }

    @Test
    void duplicateParameterizedIdentitiesAreRejected() {

        String xml = report(
                2, 0, 0, 0,
                testcase("quantity(int)[1]", "")
                + testcase("quantity(int)[1]", "")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> review(
                        xml,
                        List.of("Test#quantity(int)[1]")
                )
        );

        String single = report(
                1, 0, 0, 0,
                testcase("quantity(int)[1]", "")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> Reports.parseUpload(
                        List.of(
                                bytes(single),
                                bytes(single)
                        )
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> review(
                        single,
                        List.of(
                                "Test#quantity(int)[1]",
                                "Test#quantity(int)[1]"
                        )
                )
        );
    }

    @Test
    void unsupportedParameterTypesAreRejected() {

        for (String name : List.of(
                "quantity(double)[1]",
                "quantity(long)[1]",
                "quantity(Object)[1]",
                "quantity(int,String)[1]",
                "quantity(int)[0]",
                "quantity(int)[01]",
                "quantity(int)[10001]",
                "quantity(int)[a]"
        )) {

            String xml = report(
                    1, 0, 0, 0,
                    testcase(name, "")
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> Reports.parseUpload(
                            List.of(bytes(xml))
                    )
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> review(
                            xml,
                            List.of("Test#" + name)
                    )
            );
        }
    }

    @Test
    void nativeParserRemainsStrict() throws Exception {

        String indexedInt = report(
                1, 0, 0, 0,
                testcase("quantity(int)[1]", "")
        );

        String aggregateInt = report(
                1, 0, 0, 1,
                testcase("quantity(int)", "<skipped/>")
        );

        String aggregateString = report(
                1, 0, 0, 1,
                testcase("validate(String)", "<skipped/>")
        );

        for (String xml : List.of(
                indexedInt,
                aggregateInt,
                aggregateString
        )) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> Reports.parse(
                            List.of(bytes(xml))
                    )
            );
        }

        String supported = report(
                1, 0, 0, 0,
                testcase("validate(String)[1]", "")
        );

        var results = Reports.parse(
                List.of(bytes(supported))
        );

        assertEquals(
                List.of("Test#validate(String)[1]"),
                results.passed()
        );
    }

    @Test
    void testErrorWithZeroExitIsFailed() throws Exception {

        String xml = report(
                1, 0, 1, 0,
                testcase("quantity(int)[1]", "<error/>")
        );

        var result = review(
                xml,
                List.of("Test#quantity(int)[1]")
        );

        assertBlocked(result, "FAILED");

        assertTrue(
                result.findings()
                        .get(Decision.Verdict.FAILED)
                        .contains("TEST_ERROR")
        );
    }

    @Test
    void vynkLikeSkippedSuiteRemainsBlocked() throws Exception {

        var cases = new StringBuilder();

        var required = new ArrayList<String>();

        // Two passing test identities.
        for (int i = 1; i <= 2; i++) {

            String name = "passing" + i;

            cases.append(testcase(name, ""));

            required.add("Test#" + name);
        }

        // Forty-three skipped plain test identities.
        for (int i = 1; i <= 43; i++) {

            String name = "skipped" + i;

            cases.append(
                    testcase(name, "<skipped/>")
            );

            required.add("Test#" + name);
        }

        // Two skipped parameterized aggregate identities.
        for (String name : List.of(
                "invalidCartQuantity(int)",
                "unavailableOrExcessRollsBack(int)"
        )) {

            cases.append(
                    testcase(name, "<skipped/>")
            );

            required.add("Test#" + name);
        }

        String xml = report(
                47,
                0,
                0,
                45,
                cases.toString()
        );

        var result = review(xml, required);

        assertBlocked(result, "INCOMPLETE");

        assertEquals(47, result.required().size());

        var findings = result.findings()
                .get(Decision.Verdict.INCOMPLETE);

        assertEquals(45, findings.size());

        assertTrue(
                findings.stream().allMatch(
                        reason -> reason.startsWith(
                                "SKIPPED_REQUIRED "
                        )
                )
        );

        var observed = Reports.parseUpload(
                List.of(bytes(xml))
        );

        assertEquals(2, observed.passed().size());
        assertEquals(2, observed.executed().size());
        assertEquals(45, observed.skipped().size());
        assertTrue(observed.failed().isEmpty());
        assertTrue(observed.errors().isEmpty());
    }
}
