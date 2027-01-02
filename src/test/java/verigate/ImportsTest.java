package verigate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import static verigate.Decision.Verdict.*;
import static verigate.IO.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class ImportsTest {
    private static final String XML = "<testsuite tests=\"1\" failures=\"0\" errors=\"0\" skipped=\"0\"><testcase classname=\"Fee\" name=\"threshold\"/></testsuite>";
    @TempDir Path root;

    @Test void quarantineRestartChecksClaimManifestAndArtifacts() throws Exception {
        Path home = root.resolve("store");
        byte[] xml = XML.getBytes(UTF_8);
        var policy = new Policy("REQ-1", "1", "suite", List.of("Fee#threshold"), List.of(), "none");
        String commit = "a".repeat(40);
        UUID repo = UUID.randomUUID(), evidence = UUID.randomUUID();
        var results = Reports.parse(List.of(xml));
        var snapshot = new Manifest.Snapshot(commit, true, commit, true);
        String now = Instant.now().toString();
        var manifest = new Manifest(1, evidence, repo, 1, commit, snapshot, snapshot,
                new Manifest.Execution(Policy.COMMAND, now, now, 1, 0, "21", "3"), policy,
                results, List.of(new Reports.Artifact("reports/TEST-Fee.xml", xml.length, sha(xml))),
                new Manifest.Configuration("1".repeat(64), "2".repeat(64), "3".repeat(64)),
                new Manifest.Provenance("external", Manifest.VERSION, List.of("untrusted")));
        byte[] bytes = encode(manifest);
        var claim = new Imports.Claim(evidence, commit, 1, now, sha(bytes), List.of());
        byte[] claimBytes = encode(claim);
        Path dir = Files.createDirectories(home.resolve("quarantine").resolve(sha(claimBytes)));
        publish(dir.resolve("claim.json"), claimBytes);
        publish(dir.resolve("manifest.json"), bytes);
        Path reports = Files.createDirectory(dir.resolve("reports"));
        publish(reports.resolve("TEST-Fee.xml"), xml);
        assertEquals(List.of(claim), Imports.list(home));

        Files.writeString(reports.resolve("TEST-Fee.xml"), XML.replace("threshold", "altered"));
        assertThrows(IllegalArgumentException.class, () -> Imports.list(home));
        Files.write(reports.resolve("TEST-Fee.xml"), xml);
        Files.writeString(dir.resolve("manifest.json"), "{}");
        assertThrows(IllegalArgumentException.class, () -> Imports.list(home));
    }

    @Test void malformedClaimDirectoryCannotPassRestartLoad() throws Exception {
        Path home = root.resolve("store");
        Path q = Files.createDirectories(home.resolve("quarantine"));
        Path forged = Files.createDirectory(q.resolve("0".repeat(64)));
        Files.writeString(forged.resolve("claim.json"), "{}");
        assertThrows(IllegalArgumentException.class, () -> Imports.list(home));
    }

    @Test void externalReplayIsQuarantinedOnceAndRestartSafe() throws Exception {
        Git git = committedRepository();
        var policy = new Policy("REQ-1", "1", "suite", List.of("Fee#threshold"), List.of(), "none");
        var inputs = new Policy.Inputs(policy, "1".repeat(64), "2".repeat(64));
        Path home = root.resolve("store");
        Path source;
        try (var store = new Store(home, git.binding(), inputs.buildSha256(), true)) {
            source = incoming("external", store.registration.id(), UUID.randomUUID(), 1,
                    git.state().head(), policy, inputs);
            var d = new Decision();
            assertEquals("QUARANTINED", Imports.accept(store, source, git, inputs, d, new HashMap<>()));
            assertTrue(d.findings().containsKey(INVALID_EVIDENCE));
        }
        try (var store = new Store(home, git.binding(), inputs.buildSha256(), false)) {
            var loaded = new Decision();
            store.load(loaded);
            assertEquals(1, store.claims().size());
            var replay = new Decision();
            assertEquals("QUARANTINED", Imports.accept(store, source, git, inputs, replay, new HashMap<>()));
            assertTrue(replay.findings().containsKey(INVALID_EVIDENCE));
            assertEquals(1, store.claims().size());
        }
    }

    @Test void importRejectsUnknownIdentityRevisionAndChangedBytes() throws Exception {
        Git git = committedRepository();
        var policy = new Policy("REQ-1", "1", "suite", List.of("Fee#threshold"), List.of(), "none");
        var inputs = new Policy.Inputs(policy, "1".repeat(64), "2".repeat(64));
        Path home = root.resolve("store");
        try (var store = new Store(home, git.binding(), inputs.buildSha256(), true)) {
            var wrongRepo = incoming("external", UUID.randomUUID(), UUID.randomUUID(), 1,
                    git.state().head(), policy, inputs);
            // Re-encode a valid claim with a repository identity that is not locally registered.
            var other = new Manifest(1, UUID.randomUUID(), UUID.randomUUID(), 1, git.state().head(),
                    snapshot(git.state().head()), snapshot(git.state().head()), execution(), policy,
                    Reports.parse(List.of(XML.getBytes(UTF_8))), artifacts(), config(inputs),
                    new Manifest.Provenance("external", Manifest.VERSION, List.of("untrusted")));
            writeIncoming(wrongRepo, other);
            assertThrows(IllegalArgumentException.class, () -> Imports.accept(store, wrongRepo, git, inputs,
                    new Decision(), new HashMap<>()));

            Path unknown = incoming("external", store.registration.id(), UUID.randomUUID(), 2,
                    "f".repeat(40), policy, inputs);
            var unknownDecision = new Decision();
            assertEquals("REJECTED", Imports.accept(store, unknown, git, inputs, unknownDecision, new HashMap<>()));
            assertTrue(unknownDecision.findings().containsKey(INVALID_EVIDENCE));

            Path changed = incoming("external", store.registration.id(), UUID.randomUUID(), 3,
                    git.state().head(), policy, inputs);
            Files.writeString(changed.resolve("reports").resolve("TEST-Fee.xml"), XML.replace("threshold", "changed"));
            var altered = new Decision();
            assertEquals("REJECTED", Imports.accept(store, changed, git, inputs, altered, new HashMap<>()));
            assertTrue(altered.findings().containsKey(INTEGRITY_FAILURE));

            Path missing = incoming("external", store.registration.id(), UUID.randomUUID(), 4,
                    git.state().head(), policy, inputs);
            Files.delete(missing.resolve("reports").resolve("TEST-Fee.xml"));
            var absent = new Decision();
            assertEquals("REJECTED", Imports.accept(store, missing, git, inputs, absent, new HashMap<>()));
            assertTrue(absent.findings().containsKey(INTEGRITY_FAILURE));

            Path malformed = incoming("external", store.registration.id(), UUID.randomUUID(), 5,
                    git.state().head(), policy, inputs);
            Files.writeString(malformed.resolve("manifest.json"), "{}");
            assertThrows(IllegalArgumentException.class, () -> Imports.accept(store, malformed, git, inputs,
                    new Decision(), new HashMap<>()));
            assertTrue(store.claims().isEmpty());
        }
    }

    @Test void sequenceCollisionIsQuarantinedAndBlocksTheLocalAttempt() throws Exception {
        Git git = committedRepository();
        var policy = new Policy("REQ-1", "1", "suite", List.of("Fee#threshold"), List.of(), "none");
        var inputs = new Policy.Inputs(policy, "1".repeat(64), "2".repeat(64));
        Path home = root.resolve("store");
        UUID localId;
        try (var store = new Store(home, git.binding(), inputs.buildSha256(), true)) {
            var local = store.begin(inputs, git.state().head());
            localId = local.start().evidenceId();
            Path source = incoming("external", store.registration.id(), UUID.randomUUID(), 1,
                    git.state().head(), policy, inputs);
            var decision = new Decision();
            assertEquals("QUARANTINED", Imports.accept(store, source, git, inputs, decision, new HashMap<>()));
            assertTrue(decision.findings().containsKey(CONFLICTING_EVIDENCE));
        }
        try (var store = new Store(home, git.binding(), inputs.buildSha256(), false)) {
            var load = new Decision();
            store.load(load);
            var attempt = store.newestFirst().getFirst();
            assertEquals(localId, attempt.start().evidenceId());
            store.conflicts(attempt, load);
            assertTrue(load.findings().containsKey(CONFLICTING_EVIDENCE));
        }
    }

    @Test void identicalLocalReplayDoesNotDuplicateAttempt() throws Exception {
        Git git = committedRepository();
        var policy = new Policy("REQ-1", "1", "suite", List.of("Fee#threshold"), List.of(), "none");
        var inputs = new Policy.Inputs(policy, "1".repeat(64), "2".repeat(64));
        Path home = root.resolve("store");
        try (var store = new Store(home, git.binding(), inputs.buildSha256(), true)) {
            var local = store.begin(inputs, git.state().head());
            Thread.sleep(5);
            Path source = incoming("local-runner", store.registration.id(), local.start().evidenceId(),
                    local.start().sequence(), git.state().head(), policy, inputs);
            byte[] bytes = Files.readAllBytes(source.resolve("manifest.json"));
            Path reports = Files.createDirectory(local.dir().resolve("reports"));
            Files.copy(source.resolve("reports").resolve("TEST-Fee.xml"), reports.resolve("TEST-Fee.xml"));
            var m = Manifest.imported(bytes);
            publish(local.dir().resolve("process.json"), encode(m.execution()));
            publish(local.dir().resolve("manifest.json"), bytes);
            local.finish(sha(bytes), "");
            var decision = new Decision();
            assertEquals("UNCHANGED", Imports.accept(store, source, git, inputs, decision, new HashMap<>()));
            assertEquals(1, store.newestFirst().size());
            assertTrue(decision.findings().isEmpty());
        }
    }

    @Test void canonicalImportedManifestPreservesValidation()
                throws Exception {

            String commit = "a".repeat(40);

            var policy = new Policy(
                    "REQ-1",
                    "1",
                    "suite",
                    List.of("Fee#threshold"),
                    List.of(),
                    "none"
            );

            var inputs = new Policy.Inputs(
                    policy,
                    "1".repeat(64),
                    "2".repeat(64)
            );

            Path source = incoming(
                    "external",
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    1,
                    commit,
                    policy,
                    inputs
            );

            byte[] bytes = Files.readAllBytes(
                    source.resolve("manifest.json")
            );

            var expected = IO.mapped(bytes, Manifest.class);

            assertEquals(
                    expected,
                    RecordJson.ordered(
                            bytes, Manifest.class
                    ).orElseThrow()
            );

            assertEquals(expected, Manifest.imported(bytes));

            var tree = (com.fasterxml.jackson.databind.node.ObjectNode)
                    IO.Mapper.JSON.readTree(bytes);

            var provenance =
                    (com.fasterxml.jackson.databind.node.ObjectNode)
                            tree.get("provenance");

            provenance.put("sessionAlias", "valid-session");

            assertEquals(
                    expected,
                    Manifest.imported(encode(tree))
            );

            provenance.put("sessionAlias", "invalid/session");

            assertThrows(
                    IllegalArgumentException.class,
                    () -> Manifest.imported(encode(tree))
            );

            provenance.remove("sessionAlias");

            tree.put("sequence", 0);

            assertThrows(
                    IllegalArgumentException.class,
                    () -> Manifest.imported(encode(tree))
            );

            tree.put("sequence", 1);

            tree.put(
                    "evidenceId",
                    expected.evidenceId().toString()
                            .toUpperCase(Locale.ROOT)
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> Manifest.imported(encode(tree))
            );
        }

    private Git committedRepository() throws Exception {
        Path repo = root.resolve("repo-" + UUID.randomUUID());
        Files.createDirectory(repo);
        Git git = new Git(repo);
        git.git("init", "-b", "main");
        git.git("config", "user.name", "Test");
        git.git("config", "user.email", "test@localhost.invalid");
        Files.writeString(repo.resolve("tracked.txt"), "evidence test\n");
        git.git("add", "tracked.txt");
        git.git("commit", "-m", "fixture");
        return git;
    }

    private Path incoming(String source, UUID repoId, UUID evidenceId, int sequence, String commit,
                          Policy policy, Policy.Inputs inputs) throws Exception {
        Path dir = Files.createDirectory(root.resolve("incoming-" + UUID.randomUUID()));
        Path reports = Files.createDirectory(dir.resolve("reports"));
        Files.write(reports.resolve("TEST-Fee.xml"), XML.getBytes(UTF_8));
        var manifest = new Manifest(1, evidenceId, repoId, sequence, commit, snapshot(commit), snapshot(commit),
                execution(), policy, Reports.parse(List.of(XML.getBytes(UTF_8))), artifacts(), config(inputs),
                new Manifest.Provenance(source, Manifest.VERSION, List.of("untrusted")));
        writeIncoming(dir, manifest);
        return dir;
    }

    private void writeIncoming(Path dir, Manifest manifest) throws Exception {
        Files.write(dir.resolve("manifest.json"), encode(manifest));
        if (Files.notExists(dir.resolve("reports"))) Files.createDirectory(dir.resolve("reports"));
        Files.write(dir.resolve("reports").resolve("TEST-Fee.xml"), XML.getBytes(UTF_8));
    }

    private Manifest.Snapshot snapshot(String commit) { return new Manifest.Snapshot(commit, true, commit, true); }
    private Manifest.Execution execution() {
        Instant start = Instant.now().minusMillis(2);
        return new Manifest.Execution(Policy.COMMAND, start.toString(), start.plusMillis(1).toString(),
                1, 0, "21", "3");
    }
    private List<Reports.Artifact> artifacts() {
        byte[] bytes = XML.getBytes(UTF_8);
        return List.of(new Reports.Artifact("reports/TEST-Fee.xml", bytes.length, sha(bytes)));
    }
    private Manifest.Configuration config(Policy.Inputs inputs) {
        return new Manifest.Configuration(inputs.policySha256(), inputs.buildSha256(), "3".repeat(64));
    }
}
