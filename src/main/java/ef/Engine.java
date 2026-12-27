package ef;

import java.io.*;
import java.nio.file.*;
import java.time.format.DateTimeParseException;
import java.util.*;

import static ef.Decision.Verdict.*;
import static ef.IO.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

final class Engine {
    final Decision decision = new Decision();
    final Map<String,Object> output = new LinkedHashMap<>();

    int execute(Path root, String operation, String argument, int limit) {
        output.put("version", 1);
        boolean importing = operation.equals("import");
        boolean exporting = operation.equals("export");
        output.put("operation", operation);
        for (String field : List.of("scope","target","tested","sequence","runId","results","runnerExit"))
            output.put(field, null);
        try {
            var git = new Git(root.toRealPath());
            var observation = git.observe();
            var binding = observation.binding();
            var state = observation.state();
            output.put("target", state.head());
            if (!state.clean()) decision.add(DIRTY_WORKTREE, "UNCLEAN_SOURCE");
            git.checkFixture();
            var inputs = Policy.inputs(root);
            output.put("scope", inputs.suite());
            boolean init = operation.equals("init");
            if (init && state.clean() && Files.notExists(root.resolve(".evidenceflow/registration.json"), NOFOLLOW_LINKS)
                    && Files.exists(root.resolve(".evidenceflow"), NOFOLLOW_LINKS)) {
                try (var entries = Files.list(safe(root.resolve(".evidenceflow")))) {
                    require(entries.findAny().isEmpty());
                }
            }
            if (!init || state.clean()) try (var store = new Store(root.resolve(".evidenceflow"), binding,
                    inputs.buildSha256(), init)) {
                long loadStart = Profile.start();
                store.load(decision);
                Profile.stop("history", loadStart);
                output.put("repositoryId", store.registration.id());
                if (importing) {
                    var status = Imports.accept(store, root.resolve(argument), git, inputs, decision, output);
                    output.put("status", status);
                    output.put("findings", decision.findings());
                    if (status.equals("UNCHANGED")) return 0;
                    output.put("verdict", decision.primary());
                    return decision.primary() == UNAVAILABLE ? 3 : 1;
                }
                if (init && decision.findings().isEmpty()) {
                    output.put("status", "INITIALIZED");
                    return 0;
                }
                if (!init) {
                    Toolchain tools = null;
                    try { tools = Toolchain.discover(); }
                    catch (IOException ex) { decision.add(UNAVAILABLE, "TOOLCHAIN"); }
                    if (!store.registration.approvedBuild().equals(inputs.buildSha256()))
                        decision.add(STALE, "BUILD_CHANGED");
                    if (operation.equals("run") && decision.findings().isEmpty()) {
                        var a = store.begin(inputs, state.head());
                        Runner.capture(git, state, inputs, tools, a);
                    }
                    var a = store.select(inputs.suite(), state.head(), decision);
                    if (a != null) {
                        output.put("tested", a.start().commit());
                        output.put("sequence", a.start().sequence());
                        output.put("runId", a.start().evidenceId());
                        if (a.start().commit().equals(state.head())) {
                            store.conflicts(a, decision);
                            inspectSafely(a, inputs, tools);
                        }
                    }
                    if (!state.equals(git.state())) decision.add(DIRTY_WORKTREE, "CHECKOUT_CHANGED");
                    if (operation.equals("history")) {
                        var rows = History.read(store, inputs, a, state.head(), limit);
                        History.attach(output, rows, store, decision, limit);
                        output.put("status", "LISTED");
                        return 0;
                    }
                    if (exporting) {
                        var v = decision.primary();
                        UUID id = a == null ? null : a.start().evidenceId();
                        Integer seq = a == null ? null : a.start().sequence();
                        Results results = output.get("results") instanceof Results r ? r : null;
                        var record = Handoff.create(inputs, state.head(), id, seq, decision, results);
                        Path written = Handoff.write(store.home, argument, record);
                        output.clear();
                        output.put("version", 1);
                        output.put("operation", "export");
                        output.put("status", v == PASS ? "EXPORTED" : "EXPORTED_BLOCKED");
                        output.put("candidate", state.head());
                        output.put("testVerdict", v);
                        output.put("gate", v == PASS ? "ALLOW_TEST_GATE_ONLY" : "BLOCK");
                        output.put("export", written.getFileName().toString());
                        output.put("manualReview", "PENDING");
                        output.put("releaseApproval", "NOT_GRANTED");
                        return v == PASS ? 0 : v == UNAVAILABLE ? 3 : 1;
                    }
                }
            }
        } catch (Handoff.DestinationException ex) {
            output.put("status", "ERROR");
            output.put("error", "UNSAFE_OR_EXISTING_EXPORT");
            output.put("manualReview", "PENDING");
            output.put("releaseApproval", "NOT_GRANTED");
            return 2;
        } catch (NoSuchFileException ex) {
            if (importing) decision.add(INVALID_EVIDENCE, "MISSING_IMPORT_INPUT");
            else decision.add(UNAVAILABLE, "MISSING_LOCAL_INPUT");
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            decision.add(INVALID_EVIDENCE, "INVALID_RECORD_OR_POLICY");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            decision.add(INCOMPLETE, "INTERRUPTED");
        } catch (Exception ex) {
            decision.add(UNAVAILABLE, "REPOSITORY_STORE_OR_RUNNER");
        }
        var v = decision.primary();
        output.put("status", v == PASS ? "OK" : "BLOCKED");
        output.put("verdict", v);
        if (!importing && !operation.equals("history")) output.put("gate", v == PASS ? "ALLOW" : "BLOCK");
        output.put("findings", decision.findings());
        output.put("notes", decision.notes);
        output.put("action", switch (v) {
            case PASS -> "Test gate only. Review release separately.";
            case UNAVAILABLE -> "Check Git, toolchain, registration and store access.";
            case CONFLICTING_EVIDENCE, INVALID_EVIDENCE, INTEGRITY_FAILURE -> "Inspect and preserve records before recapture.";
            case DIRTY_WORKTREE -> "Restore a clean stable checkout.";
            case FAILED -> "Inspect local runner logs and fix failures.";
            case STALE, MISSING, INCOMPLETE -> "Run the complete declared suite on this revision.";
        });
        return v == PASS ? 0 : v == UNAVAILABLE ? 3 : 1;
    }

    private Manifest manifest;
    private boolean validated;

    void inspectSafely(Store.Attempt a, Policy.Inputs inputs, Toolchain tools) {
        try {
            inspect(a, inputs, tools);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            decision.add(INVALID_EVIDENCE, "INVALID_RECORD_OR_POLICY");
        } catch (IOException e) {
            decision.add(UNAVAILABLE, "RECORD_UNREADABLE");
        }
    }

    Manifest validatedManifest() { return validated ? manifest : null; }

    void inspect(Store.Attempt a, Policy.Inputs inputs, Toolchain tools) throws IOException {
        var end = a.end();
        if (end == null) {
            decision.add(INCOMPLETE, "START_WITHOUT_COMPLETION");
            return;
        }
        if (!a.start().evidenceId().equals(end.evidenceId())) {
            decision.add(CONFLICTING_EVIDENCE, "END_ID");
            return;
        }
        if (!sha(read(a.dir().resolve("start.json"), MIB)).equals(end.startSha256())) {
            decision.add(INTEGRITY_FAILURE, "START_CHANGED");
            return;
        }
        if (Files.exists(a.dir().resolve("cleanup.json"), NOFOLLOW_LINKS)) decision.notes.add("CLEANUP_PENDING");
        if (!end.diagnostic().isEmpty()) {
            require(end.manifestSha256().isEmpty());
            decision.add(Decision.Verdict.valueOf(end.diagnostic()), "CAPTURE_STOPPED");
            return;
        }
        Path file = a.dir().resolve("manifest.json");
        if (Files.notExists(file, NOFOLLOW_LINKS)) {
            decision.add(INTEGRITY_FAILURE, "MISSING_MANIFEST");
            return;
        }
        var bytes = read(file, MIB);
        if (!sha(bytes).equals(end.manifestSha256())) {
            decision.add(INTEGRITY_FAILURE, "MANIFEST_CHANGED");
            return;
        }
        var m = Manifest.checked(bytes);
        manifest = m;
        m.match(a.start());
        if (!m.before().stable(m.commit()) || !m.after().stable(m.commit()))
            decision.add(DIRTY_WORKTREE, "DRIFT_DURING_CAPTURE");
        var config = m.configuration();
        if (!inputs.suite().equals(m.suite()) || !inputs.policySha256().equals(config.policySha256())
                || !inputs.buildSha256().equals(config.buildSha256())
                || tools != null && !tools.digest().equals(config.toolchainSha256()))
            decision.add(STALE, "INPUTS_CHANGED");
        if (tools != null && tools.digest().equals(config.toolchainSha256())) {
            require(m.execution().javaVersion().equals(tools.javaVersion())
                    && m.execution().mavenVersion().equals(tools.mavenVersion()));
        }
        Path reports = a.dir().resolve("reports");
        if (Files.notExists(reports, NOFOLLOW_LINKS)) {
            decision.add(INTEGRITY_FAILURE, "REPORT_DIRECTORY_MISSING");
            return;
        }
        long readStart = Profile.start();
        var actual = Reports.load(reports,false);
        Profile.stop("readAndHash", readStart);
        if (!m.artifacts().equals(actual.artifacts())) {
            decision.add(INTEGRITY_FAILURE, "INVENTORY_OR_HASH_CHANGED");
            return;
        }
        long xmlStart = Profile.start();
        var parsed = Reports.parse(actual.bytes());
        Profile.stop("xml", xmlStart);
        require(parsed.equals(m.results()));
        var receipt = a.dir().resolve("process.json");
        if (Files.notExists(receipt, NOFOLLOW_LINKS)
                || !m.execution().equals(decode(read(receipt, MIB), Manifest.Execution.class))) {
            decision.add(INTEGRITY_FAILURE, "PROCESS_RECORD_MISMATCH");
            return;
        }
        validated = true;
        output.put("results", parsed);
        output.put("runnerExit", m.execution().exitCode());
        long ruleStart = Profile.start();
        decision.outcomes(m.suite(), parsed, m.execution().exitCode());
        Profile.stop("rules", ruleStart);
    }

    String render(boolean json) throws IOException {
        if (json) return JSON.writeValueAsString(output);
        var text = new StringJoiner(System.lineSeparator());
        for (var entry : output.entrySet()) {
            var value = entry.getValue();
            if (value instanceof List<?> list) {
                text.add(entry.getKey() + " (" + list.size() + ")");
                for (var row : list) text.add("  " + JSON.writeValueAsString(row));
            } else text.add(entry.getKey() + "  " + (value == null ? "-" : value));
        }
        return text.toString();
    }
}
