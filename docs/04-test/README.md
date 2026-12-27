# Stage 04 · Test

**Status at Stage 04 closeout:** test execution closed with an unmet N6 acceptance criterion; Stage 05 had not started at that time. Human release review remained pending.

**Historical status note:** this is the Stage 04 closeout snapshot. Stage 05 later remeasured a different, reproducible candidate and found N4 was not consistently met (7/10, 8/10 and 7/10 batches); see the [current Stage 05 review](../05-review/README.md). Stage 04's 10/10 result below remains valid only for its recorded JAR and is not the current N4 disposition.

This report follows [the Stage 02 test plan](../02-plan/testing.md). Tests ran offline on the Windows x64 project environment using the existing Temurin 21.0.13.1+2, Maven 3.10.3 distribution and local dependency cache. Stage 04 added a per-command `safe.directory=<resolved-root>` Git option after an isolated local clone was correctly rejected as owned by another Windows security principal. It trusts only the root passed to that `Git` instance and does not edit global Git configuration.

## Build and automated tests

| Command | Result |
|---|---|
| `mvnw.cmd -o package` after the ownership fix | Exit 0; 30 tests passed before Stage 04 matrix additions. |
| `mvnw.cmd -o -Dtest=TestMatrixTest test` | Initial run exit 1 (13 tests, two assertion failures and three errors from fixture assumptions). Corrected unborn-HEAD verdict, test-store placement, sorted result identities, skipped-case execution semantics and restart loading. Affected rerun exit 0, 13/13 passed. |
| `mvnw.cmd -o -Dtest=TestMatrixTest test` | This continuation first exited 1 on two `JsonNode.put` compile errors; corrected to `ObjectNode.put`; affected rerun passed 16/16. |
| `mvnw.cmd -o clean verify` | This continuation could not use `clean`: the process first selected unwritable `C:\.m2\repository` (exit 1); the project offline cache lacked the clean plugin (exit 1); and the read-only user profile cache lock failed (exit 1). No install or network fetch was attempted. |
| `mvnw.cmd -o verify` from an empty generated `target` directory | Exit 0; 50 tests, 0 failures, 0 errors, 0 skipped; packaged JAR and JaCoCo report generated. Two human-readable handoff regression tests are included. Shade emitted existing overlap/module warnings. This provided a clean-output build with the available offline cache after Maven's clean plugin was unavailable. |

Final packaged JAR SHA-256: `3824ACFA8F273764FDC9CD1DB054FBD0D0041BB47E4469E93838110F7EC87097`.

The final N4 timing batch was collected after the successful offline `verify` build from the exact packaged JAR identified below. The fixture and threshold match the approved Stage 02 method.

## Fresh E1–E5 experiment

The preserved parcel-demo was cloned locally with `--no-hardlinks` to a new ignored Stage 04 fixture. Its historical evidence was not modified. Each run used the current CLI, real offline Maven/JUnit, and the existing four-case suite.

| Step | Target SHA | Pre-run/current verdict | Captured outcome | Gate/exit |
|---|---|---|---|---|
| E1 A | `7c6e434409c715cdb750315439130ad8642cd455` | Initialized | 4 passed, 0 failed/errors/skips | PASS / 0 |
| E2 B | `09cabb06aad7ebc04dea88a9c9dca3a528aa0d36` | Old A evidence → STALE | 4 passed, 0 failed/errors/skips | PASS / 0 |
| E3 B | `09cabb06aad7ebc04dea88a9c9dca3a528aa0d36` | Fresh B run | 4 passed, 0 failed/errors/skips | PASS / 0 |
| E4 C | `65473c7a10a3880fba030d89b223ec67a744a9d2` | Old B evidence → STALE | Boundary failed; Maven exit 1; expected 500 and got 800 at 1,000 g | FAILED / 1 |
| E5 D | `eb32437b96087f350c153d8acbae716bf6194e85` | Old C failure → STALE | 4 passed, 0 failed/errors/skips | PASS / 0 |

B and D have the same Git tree hash but distinct commit SHAs. An independent PowerShell check matched all four START-to-END hashes, manifest hashes, manifest sequence and revision, XML byte lengths and XML SHA-256 values. It confirmed C's one failed `boundary` case and the expected/actual values. The final isolated fixture is clean at D.

The first clone harness stopped because PowerShell interpreted Git's ordinary checkout progress on stderr as a terminating exception. The first Java attempt split an unquoted `-Duser.home` value. Both harness issues were corrected without touching the preserved fixture. The app then exposed the actual dubious-ownership block; the narrowly scoped Git option fixed it. A test inspection command also initially collided with PowerShell's read-only `$HOME` variable; it was corrected before the successful digest recheck.

## Decision, import and handoff controls

- All seven operations ran on the isolated fixture: init, run, verify, gate, history, import and export. Help exited 0; invalid arguments, unsafe export destination and overwrite exited 2.
- Exact local replay returned `UNCHANGED`/0 and did not allocate another attempt. Export returned `ALLOW_TEST_GATE_ONLY`/0, with manual review `PENDING` and release approval `NOT_GRANTED`. A repeated destination returned exit 2.
- An external claim with no local capture returned `QUARANTINED`/1. A copied manifest with an altered report returned `REJECTED`, `INTEGRITY_FAILURE`/1. Verify and gate continued to select the local D attempt, not the imported claim.
- A deliberately preserved START with no END produced `INCOMPLETE`, `START_WITHOUT_COMPLETION`/1. A fresh D run then completed as sequence 6 and restored PASS/ALLOW/0. This exercises recorded interruption visibility and recovery, but does not simulate an OS-killed runner process.
- Ten separate verifier processes on D returned identical PASS, ALLOW, run ID, revision, results and findings (N2 10/10). A missing toolchain directory returned UNAVAILABLE/3; restoring the local toolchain returned PASS/0.
- Synthetic tests covered exact review tuple matching, changed revision/run/version/policy, rejection, blocked gates, export allowlisting and overwrite protection. No actual human release review was created.

## T01–T20 matrix

`Pass` means the listed planned oracle was exercised. `Partial` means one or more variants listed in the original test plan were not exercised and remains outstanding. `Pending` requires the named human activity.

| Test | Result | Evidence / outstanding variants |
|---|---|---|
| T01 | Pass | Unborn HEAD, missing attempt, wrong registration, full SHA and current revision. |
| T02 | Pass | Same-SHA branch and distinct SHA with same tree (B→D); stale and fresh E sequence. |
| T03 | Pass | Existing staged/unstaged/untracked checks plus new Engine tests reject each recorded source and runner head/cleanliness drift in both capture snapshots. No asynchronous mutation was injected during an actual Maven run; the plan documents that a change reverted between observations can escape. |
| T04 | Pass | Policy/POM fingerprint changes and a valid changed toolchain digest were exercised. |
| T05 | Pass | Changed, missing and extra sealed artifacts reject with integrity failure in isolated synthetic attempts. |
| T06 | Pass | Zero, missing required, extra/substituted identity, required skip, exact four-case suite and counter mismatch controls. |
| T07 | Pass | Optional absence, optional policy, required skip and optional failure boundaries. |
| T08 | Pass | Duplicate JSON key, unsupported version, invalid timestamp/UUID/source, missing fields and malformed claims reject. |
| T09 | Pass | Exact replay, quarantine/restart, sequence conflict, newest unfinished attempt and no fallback to the earlier pass. |
| T10 | Pass | Malformed, duplicate/root, unsupported child, oversize and inconsistent-count report controls. |
| T11 | Pass | Positive ordinary XML parse and a counting entity resolver both recorded zero resolver calls. A DOCTYPE with an external file entity was rejected before the resolver was invoked. |
| T12 | Pass | Existing parent, absolute, UNC, ADS and alias-like names reject. A Windows junction to an outside directory was rejected by `Reports.load` before its sentinel target was read. A concurrent link-swap race was not exercised. |
| T13 | Pass | Export allowlist, private XML sentinel exclusion, path scan and overwrite rejection passed. |
| T14 | Pass | Active lock contention, completed same-SHA pass then failure, start-only blocking, one-second subprocess timeout and fresh-run recovery passed. |
| T15 | Pass | Fixed offline invocation, missing tool, real assertion failure, actual nonzero exit and green-report/nonzero-runner classification. |
| T16 | Pass | Ten separate process decisions, deterministic precedence and fixed-input text/JSON parity passed. |
| T17 | Pass | Verify/gate parity, exact positive review tuple, missing/rejected/changed tuple blocks, and test PASS remains test-gate-only. |
| T18 | Pass | E1–E5 and the 100-case verification ran offline from the local cache; missing toolchain blocked with UNAVAILABLE. |
| T19 | Fail | Three fresh scenarios were presented individually. Checks 1 and 2 disclosed prior AI help without giving the facts; check 3 said “I don't understand this part.” No complete four-fact answer was received, and no reliable time was available. N6 is not met. |
| T20 | Pass | All seven operations, valid and invalid invocation, unsafe/overwrite output, unavailable toolchain, and observed exits. |

## X and N acceptance

| Requirement | Result | Evidence / limitation |
|---|---|---|
| X1 | Pass | Unborn/wrong registration and missing attempt block. |
| X2 | Pass | Staged, unstaged and untracked Git state controls block. |
| X3 | Pass | Engine tests reject each recorded source and runner head/cleanliness drift variant. Live concurrent mutation and change-then-revert race injection were not exercised. |
| X4 | Pass | Altered/missing report and changed inventory reject before trusting parsed results. |
| X5 | Pass | Zero, missing/extra, skip and exact case controls. |
| X6 | Pass | Local replay is unchanged; sequence conflict and external claim remain quarantined. |
| X7 | Pass | Stale prior evidence blocks; imported unbound claims cannot establish execution authority. |
| X8 | Pass | A newer same-SHA failure and a separate unfinished attempt both supersede older evidence; a later fresh run recovers. |
| X9 | Pass | Malformed/count mismatch reports reject; C is a genuine assertion failure with exit 1. |
| X10 | Pass | Policy/build fingerprint drift and valid toolchain-profile drift block the sealed attempt. |
| X11 | Pass | Same SHA across a branch, new SHA, and distinct B/D SHAs with identical tree. |
| X12 | Pass | Matching review tuple accepted by the helper; changed revision/run/version/policy and rejection do not match. No human approval was recorded. |
| N1 | Pass for exercised matrix | X1–X11 and their listed T variants are exercised, including fresh revision and integrity blocks. No tested negative case produced ALLOW; imported claims remained quarantined. |
| N2 | Pass | Ten separate CLI process evaluations were identical on the fixed D input. |
| N3 | Pass | Real CLI sequence ran offline with pre-provisioned local dependencies and no mandatory service. |
| N4 | **Pass on final human-rendering JAR** | Final exact-JAR run: 10/10 at or below 2,000 ms; 1,722.16 ms mean, 1,557.13–1,920.75 ms range, 93,204,480-byte peak sampled verifier working set. Earlier 7/10 and 6/10 batches and the non-measurement setup failure remain preserved. |
| N5 | Pass for stated acceptance | Isolated real CLI run placed a unique private sentinel in captured runner stdout and Surefire XML; `run --json`, `export --json`, and the export file contained none. Resolver denial, unsafe path/junction rejection, allowlisting and overwrite checks also pass. A concurrent reparse-point swap race remains untested. |
| N6 | **Fail** | 0/3 scenarios received a complete unaided four-fact answer. Checks 1 and 2 disclosed prior AI help; check 3 did not identify any requested facts. The interface cannot measure 60 seconds reliably, so timing is unverified. Verbatim replies are retained in [n6-responses.md](n6-responses.md). |
| N7 | Partial | Candidate links to requirement/version, SHA, run and policy and review tuple validation is tested. Actual manual review remains pending. |

### N4 approved measurements

The approved workload is a fixed 100-case Surefire XML of approximately 1 MiB. Each batch used one warm-up and ten serial full `verify --json` processes, a monotonic stopwatch, and 50 ms process working-set samples with `Refresh()` before each sample. Git child memory is excluded. Launch heap was `-Xmx256m`; the acceptance ceiling remains 2,000 ms per run and 512 MiB verifier memory.

| Candidate | Warm-up | Ten measured ms | Mean | Range | ≤2,000 ms | Peak sampled verifier working set |
|---|---:|---|---:|---:|---:|---:|
| Stage 03 measured baseline | 1,793.07 | 1,692.88; 1,706.75; 1,634.09; 1,731.32; 1,848.13; 1,714.11; 1,715.31; 1,798.92; 1,712.76; 1,681.80 | 1,723.61 | 1,634.09–1,848.13 | 10/10 | 96,477,184 bytes (92.0 MiB) |
| Stage 04 before optimization, 256 MiB launch | 2,231.85 | 1,762.58; 1,740.63; 2,126.13; 1,813.26; 1,779.95; 2,113.16; 1,963.93; 1,744.99; 2,101.75; 1,907.96 | 1,905.43 | 1,740.63–2,126.13 | 7/10 | 95,657,984 bytes (91.2 MiB) |
| Stage 04 prior final exact packaged JAR | 1,692.36 | 1,568.81; 1,561.74; 1,606.14; 1,607.39; 1,624.31; 1,589.93; 1,588.61; 1,574.71; 1,558.75; 1,607.71 | 1,588.81 | 1,558.75–1,624.31 | 10/10 | 89,477,120 bytes (85.3 MiB) |
| Final human-rendering exact packaged JAR (`3824ACFA…EC87097`) | 1,928.00 | 1,557.13; 1,704.99; 1,581.69; 1,798.35; 1,654.09; 1,787.45; 1,920.75; 1,641.22; 1,703.17; 1,872.76 | 1,722.16 | 1,557.13–1,920.75 | 10/10 | 93,204,480 bytes (88.9 MiB) |

All ten final runs returned PASS/ALLOW with exit 0. The final fixture XML was 1,010,830 bytes and contained 100 passing cases. The 7/10 Stage 04 failure and preceding 512 MiB batch (6/10) remain preserved; neither was discarded or replaced. An earlier correctly sampled profile attributed about 360 ms to runtime JSON Schema initialization and 609 ms to Git subprocesses in one slow run. The scoped change moved manifest acceptance to strict Jackson decoding, canonical round-trip validation and explicit v1 checks, removing per-process schema compilation/validation from the production path. Differential tests compare valid and malformed boundary records with the retained JSON Schema, including UUID casing, null artifacts/results, paths and digests. Git checks, revision binding and report hashing were retained. The initial final-candidate setup batch at `.evidenceflow/stage04-n4-human-render-final-20261227` contains eleven `UNAVAILABLE / MISSING_LOCAL_INPUT` outcomes because the fresh fixture had not yet been initialized; it is preserved and excluded from the benchmark. The corrected and fully initialized exact-JAR batch is retained at `.evidenceflow/stage04-n4-human-render-retry1-20261227`. A separate prior sampler attempt with a PowerShell `$HOME` name collision is also retained at `.evidenceflow/stage04-n4-manual-20261227` and is not counted as a performance sample.

The process sample excludes Git child working sets and OS-level peak reporting was not available. Warm-cache conditions, system load and the Stage 03 versus Stage 04 environment were not controlled sufficiently to attribute their difference solely to code. The final candidate meets both stated warm-run targets on the observed machine without changing the threshold. The approved test invocation required local write permission for the ignored fixture; default sandbox launches could not open the evidence lock and returned UNAVAILABLE, so the recorded batch ran with permission for this local test only.

### N6 usability feedback and scoped text improvement

The three fresh handoffs produced no complete unaided four-fact answer. The owner reported receiving AI help with EvidenceFlow and the terms; the final response said “I don't understand this part.” These responses are preserved verbatim in [n6-responses.md](n6-responses.md). They remain a failed usability result; the text update below does not change that result.

The approved CLI plan already specifies readable output by default and optional JSON. Clearer text therefore fits the approved scope. `Engine.render(false)` now spells out what the target and tested SHAs refer to, keeps the technical verdict and reason codes visible, adds plain-English explanations, and gives a more actionable next step. Export text identifies the exact requirement/version, tested and candidate revisions, run ID, policy digest, pending review and ungranted release state. `Engine.render(true)` and the `Handoff.Export` record were not changed; tests compare their serialized output before and after human rendering. No verdict, gate, revision-binding, integrity or security behavior changed.

An independent participant who has not received terminology help and a reliable timer are required for a meaningful N6 retest. Neither is available in this session, so the 60-second criterion remains unverified and N6 remains failed.

## Stage 04 disposition

Stage 04 test execution closed with N6 failed: none of the three fresh scenarios received a complete unaided answer, and reliable timing was unavailable. The human-readable renderer has clearer terms and actions, but no passing N6 result is claimed. N4 passed on the exact Stage 04 JAR listed above; Stage 05's later candidate measurements supersede that as the current N4 status. A concurrent reparse-point swap race remains untested and N7's human review remains pending. Stage 05 review is now complete and Stage 06 documentation is authorized. No release approval, publication, push, deployment, submission or upload occurred.
