package verigate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import static verigate.Decision.Verdict.*;
import static verigate.IO.*;
import static verigate.IO.Mapper.JSON;
import static org.junit.jupiter.api.Assertions.*;

// Targeted Stage 04 controls. These synthetic records are not product evidence.
class TestMatrixTest {
    @TempDir Path root;
    private static final String A = "Fee#threshold";
    private static final String B = "Fee#optional";
    private final Policy required = new Policy("REQ-1", "1", "suite", List.of(A), List.of(), "none");
    private final Policy.Inputs inputs = new Policy.Inputs(required, "1".repeat(64), "2".repeat(64));

    @Test void fixtureRechecksIndexAndCheckout() throws Exception {
        Git git = new Git(root);
        git.git("init", "-b", "main");
        Files.writeString(root.resolve(".gitignore"), ".evidenceflow/\n");
        Files.writeString(root.resolve("pom.xml"), "build");
        Files.writeString(root.resolve("ef-suite.json"), "{}");
        git.git("add", ".");
        git.git("-c", "user.name=Test", "-c", "user.email=test@localhost.invalid", "commit", "-m", "fixture");
        var initial = git.observeFixture(x -> {}).state();
        assertTrue(initial.clean());
        Files.writeString(root.resolve("extra"), "untracked");
        assertFalse(git.state().clean());
        Files.delete(root.resolve("extra"));
        for (String flag : List.of("assume-unchanged", "skip-worktree")) {
            git.git("update-index", "--" + flag, "pom.xml");
            assertThrows(IllegalArgumentException.class, () -> git.observeFixture(x -> {}));
            git.git("update-index", "--no-" + flag, "pom.xml");
        }
        assertEquals(initial, git.observeFixture(x -> {}).state());
        Files.writeString(root.resolve(".gitignore"), "");
        assertThrows(IOException.class, () -> git.observeFixture(x -> {}));
    }

    @Test void t01UnbornMissingAndWrongRepositoryBlock() throws Exception {
        Path repo = Files.createDirectory(root.resolve("unborn"));
        Git git = new Git(repo);
        git.git("init", "-b", "main");
        assertThrows(IllegalArgumentException.class, git::state);
        Files.writeString(repo.resolve("tracked.txt"), "first\n");
        git.git("add", "tracked.txt");
        git.git("-c", "user.name=Test", "-c", "user.email=test@localhost.invalid", "commit", "-m", "first");
        Path home = root.resolve("revision-store");
        try (var store = new Store(home, git.binding(), inputs.buildSha256(), true)) {
            var decision = new Decision();
            assertNull(store.select(required, git.state().head(), decision));
            assertEquals(MISSING, decision.primary());
        }
        assertThrows(IllegalArgumentException.class, () -> new Store(home, "wrong", inputs.buildSha256(), false));
    }

    @Test void t02SameShaBranchKeepsEvidenceAndNewShaIsStale() throws Exception {
        Path repo = committedRepo("revision");
        Git git = new Git(repo);
        String first = git.state().head();
        Path home = root.resolve("revision-store");
        try (var store = new Store(home, git.binding(), inputs.buildSha256(), true)) {
            var run = store.begin(inputs, first);
            run.finish("3".repeat(64), "FAILED");
            git.git("branch", "same-commit");
            assertEquals(first, git.state().head());
            assertTrue(git.state().clean());
            Files.writeString(repo.resolve("tracked.txt"), "second\n");
            git.git("add", "tracked.txt");
            git.git("-c", "user.name=Test", "-c", "user.email=test@localhost.invalid", "commit", "-m", "second");
            var stale = new Decision();
            assertSame(run, store.select(required, git.state().head(), stale));
            assertEquals(STALE, stale.primary());
        }
    }

    @Test void t03StableSnapshotsAcceptBothTreesAndRejectEverySourceOrRunnerDrift() {
        String target = "a".repeat(40), other = "b".repeat(40);
        var clean = new Manifest.Snapshot(target, true, target, true);
        assertTrue(clean.stable(target));
        assertFalse(new Manifest.Snapshot(other, true, target, true).stable(target));
        assertFalse(new Manifest.Snapshot(target, false, target, true).stable(target));
        assertFalse(new Manifest.Snapshot(target, true, other, true).stable(target));
        assertFalse(new Manifest.Snapshot(target, true, target, false).stable(target));
        assertFalse(clean.stable(other));
    }

    @Test void t03X3EngineBlocksRecordedSourceAndRunnerSnapshotDrift() throws Exception {
        String commit = "a".repeat(40), other = "b".repeat(40);
        var clean = new Manifest.Snapshot(commit, true, commit, true);
        var cases = List.of(
                new Manifest.Snapshot(other, true, commit, true),
                new Manifest.Snapshot(commit, false, commit, true),
                new Manifest.Snapshot(commit, true, other, true),
                new Manifest.Snapshot(commit, true, commit, false));
        assertEquals(PASS, inspectSnapshot("clean-snapshot", commit, clean, clean));
        for (int i = 0; i < cases.size(); i++) {
            var before = i < 2 ? cases.get(i) : clean;
            var after = i >= 2 ? cases.get(i) : clean;
            assertEquals(DIRTY_WORKTREE, inspectSnapshot("drift-snapshot-" + i, commit, before, after));
        }
    }

    @Test void t04PolicyAndBuildFingerprintsTrackIndependentInputs() throws Exception {
        Path repo = Files.createDirectory(root.resolve("inputs"));
        Files.writeString(repo.resolve("pom.xml"), "<project/>\n");
        Files.write(repo.resolve("ef-suite.json"), encode(new Policy.Declaration(required, Policy.COMMAND)));
        var before = Policy.inputs(repo);
        var changedPolicy = new Policy("REQ-1", "2", "suite", List.of(A), List.of(), "none");
        Files.write(repo.resolve("ef-suite.json"), encode(new Policy.Declaration(changedPolicy, Policy.COMMAND)));
        var policyChange = Policy.inputs(repo);
        assertNotEquals(before.policySha256(), policyChange.policySha256());
        assertEquals(before.buildSha256(), policyChange.buildSha256());
        Files.writeString(repo.resolve("pom.xml"), "<project><version>2</version></project>\n");
        assertNotEquals(policyChange.buildSha256(), Policy.inputs(repo).buildSha256());
    }

    @Test void t05InventoryChangesWhenArtifactBytesOrMembershipChange() throws Exception {
        Path reports = Files.createDirectory(root.resolve("reports"));
        Path file = Files.writeString(reports.resolve("TEST-Fee.xml"), xml("Fee", "threshold", ""));
        var original = Reports.load(reports, false);
        Files.writeString(file, xml("Fee", "threshold", " "));
        var changed = Reports.load(reports, false);
        assertNotEquals(original.artifacts(), changed.artifacts());
        Files.writeString(reports.resolve("TEST-Other.xml"), xml("Fee", "threshold", ""));
        assertEquals(2, Reports.load(reports, false).artifacts().size());
        Files.delete(file);
        assertEquals(1, Reports.load(reports, false).artifacts().size());
    }

    @Test void t06T07ExactCoverageAndOptionalBoundariesBlockIncorrectResults() {
        check(INCOMPLETE, required, results(List.of(), List.of(), List.of(), List.of(), List.of()), 0);
        check(INCOMPLETE, required, results(List.of(), List.of(), List.of(), List.of(), List.of(A)), 0);
        check(INCOMPLETE, required, results(List.of("Fee#extra", A), List.of("Fee#extra", A), List.of(), List.of(), List.of()), 0);
        var optional = new Policy("REQ-1", "1", "suite", List.of(A), List.of(B), "allow-absent-or-skipped");
        check(INCOMPLETE, optional, results(List.of(B), List.of(B), List.of(), List.of(), List.of()), 0);
        var absent = decision(optional, results(List.of(A), List.of(A), List.of(), List.of(), List.of()), 0);
        assertEquals(PASS, absent.primary());
        assertTrue(absent.notes.contains("ABSENT_OPTIONAL " + B));
        check(INCOMPLETE, optional, results(List.of(), List.of(), List.of(), List.of(), List.of(A)), 0);
        check(FAILED, optional, results(List.of(B, A), List.of(A), List.of(B), List.of(), List.of()), 1);
        assertThrows(IllegalArgumentException.class,
                () -> new Policy("REQ-1", "1", "suite", List.of(A), List.of(A), "allow-absent-or-skipped"));
    }

    @Test void t08StrictJsonRejectsDuplicateKeysAndUnsupportedManifestVersion() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> decode("{\"x\":1,\"x\":2}".getBytes(), Map.class));
        assertThrows(IllegalArgumentException.class, () -> Manifest.checked("{}".getBytes()));
        byte[] xml = xml("Fee", "threshold", "").getBytes();
        String now = Instant.now().toString(), commit = "a".repeat(40);
        var snapshot = new Manifest.Snapshot(commit, true, commit, true);
        UUID evidence = UUID.randomUUID();
        var manifest = new Manifest(1, evidence, UUID.randomUUID(), 1, commit, snapshot, snapshot,
                new Manifest.Execution(Policy.COMMAND, now, now, 0, 0, "21", "3"), required,
                Reports.parse(List.of(xml)), List.of(new Reports.Artifact("reports/TEST-Fee.xml", xml.length, sha(xml))),
                new Manifest.Configuration("1".repeat(64), "2".repeat(64), "3".repeat(64)),
                new Manifest.Provenance("local-runner", Manifest.VERSION, List.of("synthetic")));
        var validTree = JSON.readTree(encode(manifest));
        assertTrue(Manifest.schema().validate(validTree).isEmpty());
        assertEquals(manifest, RecordJson.ordered(encode(manifest), Manifest.class).orElseThrow());
        assertEquals(manifest, Manifest.checked(encode(manifest)));
        String v2 = new String(encode(manifest)).replace("\"schemaVersion\":1", "\"schemaVersion\":2");
        assertThrows(IllegalArgumentException.class, () -> Manifest.checked(v2.getBytes()));
        String invalidTime = new String(encode(manifest)).replace(now, "not-an-instant");
        assertThrows(IllegalArgumentException.class, () -> Manifest.checked(invalidTime.getBytes()));
        String invalidId = new String(encode(manifest)).replace(evidence.toString(), "not-a-uuid");
        assertThrows(IllegalArgumentException.class, () -> Manifest.checked(invalidId.getBytes()));
        String invalidSource = new String(encode(manifest)).replace("local-runner", "assistant-claim");
        assertThrows(IllegalArgumentException.class, () -> Manifest.checked(invalidSource.getBytes()));
        String withAlias = new String(encode(manifest)).replace("\"source\":\"local-runner\"",
                "\"source\":\"local-runner\",\"sessionAlias\":\"session-1\"");
        assertEquals(manifest, Manifest.checked(withAlias.getBytes()));
        String invalidAlias = withAlias.replace("session-1", "not an alias");
        assertThrows(IllegalArgumentException.class, () -> Manifest.checked(invalidAlias.getBytes()));
        assertThrows(IllegalArgumentException.class, () -> Manifest.checked("[]".getBytes()));
        assertThrows(IllegalArgumentException.class,
                () -> Manifest.checked(new String(encode(manifest)).replace("\"schemaVersion\":1",
                        "\"schemaVersion\":1,\"unexpected\":true").getBytes()));
        var invalidTrees = new ArrayList<com.fasterxml.jackson.databind.JsonNode>();
        var badSequence = (com.fasterxml.jackson.databind.node.ObjectNode) validTree.deepCopy();
        badSequence.put("sequence", 0); invalidTrees.add(badSequence);
        var uppercaseId = (com.fasterxml.jackson.databind.node.ObjectNode) validTree.deepCopy();
        uppercaseId.put("evidenceId", "ABCDEF01-2345-4ABC-8ABC-0123456789AB"); invalidTrees.add(uppercaseId);
        var badHead = (com.fasterxml.jackson.databind.node.ObjectNode) validTree.deepCopy();
        badHead.put("commit", "A".repeat(40)); invalidTrees.add(badHead);
        var badElapsed = validTree.deepCopy();
        ((com.fasterxml.jackson.databind.node.ObjectNode) badElapsed.get("execution")).put("elapsedMs", 86_400_001L);
        invalidTrees.add(badElapsed);
        var badResultId = validTree.deepCopy();
        ((com.fasterxml.jackson.databind.node.ArrayNode) badResultId.path("results").path("passed")).add("not-a-case");
        invalidTrees.add(badResultId);
        var nullResultId = validTree.deepCopy();
        ((com.fasterxml.jackson.databind.node.ArrayNode) nullResultId.path("results").path("passed")).addNull();
        invalidTrees.add(nullResultId);
        var badArtifact = validTree.deepCopy();
        ((com.fasterxml.jackson.databind.node.ObjectNode) ((com.fasterxml.jackson.databind.node.ArrayNode)
                badArtifact.get("artifacts")).addObject()).put("path", "../escape.xml").put("bytes", 1)
                .put("sha256", "4".repeat(64));
        invalidTrees.add(badArtifact);
        var nullArtifact = validTree.deepCopy();
        ((com.fasterxml.jackson.databind.node.ArrayNode) nullArtifact.get("artifacts")).addNull();
        invalidTrees.add(nullArtifact);
        var badDigest = validTree.deepCopy();
        ((com.fasterxml.jackson.databind.node.ObjectNode) badDigest.path("configuration")).put("policySha256", "x");
        invalidTrees.add(badDigest);
        for (var invalid : invalidTrees) {
            assertFalse(Manifest.schema().validate(invalid).isEmpty());
            assertThrows(IllegalArgumentException.class, () -> Manifest.checked(encode(invalid)));
        }
    }

    @Test void t09T14NewestFailureAndLockContentionSupersedePriorPass() throws Exception {
        Path home = root.resolve("store");
        Store.Attempt first;
        Store.Attempt latest;
        try (var store = new Store(home, "binding", inputs.buildSha256(), true)) {
            first = store.begin(inputs, "a".repeat(40));
            first.finish("3".repeat(64), "");
            latest = store.begin(inputs, "a".repeat(40));
            latest.finish("", "FAILED");
            assertThrows(Exception.class, () -> new Store(home, "binding", inputs.buildSha256(), false));
            var selected = store.select(required, "a".repeat(40), new Decision());
            assertEquals(latest.start().evidenceId(), selected.start().evidenceId());
        }
        try (var store = new Store(home, "binding", inputs.buildSha256(), false)) {
            store.load(new Decision());
            var selected = store.select(required, "a".repeat(40), new Decision());
            assertEquals(latest.start().evidenceId(), selected.start().evidenceId());
            var failed = new Engine();
            failed.inspect(selected, inputs, null);
            assertEquals(FAILED, failed.decision.primary());
            assertNotEquals(first.start().evidenceId(), selected.start().evidenceId());
        }
    }

    @Test void t10T11MalformedDuplicateAndEntityReportsAreRejected() throws Exception {
        String ok = xml("Fee", "threshold", "");
        for (String invalid : List.of("<testsuite>", ok.replace("tests=\"1\"", "tests=\"2\""),
                ok + ok, ok.replace("<testcase", "<testcase").replace("</testsuite>", "<unknown/></testsuite>"),
                "<!DOCTYPE testsuite [<!ENTITY x SYSTEM 'file:///private-sentinel'>]>" + ok)) {
            assertThrows(IllegalArgumentException.class, () -> Reports.parse(List.of(invalid.getBytes())));
        }
        int[] resolverCalls = {0};
        var resolver = (org.xml.sax.EntityResolver) (publicId, systemId) -> {
            resolverCalls[0]++;
            throw new org.xml.sax.SAXException("External access denied by test resolver");
        };
        assertEquals(List.of("Fee#threshold"), Reports.parse(List.of(ok.getBytes()), resolver).passed());
        assertEquals(0, resolverCalls[0]);
        String external = "<!DOCTYPE testsuite [<!ENTITY x SYSTEM 'file:///private-sentinel'>]>" + ok;
        assertThrows(IllegalArgumentException.class,
                () -> Reports.parse(List.of(external.getBytes()), resolver));
        assertEquals(0, resolverCalls[0]);
    }

    @Test void t12UnsafeReportNamesAreRejectedBeforeRead() {
        for (String path : List.of("../TEST-X.xml", "reports/../TEST-X.xml", "C:/TEST-X.xml",
                "\\\\server\\share\\TEST-X.xml", "reports/TEST-X.xml:secret", "reports/TEST-X.xml/")) {
            assertThrows(IllegalArgumentException.class, () -> Reports.validatePath(path));
        }
    }

    @Test void t12RejectsAWindowsJunctionBeforeReadingItsTarget() throws Exception {
        Path reports = Files.createDirectory(root.resolve("safe-reports"));
        Path outside = Files.createDirectory(root.resolve("outside"));
        Files.writeString(outside.resolve("sentinel.txt"), "do not read");
        Path junction = reports.resolve("TEST-Link.xml");
        if (java.io.File.separatorChar == '\\') {
            var create = new ProcessBuilder("cmd.exe", "/c", "mklink", "/J", junction.toString(), outside.toString())
                    .redirectErrorStream(true).start();
            String output = new String(create.getInputStream().readAllBytes());
            assertEquals(0, create.waitFor(), output);
        } else {
            Files.createSymbolicLink(junction, outside);
        }
        Exception rejection = assertThrows(Exception.class, () -> Reports.load(reports, false));
        assertTrue(rejection instanceof IOException || rejection instanceof IllegalArgumentException);
        assertEquals("do not read", Files.readString(outside.resolve("sentinel.txt")));
    }

    @Test void t13ExportIsAllowlistedAndOverwriteIsRefused() throws Exception {
        var pass = decision(required, results(List.of(A), List.of(A), List.of(), List.of(), List.of()), 0);
        var export = Handoff.create(inputs, "a".repeat(40), UUID.randomUUID(), 1, pass,
                results(List.of(A), List.of(A), List.of(), List.of(), List.of()));
        Path first = Handoff.write(root, "candidate.json", export);
        String json = Files.readString(first);
        assertTrue(json.contains("ALLOW_TEST_GATE_ONLY"));
        assertFalse(json.contains(root.toString()));
        assertThrows(IllegalArgumentException.class, () -> Handoff.write(root, "candidate.json", export));
    }

    @Test void t15NonzeroGreenReportIsRunnerFailureAndAssertionIsTestFailure() {
        var green = decision(required, results(List.of(A), List.of(A), List.of(), List.of(), List.of()), 1);
        assertEquals(FAILED, green.primary());
        assertTrue(green.findings().get(FAILED).contains("RUNNER_FAILURE"));
        var assertion = decision(required, results(List.of(A), List.of(), List.of(A), List.of(), List.of()), 1);
        assertTrue(assertion.findings().get(FAILED).contains("TEST_FAILURE"));
        assertFalse(assertion.findings().get(FAILED).contains("RUNNER_FAILURE"));
    }

    @Test void t16RepeatedEvaluationHasStableDecisionAndPrecedence() throws Exception {
        var observed = results(List.of(), List.of(), List.of(), List.of(), List.of(A));
        String first = null;
        for (int i = 0; i < 10; i++) {
            var d = decision(required, observed, 0);
            String encoded = JSON.writeValueAsString(Map.of("verdict", d.primary(), "findings", d.findings()));
            if (first == null) first = encoded;
            assertEquals(first, encoded);
        }
        var precedence = new Decision();
        precedence.add(INCOMPLETE, "later");
        precedence.add(INTEGRITY_FAILURE, "earlier");
        assertEquals(INTEGRITY_FAILURE, precedence.primary());
    }

    @Test void t17ReviewMustMatchTheExactExportTupleAndNeverApprovesRelease() {
        var pass = decision(required, results(List.of(A), List.of(A), List.of(), List.of(), List.of()), 0);
        UUID run = UUID.randomUUID();
        var export = Handoff.create(inputs, "a".repeat(40), run, 4, pass,
                results(List.of(A), List.of(A), List.of(), List.of(), List.of()));
        var review = new Handoff.Review("COMPLETE", "REQ-1", "1", "a".repeat(40), run,
                inputs.policySha256(), "APPROVE", "reviewer-1", null);
        assertTrue(Handoff.reviewMatches(export, review));
        assertFalse(Handoff.reviewMatches(export, new Handoff.Review("COMPLETE", "REQ-1", "1",
                "b".repeat(40), run, inputs.policySha256(), "APPROVE", "reviewer-1", null)));
        assertFalse(Handoff.reviewMatches(export, new Handoff.Review("COMPLETE", "REQ-1", "1",
                "a".repeat(40), run, inputs.policySha256(), "REJECT", "reviewer-1", null)));
    }

    private Path committedRepo(String name) throws Exception {
        Path repo = Files.createDirectory(root.resolve(name));
        Git git = new Git(repo);
        git.git("init", "-b", "main");
        Files.writeString(repo.resolve("tracked.txt"), "first\n");
        git.git("add", "tracked.txt");
        git.git("-c", "user.name=Test", "-c", "user.email=test@localhost.invalid", "commit", "-m", "first");
        return repo;
    }

    private static String xml(String cls, String method, String close) {
        return "<testsuite tests=\"1\" failures=\"0\" errors=\"0\" skipped=\"0\"><testcase classname=\""
                + cls + "\" name=\"" + method + "\"/>" + close + "</testsuite>";
    }

    private static Results results(List<String> executed, List<String> passed, List<String> failed,
                                   List<String> errors, List<String> skipped) {
        return new Results(executed, passed, failed, errors, skipped);
    }

    private static Decision decision(Policy policy, Results results, int exit) {
        var d = new Decision();
        d.outcomes(policy, results, exit);
        return d;
    }

    private static void check(Decision.Verdict verdict, Policy policy, Results results, int exit) {
        assertEquals(verdict, decision(policy, results, exit).primary());
    }

    private Decision.Verdict inspectSnapshot(String name, String commit, Manifest.Snapshot before,
                                             Manifest.Snapshot after) throws Exception {
        Path home = root.resolve(name);
        byte[] xml = xml("Fee", "threshold", "").getBytes();
        try (var store = new Store(home, "binding-" + name, inputs.buildSha256(), true)) {
            var attempt = store.begin(inputs, commit);
            var reports = Files.createDirectory(attempt.dir().resolve("reports"));
            Path report = reports.resolve("TEST-Fee.xml");
            Files.write(report, xml);
            var manifest = new Manifest(1, attempt.start().evidenceId(), attempt.start().repositoryId(),
                    attempt.start().sequence(), commit, before, after,
                    new Manifest.Execution(Policy.COMMAND, Instant.now().toString(), Instant.now().toString(),
                            1, 0, "21", "3"), required, Reports.parse(List.of(xml)),
                    List.of(new Reports.Artifact("reports/TEST-Fee.xml", xml.length, sha(xml))),
                    new Manifest.Configuration(inputs.policySha256(), inputs.buildSha256(), "3".repeat(64)),
                    new Manifest.Provenance("local-runner", Manifest.VERSION, List.of("synthetic test")));
            byte[] manifestBytes = encode(manifest);
            publish(attempt.dir().resolve("process.json"), encode(manifest.execution()));
            publish(attempt.dir().resolve("manifest.json"), manifestBytes);
            attempt.finish(sha(manifestBytes), "");
            var engine = new Engine();
            engine.inspect(attempt, inputs, null);
            return engine.decision.primary();
        }
    }
}
