package ef;

import com.networknt.schema.*;
import java.io.*;
import java.time.Instant;
import java.util.*;
import static ef.IO.*;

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
            var tree = JSON.readTree(schema);
            definition = factory.getSchema(tree);
            return definition;
        }
    }

    static Manifest checked(byte[] bytes) throws IOException {
        var m = imported(bytes);
        require(m.provenance.source.equals("local-runner"));
        return m;
    }

    static Manifest imported(byte[] bytes) throws IOException {
        var tree = decode(bytes, com.fasterxml.jackson.databind.JsonNode.class);
        long begin = Profile.start();
        var schema = schema();
        Profile.stop("schemaInit", begin);
        begin = Profile.start();
        require(schema.validate(tree).isEmpty());
        Profile.stop("schemaValidation", begin);
        // Validate the optional alias, then discard it at the trust boundary.
        ((com.fasterxml.jackson.databind.node.ObjectNode) tree.get("provenance")).remove("sessionAlias");
        var m = decode(encode(tree), Manifest.class);
        var x = m.execution;
        require(!Instant.parse(x.endedAt).isBefore(Instant.parse(x.startedAt)));
        require(x.argv.equals(Policy.COMMAND));
        require(m.provenance.collectorVersion.equals(VERSION));
        for (var entry : m.artifacts) Reports.validatePath(entry.path());
        return m;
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
