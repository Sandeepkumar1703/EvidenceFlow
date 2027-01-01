package verigate;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import static verigate.Decision.Verdict.*;
import static verigate.IO.*;
import static verigate.IO.Mapper.JSON;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

// Synthetic parser and local-store controls. These are not captured test runs.
class EvidenceTest {
    private static final String XML = """
        <testsuite tests="1" failures="0" errors="0" skipped="0">
        <testcase classname="Fee" name="threshold"/>
        </testsuite>""";

    @TempDir Path dir;

    @Test void parseStrictly() throws Exception {
        byte[] xml = XML.getBytes(UTF_8);
        assertEquals(List.of("Fee#threshold"), Reports.parse(List.of(xml)).passed());
        assertThrows(IllegalArgumentException.class, () -> Reports.parse(List.of(xml,xml)));
        assertThrows(IllegalArgumentException.class, () -> Reports.parse(List.of(new byte[2*MIB+1])));
        for (var text : List.of(XML.replace("tests=\"1\"","tests=\"0\""),"<testsuite>",
                XML.replace("/>"," extra=\"\" ><error/><failure/></testcase>"),
                "<!DOCTYPE testsuite [<!ENTITY sentinel SYSTEM 'urn:test:deny'>]>" + XML,
                XML.replace("/>"," ><unknown/></testcase>"))) {
            assertThrows(IllegalArgumentException.class, () -> Reports.parse(List.of(text.getBytes(UTF_8))));
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"../TEST-A.xml","reports/../TEST-A.xml","/reports/TEST-A.xml",
            "reports/TEST-A.xml:stream","reports\\TEST-A.xml"})
    void rejectsUnsafePaths(String path) {
        assertThrows(IllegalArgumentException.class, () -> Reports.validatePath(path));
    }

    @Test void schemaAndInventory() throws Exception {
        var p = new Policy("r","1","suite",List.of("Fee#threshold"),List.of(),"none");
        var inputs = new Policy.Inputs(p,"1".repeat(64),"2".repeat(64));
        try (var store = new Store(dir.resolve("store"),"test","build",true)) {
            String commit = "0".repeat(40);
            var a = store.begin(inputs,commit);
            var incomplete = new Engine();
            incomplete.inspect(a, inputs, null);
            assertEquals(INCOMPLETE, incomplete.decision.primary());
            var reports = Files.createDirectory(a.dir().resolve("reports"));
            Path report = Files.writeString(reports.resolve("TEST-Fee.xml"), XML);
            var inventory = Reports.load(reports,false);
            var snapshot = new Manifest.Snapshot(commit,true,commit,true);
            assertFalse(snapshot.stable("2".repeat(40)));
            assertFalse(new Manifest.Snapshot(commit,true,commit,false).stable(commit));
            var now = Instant.now().toString();
            var m = new Manifest(1, a.start().evidenceId(), store.registration.id(), 1, commit,
                    snapshot, snapshot, new Manifest.Execution(Policy.COMMAND, now, now, 1, 0, "21","3"),
                    p, Reports.parse(inventory.bytes()), inventory.artifacts(),
                    new Manifest.Configuration(inputs.policySha256(), inputs.buildSha256(),"3".repeat(64)),
                    new Manifest.Provenance("local-runner",Manifest.VERSION,List.of("synthetic")));
            var data = encode(m);
            assertEquals(m, Manifest.checked(data));
            var tree = JSON.readTree(data);
            var schema = Manifest.schema();
            for (String key : List.of("commit","execution","before","artifacts","schemaVersion")) {
                var missing = (com.fasterxml.jackson.databind.node.ObjectNode) tree.deepCopy();
                missing.remove(key);
                assertFalse(schema.validate(missing).isEmpty());
            }
            assertThrows(IllegalArgumentException.class, () -> Manifest.checked("{}".getBytes(UTF_8)));
            assertThrows(IllegalArgumentException.class, () -> Manifest.checked(
                    new String(data,UTF_8).replace(commit,"deadbeef").getBytes(UTF_8)));
            publish(a.dir().resolve("manifest.json"), data);
            publish(a.dir().resolve("process.json"), encode(m.execution()));
            a.finish(sha(data), "");
            var current = new Engine();
            current.inspect(a, inputs, null);
            assertEquals(PASS,current.decision.primary());
            var changedPolicy = new Policy("r", "2", "suite", List.of("Fee#threshold"), List.of(), "none");
            var policyDrift = new Engine();
            policyDrift.inspect(a, new Policy.Inputs(changedPolicy, "4".repeat(64), inputs.buildSha256()), null);
            assertEquals(STALE, policyDrift.decision.primary());
            var toolchainDrift = new Engine();
            toolchainDrift.inspect(a, inputs, new Toolchain(dir.resolve("java"), dir.resolve("maven"),
                    dir.resolve("launcher"), dir.resolve("repo"), "21", "3", "4".repeat(64)));
            assertEquals(STALE, toolchainDrift.decision.primary());
            Files.writeString(a.dir().resolve("process.json"),
                    JSON.writeValueAsString(m.execution()).replace("\"exitCode\":0","\"exitCode\":1"));
            var mismatch = new Engine();
            mismatch.inspect(a, inputs, null);
            assertTrue(mismatch.decision.findings().get(INTEGRITY_FAILURE).contains("PROCESS_RECORD_MISMATCH"));
            Files.write(a.dir().resolve("process.json"), encode(m.execution()));
            Files.writeString(report, XML.replace("threshold","different"));
            var altered = new Engine();
            altered.inspect(a, inputs, null);
            assertEquals(INTEGRITY_FAILURE,altered.decision.primary());
            Files.writeString(report, XML);
            Files.writeString(reports.resolve("TEST-Extra.xml"), XML);
            var extra = new Engine();
            extra.inspect(a, inputs, null);
            assertEquals(INTEGRITY_FAILURE, extra.decision.primary());
            Files.delete(reports.resolve("TEST-Extra.xml"));
            Files.delete(report);
            var missing = new Engine();
            missing.inspect(a, inputs, null);
            assertEquals(INTEGRITY_FAILURE, missing.decision.primary());
        }
    }
}
