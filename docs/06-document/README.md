# EvidenceFlow developer and reviewer guide

**Documentation stage:** 06 · **Application version:** `0.1.0` · **Current release state:** not approved for release.

EvidenceFlow is a local Java CLI that checks whether a declared Maven/JUnit suite has fresh, intact evidence for the exact current Git commit. It is for developers who need to inspect that relationship and reviewers who need to see what was actually tested. It does not decide whether the suite is adequate, sandbox untrusted code, authenticate a hostile local administrator, or approve a release.

## Product objective and workflow

The objective is to prevent an old green test report from being mistaken for evidence about a changed revision. The scope is one trusted local Git repository, one active requirement/suite declaration, one fixed Maven test profile and ordinary JUnit 5 cases. The user reviews the build before running it. A passing gate means only `ALLOW_TEST_GATE_ONLY`.

```text
reviewed clean commit + tracked suite declaration
                    │
                    ▼
       persist START before execution
                    │
                    ▼
run fixed offline Maven command in a detached worktree
                    │
                    ▼
persist process receipt, manifest, bounded reports and END
                    │
                    ▼
verify current revision, policy, hashes, case identities and outcomes
                    │
            ┌───────┴────────┐
            ▼                ▼
    PASS / test gate     blocking verdict
            │                │
            └───────┬────────┘
                    ▼
 export an allowlisted summary; human review stays separate
```

Architecture and component responsibilities are specified in [Stage 02 architecture](../02-plan/architecture.md), the six ADRs, and the [decision table](../02-plan/decisions.md). The runtime is one Java module: `Main` validates CLI arguments; `Engine` coordinates; `Git` observes repository identity and status; `Runner` captures a test process; `Manifest` and `Reports` validate evidence; `Store` retains ordered local events; `Imports` quarantines external claims; `Decision` applies verdict precedence; `Handoff` creates a redacted review record. There is no server, database, account, daemon or AI API.

## Installation and setup

### Supported environment and prerequisites

The verified project environment was Windows x64 with Temurin JDK `21.0.13.1+2`, Apache Maven `3.10.3`, Git, the committed Maven Wrapper and a populated local Maven cache. Java 21 and Git are required. The portable Maven distribution and project dependency cache are used by the documented setup. Other operating systems and architectures are not claimed as tested.

The project records publisher-verified archive checksums/signatures in [Stage 03 setup notes](../03-build/README.md) and the [toolchain decision](../02-plan/toolchain.md). Obtain tools only from the publisher links there and verify the archive before extraction. No system-wide install or permanent PATH change is required. Extract the verified archives to `.evidenceflow/tools` using the folder names required by `scripts/use-toolchain.cmd`.

In a dedicated **Windows Command Prompt** at the repository root, set process-local variables:

```bat
call scripts\use-toolchain.cmd
java -version
javac -version
mvn -version
git --version
```

The helper checks for the documented JDK and Maven paths and sets `JAVA_HOME`, `EF_MAVEN_HOME`, `MAVEN_USER_HOME` and PATH for that shell only. Open a fresh shell if those variables are stale. Never run an unreviewed Maven project: its tests and plugins execute as your user and are not sandboxed.

### Online bootstrap and offline build

The wrapper is pinned to Maven 3.10.3 and its distribution SHA-256 in `.mvn/wrapper/maven-wrapper.properties`. An online build may download the wrapper distribution and missing Maven dependencies. Use it only when the source and build configuration are reviewed and network access is permitted:

```bat
.\mvnw.cmd -B verify
```

After the cache is populated, the documented offline path is:

```bat
.\mvnw.cmd -o -B verify
.\mvnw.cmd -o -B package
```

`verify` executes the application tests and creates the shaded executable `target\ef.jar`. The observed offline verification passed 50 tests. Maven Shade emitted existing overlap/module warnings. A clean offline build was not always available because the Maven clean plugin was absent from cache; the Stage 05 record states the exact limitation. The wrapper hash pin protects the distribution archive, not arbitrary project code or mutable transitive cache contents.

### Quick start and repository registration

Use a dedicated reviewed fixture. The application can also verify its own committed suite in an isolated clean checkout. See [native matching](../07-ship/native-validation.md) for supported identities. The fixture must be a clean Git repository with a committed `pom.xml`, a tracked and valid `ef-suite.json`, required source/tests, and an ignored `.evidenceflow/` store. `ef init` does not generate or overwrite the suite declaration. The [parcel experiment](../03-build/experiment.md) documents a complete four-case fixture and its historical commits.

From that fixture, with the project shim available on PATH (or by calling `scripts\ef.cmd` from this checkout):

```bat
ef init --json
ef verify --json
ef run --json
ef verify --json
ef gate --json
ef history --limit 5 --json
```

The declaration must be committed before registration. Init binds a local UUID to the repository/build identity. A clean, new registration reports `INITIALIZED`; with no attempt, verification is `MISSING`. Run stores an attempt, and verify/gate independently recompute eligibility. The Stage 03/04 reports contain actual fixture runs; the short output shapes later in this guide are illustrative unless explicitly marked as observed.

## CLI reference

The checked-in shim is `scripts\ef.cmd`; it launches Java with a 256 MiB heap and `target\ef.jar`. `ef --help` is implemented and was executed successfully. Add `--json` to any supported operation for one versioned JSON object on stdout. Text output is for people; JSON fields and records are the machine contract. Keep stdout free of wrapper chatter when consuming JSON.

| Operation | Form | Effect |
|---|---|---|
| Initialize | `ef init [--json]` | Bind the current clean checkout and reviewed build fingerprint. Requires a valid committed declaration. Does not create a template. |
| Run | `ef run [--json]` | Persist START, execute the fixed declared profile in an isolated detached worktree, retain observations and evaluate the attempt. A failure is retained. |
| Verify | `ef verify [--json]` | Recompute current eligibility from local history and current inputs without executing tests. |
| Gate | `ef gate [--json]` | Same verification decision and exit class as verify. It is a test gate only. |
| History | `ef history [--limit N] [--json]` | List newest local attempts first; `N` is 1–100 and defaults to 20. Imported claims have no execution authority. |
| Import | `ef import DIR [--json]` | Validate a local evidence directory. Exact local replay is idempotent; unknown claims are quarantined and conflicts block. Import never runs tests. |
| Export | `ef export FILE [--json]` | Write a new allowlisted summary under `.evidenceflow\exports`. `FILE` is a simple JSON basename; an existing or unsafe destination is rejected. |

Exit codes: **0** success (PASS for run/verify/gate; successful operation or identical replay for init/history/import; successful export even if its test gate is blocked); **1** a gate block, rejected/conflicting import or blocked export; **2** invalid arguments or unsafe/existing export destination; **3** unavailable prerequisites or operational failure. Inspect structured `verdict`, `findings`, `action`, `status`, `gate` and `releaseApproval` fields; do not infer PASS from process exit alone.

## Evidence lifecycle, integrity and manifest

`ef-suite.json` is tracked and independently reread. It declares requirement ID/version, suite ID, sorted required/optional test IDs, optional policy and an allowed command profile. A run first allocates an ordered local START, then observes the clean source, creates a detached worktree at its full commit SHA, runs the fixed profile, captures bounded output and Surefire XML, and writes a manifest plus terminal record. If interrupted, START without a completion remains visible and blocks. A later fresh attempt can recover; it does not erase the interrupted record.

Verification selects the latest local attempt for the exact current SHA and scope. It checks registration, declaration/build/toolchain fingerprints, source observations, START/END linkage, raw manifest digest, report inventory, lengths and SHA-256, then parses the same bounded report bytes and derives outcomes again. Exact test IDs and counters must agree. A changed source revision, report or policy cannot be made current by renaming or importing it. Identical replay does not allocate a new local attempt.

The version 1 manifest is defined by [`manifest.schema.json`](../02-plan/manifest.schema.json); semantic checks and fingerprint construction are in [evidence format](../02-plan/evidence.md). The schema alone is not proof: local event linkage, raw-byte hashes, path rules, current checkout observations and recomputed outcomes are also required. Records are not signed; a privileged local operator controlling both records and files is outside the trust guarantee.

### Verdicts and troubleshooting

The precedence is fixed in the [decision table](../02-plan/decisions.md): `UNAVAILABLE`, `CONFLICTING_EVIDENCE`, `INTEGRITY_FAILURE`, `INVALID_EVIDENCE`, `DIRTY_WORKTREE`, `STALE`, `MISSING`, `FAILED`, `INCOMPLETE`, then `PASS`. A more serious finding can remain visible alongside the primary verdict.

| Result | Meaning | Next step |
|---|---|---|
| `UNAVAILABLE` | Git, toolchain, store, lock or secure parser observation unavailable. | Check the local toolchain, registration and store access; retry after restoring prerequisites. |
| `CONFLICTING_EVIDENCE` | Duplicate ID/sequence or contradictory local claim. | Preserve both copies and inspect; do not delete or select the favorable one. |
| `INTEGRITY_FAILURE` / `INVALID_EVIDENCE` | Sealed bytes changed or supplied data is malformed/unsafe. | Preserve the discrepancy and investigate before trusted recapture. |
| `DIRTY_WORKTREE` | Source or runner state was not clean/stable. | Review changes and commit or restore a stable clean checkout. |
| `STALE` / `MISSING` | Evidence is for another revision or no local attempt exists. | Run the complete declared suite on the current commit. |
| `FAILED` | Test assertion/error or completed runner failure. | Inspect local runner logs and fix the failure. |
| `INCOMPLETE` | No completed eligible run, including timeout or required case omission. | Inspect retained state; then run the full suite again. |
| `PASS` | Latest matching local evidence passed all declared checks. | Test-gate eligibility only. Obtain separate human review and release authorization. |

Raw logs and XML may contain source details, environment values or local paths. They stay under ignored `.evidenceflow`; do not paste or publish them. A cleanup note means inspect the retained worktree manually. Do not force-clean it or repair history by hand. Missing Maven cache is an availability problem, not an assertion failure.

## Imports, history, export and human review

`history` reports local attempts newest first. Older passes remain history, but a newer same-SHA failure or incomplete attempt blocks fallback. `import` validates but never executes. Exact replay of locally sealed evidence returns `UNCHANGED`; an external unbound claim is `QUARANTINED`; a changed report or conflicting identity is rejected/blocked. Quarantine is preserved and revalidated, not trusted as execution authority.

`export` contains only allowlisted requirement/version, candidate SHA, run, policy digest, verdict, declared IDs/results and a manual review record. A successful summary uses `ALLOW_TEST_GATE_ONLY`. `manualReview` starts `PENDING` and `releaseApproval` is `NOT_GRANTED`. The review helper accepts only an approval bound to the exact requirement/version, candidate SHA, run ID and policy digest. It is a validation predicate, not a human review. No current N7 human review exists.

**Verified behavior, not a release example:** Stage 04's isolated fixture exported PASS with `ALLOW_TEST_GATE_ONLY`, `manualReview: PENDING` and `releaseApproval: NOT_GRANTED`; a second write to the same name exited 2. Private sentinel checks found no sentinel in the export. The real reviewer must make any release decision separately.

## Reproducible examples and actual observations

The commands below are safe patterns for a local reviewed fixture. Unless a row says **observed**, command/output pairs are illustrative summaries, not claims that they ran during Stage 06. Use `--json` to inspect the exact current fields.

| Goal | Command/pattern | Verified interpretation |
|---|---|---|
| Initialize | `ef init --json` | New clean registration: `INITIALIZED`; observed as part of the actual Stage 03/04 fixture workflow. |
| Capture tests | `ef run --json` | One new local attempt, with actual process exit and report inventory. Stage 04 E1/E3/E5 each had 4 pass, 0 fail/error/skip. |
| PASS / ALLOW | `ef verify --json` then `ef gate --json` | **Observed E1:** PASS/ALLOW/0 on `7c6e434409c715cdb750315439130ad8642cd455`; verify and gate agree. |
| STALE | Switch a reviewed fixture to a different commit, then `ef gate --json` | **Observed E2 before fresh capture:** prior A evidence was STALE on B `09cabb06aad7ebc04dea88a9c9dca3a528aa0d36`; after capture E3 on B passed. |
| FAILED | `ef run --json`, then `ef gate --json` | **Observed E4:** commit `65473c7a10a3880fba030d89b223ec67a744a9d2` had 3 pass and one failed `boundary` test; Maven, run and gate exits were 1. At 1,000 g the assertion expected 500 and got 800. |
| INCOMPLETE | `ef verify --json` with a retained START and no END | **Observed isolated tests:** `INCOMPLETE / START_WITHOUT_COMPLETION`, exit 1. A controlled OS process kill also produced this state; a fresh later run recovered. |
| History | `ef history --limit 5 --json` | **Observed:** newest-first sequence and restart persistence; imported claims were not local execution records. |
| Identical import replay | `ef import .evidenceflow\incoming\same-local-attempt --json` | **Observed:** exact replay returned `UNCHANGED` / 0 and allocated no attempt. The directory is fixture-specific. |
| Conflict/quarantine | `ef import .evidenceflow\incoming\external-claim --json` | **Observed:** external unbound claim returned `QUARANTINED` / 1. A changed report was rejected with `INTEGRITY_FAILURE`; local selection was unchanged. Use isolated synthetic evidence only to reproduce conflict controls. |
| Conflicting identity regression | `.\mvnw.cmd -o "-Dtest=ImportsTest#sequenceCollisionIsQuarantinedAndBlocksTheLocalAttempt" test` | **Observed in the 92-test suite:** the isolated test creates a same-sequence import collision, stores it in quarantine, and confirms the local attempt is blocked. See [`ImportsTest`](../../src/test/java/verigate/ImportsTest.java). |
| Redacted export | `ef export review.json --json` | **Observed:** export PASS was `ALLOW_TEST_GATE_ONLY`; private sentinel absent; manual review pending and release not granted. Reusing `review.json` returned exit 2. |
| Human release state | Inspect export's `manualReview` and `releaseApproval` | **Observed:** `PENDING` and `NOT_GRANTED`. Do not change them to imply an actual N7 review. |

The complete A→B→C→D revision story, actual hashes and fixture recreation steps are in [the parcel experiment](../03-build/experiment.md), and regression evidence is in [Stage 04](../04-test/README.md). Each historical run is tied to its own commit. Do not reuse old hashes as current candidate results.

## Security, privacy and trust boundaries

The [threat model](../02-plan/threats.md) covers revision/evidence substitution, dirty worktrees, incomplete suites, malformed XML/JSON, external entities, path escape, secrets, dependency drift, replay/conflict and interrupted writes. The CLI uses fixed argument vectors, bounded output and report sizes, strict decoding, secure XML parser settings, path checks, raw-byte SHA-256 inventory and an export allowlist. It does not execute imports.

Trust still depends on a reviewed project, honest local OS/Git/JDK/Maven and local store. A detached worktree is not a sandbox. Offline Maven does not prevent arbitrary test code from reaching the network. Digests detect changes relative to retained records; they do not authenticate an administrator who can rewrite both. Pre/post snapshots can miss a mutation that is reverted between observations. Reparse-point checks can race with replacement. Do not run untrusted repositories with this CLI.

Keep `.evidenceflow`, reports, raw logs, private transcripts and machine-specific settings out of Git and external sharing. `.gitignore` prevents ordinary tracking but does not encrypt files. Public exports and Codex entries must be reviewed for paths, identifiers and sensitive text. The current repository stores sanitized Markdown evidence only; private native transcripts, if available in another environment, are not required to reconstruct or claimed here.

## Tests, requirements and performance

The test strategy is the [approved Stage 02 matrix](../02-plan/testing.md). Stage 04 reports 50 application tests passing and the exercised T01–T18/T20 variants, revision-bound E1–E5, X controls and N checks. T19/N6 failed. T03/T12 concurrent/change-then-revert race variants remain limited. The controlled process-kill test is not power-loss testing. See [Stage 04 traceability](../04-test/README.md) and [Stage 05 review](../05-review/README.md) for actual commands and corrections.

N4's approved method is one warm-up plus ten serial full `verify --json` process launches on a fixed 100-case, ~1 MiB report fixture; monotonic elapsed time; 50 ms refreshed process working-set sampling; `-Xmx256m`; all ten samples retained; every measured run at or below 2,000 ms; verifier working set below 512 MiB. Sampled memory excludes Git child working sets; OS-level peak reporting was unavailable. Warm-cache and host load affect results.

Historical results are not silently collapsed into one claim:

| Stage/artifact | Source revision and artifact identity | Latency evidence | Current interpretation |
|---|---|---|
| Earlier owner-reported JAR | JAR SHA-256 `F7730CB89DF572B51B267C5F33F3B6457AC4FA5AB8CB70A6C90295F50576D7C9`; source commit not recorded. | Mean 15,376.26 ms; range 7,388.60–30,426.18 ms; 0/10. | Historical comparison, not current candidate. |
| Stage 03 measured 100-case run | Exact JAR SHA-256 was not recorded in the N4 row; see [Stage 03 experiment](../03-build/experiment.md). | 1,723.61 ms mean; 1,634.09–1,848.13; 10/10; 96,477,184 B sampled. | Historical pass; artifact identity limitation retained. |
| Stage 04 intermediate batches | Exact JAR hashes/source commits were not recorded for the 6/10 and earlier 7/10 batches. | 6/10 and 7/10; the report preserves the full later 7/10 and 10/10 exact-JAR batches. | Failures retained; no inferred artifact identity. |
| Stage 04 prior final JAR | Source commit `f2a8b0a1fe1c00c83608a5cb5d21bbf8a8ebf618`; JAR SHA-256 `3824ACFA8F273764FDC9CD1DB054FBD0D0041BB47E4469E93838110F7EC87097`. | 1,722.16 ms mean; 1,557.13–1,920.75; 10/10; 93,204,480 B sampled. | Historical Stage 04 pass for that artifact; it did not carry forward. |
| Stage 05 candidate | Source was uncommitted at measurement; JAR SHA-256 `8E749C5E7EA9460BF4795BB0DD48474C9B1AE6C1FBD4E59E05001C747A685561`. | 1,874.84 ms mean; 1,650.40–2,272.83; 7/10; 91,922,432 B sampled. | N4 not met. |
| Stage 05 candidate | Source was uncommitted at measurement; JAR SHA-256 `455AFEA95570C0E2AB432FDA392079F850AADB8826FCB9DDA9C291A9C74B3293`. | 1,852.03 ms mean; 1,662.51–2,317.56; 8/10; 92,237,824 B sampled. | N4 not met; this artifact's build output was later found lifecycle-dependent. |
| Stage 05 final reproducible JAR | Source commit `91b0a9173bab56e4da47db8a6ddaf53657d05407`; JAR SHA-256 `BD26A3280C95614894CD8E7F65434E7BBA8AF5F5795DF6F323232D739251316B`. Stage 06's offline verify reproduced the same JAR hash. | 1,920.28 ms mean; 1,671.07–2,407.58; 7/10; 93,114,368 B sampled. | Current reviewed N4 result is unresolved. All 30 Stage 05 decisions passed, but threshold is every run. |

The four-case experiment's ten slow verification samples and the Stage 04 setup batch with 11 unavailable outcomes are retained in the historical reports; they are not the 100-case N4 workload. Stage 05 exact latency lists and limitations are in its review report. No sample is removed to make a pass. Dependency versions/wrapper are pinned, but current advisory review and complete offline transitive vulnerability scan are unavailable.

## Known limitations and release prerequisites

- **N4 unresolved:** final reviewed artifact is 7/10 under the unchanged two-second per-run limit. The Stage 04 10/10 result applies only to its distinct JAR.
- **N6/T19 failed:** no complete unaided human answer; reliable timing was unavailable. A valid retest needs an independent participant without prior terminology assistance and a reliable timer. The existing responses remain unchanged.
- **N7 pending:** no human release review has occurred. Test-gate PASS is not release approval.
- Race coverage for reverted changes and concurrent reparse-point swaps is limited or untested; the controlled process kill is not a power-loss test.
- Sampled verifier memory excludes Git children; OS peak reporting was unavailable. Dependency vulnerability review is incomplete.
- The supported test environment is Windows x64 only. Clean offline build may need the clean plugin in cache. Maven Shade warnings remain.

Before any release, resolve or explicitly disposition acceptance blockers through the authorized process, retest the exact candidate revision, obtain the required human reviews, validate dependencies, review privacy/security and obtain separate Ship authorization. This document is not a release decision.

## Contribution and maintenance

This is a solo local project. Keep changes within the approved CLI scope, update the relevant requirement traceability and evidence, run applicable offline regression checks, inspect `git diff --check`, status, ignored evidence paths and privacy before committing. Preserve failed measurements and historical evidence; distinguish tests actually run from proposed checks. Do not rewrite prior history. Optional web UI, database, Docker and hosted workflow remain deferred. See [AGENTS.md](../../AGENTS.md) and [Stage 02 delivery/definition of done](../02-plan/delivery.md).

## Evidence pack preparation

The eventual Codex Evidence Pack must remain at or below the official 10 MB maximum. Stage 06 only prepares a structure: curated, sanitized Markdown under `codex-evidence/`, linked to project-relative reports and commits. Raw session logs, transcripts, private attachments, `.evidenceflow` run artifacts, machine paths and credentials are excluded. A later Ship-stage operation must measure the exact candidate pack, inspect every included file, verify the current official submission rules and obtain explicit submission approval. No pack has been assembled or submitted here.

## Lifecycle closeout

| Stage | Evidence location | Status |
|---|---|---|
| 01 Understand | [Brief, research, acceptance and summary](../01-understand/summary.md) | Completed; initial assumptions and constraints retained. |
| 02 Plan | [Plan index and decisions](../02-plan/README.md) | Completed and approved planning baseline. |
| 03 Build | [Build traceability](../03-build/traceability.md) and [Codex records](../../codex-evidence/README.md) | B01–B09 closed; historical N4 result preserved. Manual ChatGPT-assisted recovery is separately attributed in the Stage 03 evidence entry. |
| 04 Test | [Test report](../04-test/README.md) and [original N6 responses](../04-test/n6-responses.md) | Execution closed; 50 tests passed; N6/T19 failed and current acceptance is not fully passed. |
| 05 Review | [Review report](../05-review/README.md) | Review completed; N4/N6 unresolved, N7 pending and limitations retained. |
| 06 Document | This guide and [documentation traceability](traceability.md) | Documentation completed. Native session transcript, reasoning effort and usage counters unavailable. |
| 07 Ship | [Local candidate and readiness assessment](../07-ship/README.md) | Local preparation completed; release authorization withheld; Stage 08 not authorized. |

The manual ChatGPT-assisted setup/recovery described in the Stage 03 evidence is not represented as Codex work. Later Codex test/review/documentation actions are attributed to their own dated records. No hidden reasoning, missing transcript, human timing, model setting or usage figure is reconstructed.
