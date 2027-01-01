package verigate;

import java.io.*;
import java.nio.file.*;
import java.time.format.DateTimeParseException;
import java.util.*;

import static verigate.Decision.Verdict.*;
import static verigate.IO.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

final class Engine {
    final Decision decision = new Decision();
    final Map<String,Object> output = new LinkedHashMap<>();
    private Handoff.Export exportedForHuman;
    private String testedForHuman;

    int execute(Path root, String operation, String argument, int limit) {
        output.put("version", 1);
        boolean importing = operation.equals("import");
        boolean exporting = operation.equals("export");
        output.put("operation", operation);
        for (String field : List.of("scope","target","tested","sequence","runId","results","runnerExit"))
            output.put(field, null);
        try {
            var git = new Git(root.toRealPath());
            var observation = git.observeFixture(initial -> {
                output.put("target", initial.state().head());
                if (!initial.state().clean()) decision.add(DIRTY_WORKTREE, "UNCLEAN_SOURCE");
            });
            var binding = observation.binding();
            var state = observation.state();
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
                        rememberExportForHuman(record, (String) output.get("tested"));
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
        if (json) {
            if ("verify".equals(output.get("operation")) || "gate".equals(output.get("operation")))
                return RecordJson.render(output);
            return Mapper.JSON.writeValueAsString(output);
        }
        var text = new StringJoiner(System.lineSeparator());
        for (var entry : output.entrySet()) {
            var value = entry.getValue();
            String label = humanLabel(entry.getKey());
            if (entry.getKey().equals("action")) {
                Object rawVerdict = output.getOrDefault("verdict", output.get("testVerdict"));
                if (rawVerdict instanceof Decision.Verdict verdict) value = actionFor(verdict);
            }
            if (value instanceof List<?> list) {
                text.add(label + " (" + list.size() + ")");
                for (var row : list) text.add("  " + Mapper.JSON.writeValueAsString(row));
            } else text.add(label + ": " + (value == null ? "-" : value));
            if ((entry.getKey().equals("verdict") || entry.getKey().equals("testVerdict"))
                    && value instanceof Decision.Verdict verdict)
                text.add("Meaning: " + explain(verdict));
            if (entry.getKey().equals("findings")) explainFindings(text, value);
            if (entry.getKey().equals("gate") && "ALLOW".equals(value))
                text.add("This allows the test gate only; it does not approve a release.");
        }
        if (exportedForHuman != null) renderHumanHandoff(text);
        return text.toString();
    }

    void rememberExportForHuman(Handoff.Export record, String testedSha) {
        exportedForHuman = record;
        testedForHuman = testedSha;
    }

    private void renderHumanHandoff(StringJoiner text) {
        var h = exportedForHuman;
        text.add("Requirement: " + h.requirementId() + " version " + h.requirementVersion());
        text.add("Suite: " + h.suiteId());
        text.add("Tested SHA (revision covered by the saved run): "
                + (testedForHuman == null ? "no matching local run" : testedForHuman));
        text.add("Run ID: " + (h.runId() == null ? "no matching local run" : h.runId()));
        text.add("Run sequence: " + (h.sequence() == null ? "-" : h.sequence()));
        text.add("Policy SHA: " + h.policySha256());
        explainFindings(text, h.findings());
        text.add("Manual review: " + h.manualReview().status()
                + " — the exact requirement, version, candidate SHA, run ID and policy SHA still need human review.");
        text.add("Release approval: NOT_GRANTED — this test handoff does not approve release.");
        if (h.testVerdict() == Decision.Verdict.PASS)
            text.add("Next action: Complete the human review for this exact handoff, then re-check its current status.");
        else
            text.add("Next action: " + actionFor(h.testVerdict()));
    }

    private static String humanLabel(String key) {
        return switch (key) {
            case "target" -> "Target SHA (revision being checked)";
            case "tested" -> "Tested SHA (revision covered by the saved run)";
            case "candidate" -> "Candidate SHA (revision being handed off)";
            case "runId" -> "Run ID";
            case "sequence" -> "Run sequence";
            case "findings" -> "Blocking reason codes";
            case "action" -> "Next action";
            case "gate" -> "Test gate";
            case "verdict" -> "Verdict";
            case "testVerdict" -> "Test verdict";
            case "manualReview" -> "Manual review status";
            case "releaseApproval" -> "Release approval";
            default -> key;
        };
    }

    private static String explain(Decision.Verdict verdict) {
        return switch (verdict) {
            case PASS -> "The declared tests passed for the target revision.";
            case UNAVAILABLE -> "Verification could not complete because a required local tool or store was unavailable.";
            case CONFLICTING_EVIDENCE -> "Local evidence records conflict, so the result cannot be trusted.";
            case INTEGRITY_FAILURE -> "Saved evidence bytes or hashes do not match the recorded evidence.";
            case INVALID_EVIDENCE -> "The supplied evidence or configuration is malformed or unsupported.";
            case DIRTY_WORKTREE -> "The source or runner was not clean and stable during verification.";
            case STALE -> "The saved test result does not cover the current revision or inputs.";
            case MISSING -> "No local completed test run covers this revision.";
            case FAILED -> "The test run completed with a failure or runner error.";
            case INCOMPLETE -> "The declared test run did not complete all required work.";
        };
    }

    private static String actionFor(Decision.Verdict verdict) {
        return switch (verdict) {
            case PASS -> "Complete the human review for this exact handoff, then re-check its current status.";
            case UNAVAILABLE -> "Check the local Git, toolchain and evidence-store access, then retry.";
            case CONFLICTING_EVIDENCE, INVALID_EVIDENCE, INTEGRITY_FAILURE ->
                    "Preserve the records and inspect the conflicting or invalid evidence before recapturing.";
            case DIRTY_WORKTREE -> "Restore a clean, stable checkout and run the declared suite again.";
            case FAILED -> "Inspect the local runner logs, correct the test or runner failure, and rerun the declared suite.";
            case STALE, MISSING, INCOMPLETE -> "Run the complete declared suite on this revision.";
        };
    }

    private static void explainFindings(StringJoiner text, Object value) {
        if (!(value instanceof Map<?,?> findings)) return;
        for (var entry : findings.entrySet()) {
            if (!(entry.getValue() instanceof Iterable<?> reasons)) continue;
            for (var item : reasons) {
                if (item instanceof String reason)
                    text.add("Why blocked: " + reason + " — " + explainReason(reason));
            }
        }
    }

    private static String explainReason(String reason) {
        if (reason.startsWith("MISSING_REQUIRED ")) return "a required test was not run.";
        if (reason.startsWith("SKIPPED_REQUIRED ")) return "a required test was skipped.";
        if (reason.startsWith("UNDECLARED ")) return "a test ran that is not in the declared suite.";
        return switch (reason) {
            case "OTHER_REVISION" -> "the saved run tested a different commit from the target.";
            case "START_WITHOUT_COMPLETION" -> "the run started but has no completion record.";
            case "NONZERO_EXIT" -> "the test runner exited with a nonzero status.";
            case "TEST_FAILURE" -> "one or more test assertions failed.";
            case "TEST_ERROR" -> "one or more tests ended with an error.";
            case "RUNNER_FAILURE" -> "the runner failed without a trusted test result.";
            case "NO_LOCAL_ATTEMPT" -> "there is no local run for this requirement and revision.";
            case "DRIFT_DURING_CAPTURE" -> "the source or runner changed during the observed capture.";
            case "INPUTS_CHANGED" -> "the declared test or build inputs differ from those in the saved run.";
            case "UNCLEAN_SOURCE", "CHECKOUT_CHANGED" -> "the source checkout was not clean and stable.";
            case "TOOLCHAIN" -> "a required local Java or Maven tool was unavailable.";
            default -> "see this technical reason code with the saved evidence.";
        };
    }
}
