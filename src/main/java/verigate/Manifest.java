package verigate;

import com.networknt.schema.*;
import java.io.*;
import java.time.Instant;
import java.util.*;
import static verigate.IO.*;

record Manifest(int schemaVersion, UUID evidenceId, UUID repositoryId, int sequence,
                String commit, Snapshot before, Snapshot after, Execution execution,
                Policy suite, Results results, List<Reports.Artifact> artifacts,
                Configuration configuration, Provenance provenance) {
    static final String VERSION = "0.1.0";
    record Snapshot(String sourceHead, boolean sourceClean, String runnerHead, boolean runnerClean) {
        static Snapshot of(Git.State source, Git.State runner) {
            return new Snapshot(source.head(), source.clean(), runner.head(), runner.clean());
        }

        boolean stable(String target) {
            return sourceClean && runnerClean && target.equals(sourceHead) && target.equals(runnerHead);
        }
    }

    record Execution(List<String> argv, String startedAt, String endedAt, long elapsedMs,
                     int exitCode, String javaVersion, String mavenVersion) {}
    record Configuration(String policySha256, String buildSha256, String toolchainSha256) {}
    record Provenance(String source, String collectorVersion, List<String> limitations) {}

    private static JsonSchema definition;
    static synchronized JsonSchema schema() throws IOException {
        if (definition != null) return definition;
        var factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);
        try (var schema = Manifest.class.getResourceAsStream("/manifest.schema.json")) {
            if (schema == null) throw new IOException("Missing schema");
            var tree = Mapper.JSON.readTree(schema);
            definition = factory.getSchema(tree);
            return definition;
        }
    }

    static Manifest checked(byte[] bytes) throws IOException {
        // Ordered local manifests contain no optional alias. The round trip checks
        // canonical UUID text, and validateV1 checks UUID version and variant.
        var ordered = RecordJson.ordered(bytes, Manifest.class);
        var m = ordered.isPresent() ? validated(ordered.get()) : imported(bytes);
        require(m.provenance.source.equals("local-runner"));
        return m;
    }

    static Manifest imported(byte[] bytes) throws IOException {

        // Fast path for canonical manifests without optional aliases.
        var ordered = RecordJson.ordered(bytes, Manifest.class);

        if (ordered.isPresent()) {
            return validated(ordered.get());
        }

        // Preserve compatibility with reordered fields and optional aliases.
        var tree = decode(
                bytes,
                com.fasterxml.jackson.databind.JsonNode.class
        );

        require(tree.isObject()
                && tree.path("provenance").isObject());

        require(uuidText(tree.get("evidenceId"))
                && uuidText(tree.get("repositoryId")));

        var alias = tree.path("provenance").get("sessionAlias");

        if (alias != null) {
            require(alias.isTextual()
                    && alias.textValue().matches(
                            "[A-Za-z0-9][A-Za-z0-9_.-]{0,79}"
                    ));
        }

        ((com.fasterxml.jackson.databind.node.ObjectNode)
                tree.get("provenance")).remove("sessionAlias");

        return validated(decode(encode(tree), Manifest.class));
    }

    private static Manifest validated(Manifest m) {
        m.validateV1();
        var x = m.execution;
        require(!Instant.parse(x.endedAt).isBefore(Instant.parse(x.startedAt)));
        return m;
    }

    private void validateV1() {
        require(schemaVersion == 1 && sequence > 0 && uuid4(evidenceId) && uuid4(repositoryId));
        require(commit.matches("([0-9a-f]{40}|[0-9a-f]{64})"));
        validateSnapshot(before); validateSnapshot(after);
        require(execution.argv.equals(Policy.COMMAND));
        require(utc(execution.startedAt) && utc(execution.endedAt));
        require(execution.elapsedMs >= 0 && execution.elapsedMs <= 86_400_000L);
        require(text(execution.javaVersion) && text(execution.mavenVersion));
        validateResults(results);
        require(artifacts.size() <= 64 && artifacts.stream().allMatch(Objects::nonNull)
                && new HashSet<>(artifacts).size() == artifacts.size());
        for (var artifact : artifacts) {
            Reports.validatePath(artifact.path());
            require(artifact.bytes() >= 1 && artifact.bytes() <= 2 * MIB
                    && artifact.sha256().matches("[0-9a-f]{64}"));
        }
        require(configuration.policySha256().matches("[0-9a-f]{64}")
                && configuration.buildSha256().matches("[0-9a-f]{64}")
                && configuration.toolchainSha256().matches("[0-9a-f]{64}"));
        require(Set.of("local-runner", "external").contains(provenance.source())
                && provenance.collectorVersion().equals(VERSION)
                && !provenance.limitations().isEmpty() && provenance.limitations().size() <= 12
                && provenance.limitations().stream().allMatch(Manifest::text)
                && new HashSet<>(provenance.limitations()).size() == provenance.limitations().size());
    }

    private static void validateSnapshot(Snapshot snapshot) {
        require(snapshot.sourceHead().matches("([0-9a-f]{40}|[0-9a-f]{64})")
                && snapshot.runnerHead().matches("([0-9a-f]{40}|[0-9a-f]{64})"));
    }

    private static void validateResults(Results r) {
        var kinds = new HashMap<String,Boolean>();
        for (var group : List.of(r.executed(), r.passed(), r.failed(), r.errors(), r.skipped())) {
            require(group.size() <= 10_000);
            for (String id : group) Policy.validateCase(id, kinds);
        }
    }

    private static boolean uuid4(UUID id) { return id.version() == 4 && id.variant() == 2; }
    private static boolean uuidText(com.fasterxml.jackson.databind.JsonNode value) {
        return value != null && value.isTextual()
                && value.textValue().matches("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
    }
    private static boolean text(String value) { return value != null && !value.isEmpty() && value.length() <= 256; }
    private static boolean utc(String value) {
        if (!text(value) || !value.endsWith("Z")) return false;
        try { Instant.parse(value); return true; }
        catch (RuntimeException invalid) { return false; }
    }

    void match(Store.Start start) {
        require(evidenceId.equals(start.evidenceId()) && repositoryId.equals(start.repositoryId())
                && sequence == start.sequence() && commit.equals(start.commit())
                && suite.requirementId().equals(start.requirementId())
                && suite.suiteId().equals(start.suiteId())
                && configuration.policySha256.equals(start.policySha256())
                && !Instant.parse(execution.startedAt).isBefore(Instant.parse(start.time())));
    }
}
