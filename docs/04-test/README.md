# Stage 04 · Test

**Status:** executed with recorded acceptance gaps. Stage 05 has not started. Human release review remains pending.

This report follows [the Stage 02 test plan](../02-plan/testing.md). Tests ran offline on the Windows x64 project environment using the existing Temurin 21.0.13.1+2, Maven 3.10.3 distribution and local dependency cache. Stage 04 added a per-command `safe.directory=<resolved-root>` Git option after an isolated local clone was correctly rejected as owned by another Windows security principal. It trusts only the root passed to that `Git` instance and does not edit global Git configuration.

## Build and automated tests

| Command | Result |
|---|---|
| `mvnw.cmd -o package` after the ownership fix | Exit 0; 30 tests passed before Stage 04 matrix additions. |
| `mvnw.cmd -o -Dtest=TestMatrixTest test` | Initial run exit 1 (13 tests, two assertion failures and three errors from fixture assumptions). Corrected unborn-HEAD verdict, test-store placement, sorted result identities, skipped-case execution semantics and restart loading. Affected rerun exit 0, 13/13 passed. |
| `mvnw.cmd -o clean verify` | Exit 0; 43 tests, 0 failures, 0 errors, 0 skipped; packaged JAR and JaCoCo report generated. Shade plugin emitted existing overlap/module warnings. |

The N4 current-candidate timing samples were collected before the final clean rebuild from the same production source. The final verification changed test source only; the verifier implementation and N4 measurement profile were unchanged.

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
| T03 | Partial | Staged, unstaged and untracked states plus snapshot stability were exercised. No runner/source mutation was injected between capture snapshots. |
| T04 | Partial | Independent policy/POM fingerprints and missing toolchain were exercised. A syntactically valid changed toolchain profile was not injected. |
| T05 | Partial | Changed/missing report, digest mismatch and extra inventory membership controls were exercised. A sealed local attempt was not modified in place; history remains untouched. |
| T06 | Pass | Zero, missing required, extra/substituted identity, required skip, exact four-case suite and counter mismatch controls. |
| T07 | Pass | Optional absence, optional policy, required skip and optional failure boundaries. |
| T08 | Partial | Duplicate JSON key and unsupported version plus malformed claim/identity controls. Full bad timestamp/source/field variants were not each run. |
| T09 | Pass | Exact replay, quarantine/restart, sequence conflict, newest unfinished attempt and no fallback to the earlier pass. |
| T10 | Pass | Malformed, duplicate/root, unsupported child, oversize and inconsistent-count report controls. |
| T11 | Partial | DOCTYPE/entity fixture was rejected. The test did not instrument a resolver access counter. |
| T12 | Partial | Parent, absolute, UNC, ADS and alias-like report names were rejected. Symlink/reparse-point race variants were not run. |
| T13 | Partial | Export allowlist, path scan and overwrite rejection passed. A private sentinel was not injected through both runner logs and diagnostics. |
| T14 | Partial | Active lock contention, start-only blocking and fresh-run recovery passed. Timeout/process-tree termination and a same-SHA completed success-then-failure were not exercised. |
| T15 | Pass | Fixed offline invocation, missing tool, real assertion failure, actual nonzero exit and green-report/nonzero-runner classification. |
| T16 | Partial | Ten separate process decisions and deterministic evaluator precedence passed. Text/JSON parity for every precedence combination was not run. |
| T17 | Pass | Verify/gate parity, exact positive review tuple, missing/rejected/changed tuple blocks, and test PASS remains test-gate-only. |
| T18 | Pass | E1–E5 and the 100-case verification ran offline from the local cache; missing toolchain blocked with UNAVAILABLE. |
| T19 | Pending | Timed N6 human identification of target/tested SHA, reason and action for stale, incomplete and failed handoffs has been requested from the owner. |
| T20 | Pass | All seven operations, valid and invalid invocation, unsafe/overwrite output, unavailable toolchain, and observed exits. |

## X and N acceptance

| Requirement | Result | Evidence / limitation |
|---|---|---|
| X1 | Pass | Unborn/wrong registration and missing attempt block. |
| X2 | Pass | Staged, unstaged and untracked Git state controls block. |
| X3 | Partial | Snapshot stability is unit checked; in-flight runner drift was not injected. |
| X4 | Pass | Altered/missing report and changed inventory reject before trusting parsed results. |
| X5 | Pass | Zero, missing/extra, skip and exact case controls. |
| X6 | Pass | Local replay is unchanged; sequence conflict and external claim remain quarantined. |
| X7 | Pass | Stale prior evidence blocks; imported unbound claims cannot establish execution authority. |
| X8 | Partial | Newer unfinished attempt blocks and a later fresh run recovers. Same-SHA pass followed by a completed failing capture was not run. |
| X9 | Pass | Malformed/count mismatch reports reject; C is a genuine assertion failure with exit 1. |
| X10 | Partial | Policy/build fingerprint drift is unit checked; no valid altered policy was committed and captured on the same SHA. |
| X11 | Pass | Same SHA across a branch, new SHA, and distinct B/D SHAs with identical tree. |
| X12 | Pass | Matching review tuple accepted by the helper; changed revision/run/version/policy and rejection do not match. No human approval was recorded. |
| N1 | Partial | No false ALLOW was observed; the untrusted import was not selected. Some X/T variants remain unrun. |
| N2 | Pass | Ten separate CLI process evaluations were identical on the fixed D input. |
| N3 | Pass | Real CLI sequence ran offline with pre-provisioned local dependencies and no mandatory service. |
| N4 | **Fail** | See measurement below: latency exceeded 2,000 ms in 3 of 10 comparable 256 MiB verifier runs; sampled memory passed. |
| N5 | Partial | Secure parser, unsafe path, redacted export and overwrite controls passed. Full sentinel propagation and reparse-point race matrix remains. |
| N6 | Pending | Human timed handoff review requested; no Codex self-score substituted. |
| N7 | Partial | Candidate links to requirement/version, SHA, run and policy and review tuple validation is tested. Actual manual review remains pending. |

### N4 current-candidate rerun

The report input was the retained 100-case Surefire XML, 1,010,987 bytes. One warm-up preceded ten serial full `verify --json` processes using `java -Xmx256m -jar target/ef.jar`, a monotonic stopwatch and 50 ms sampled process working set. The process sampler called `Refresh()` before each sample; Git child memory is excluded.

| Warm-up | Ten measured milliseconds | Mean | Range | ≤2,000 ms | Peak sampled verifier working set |
|---:|---|---:|---:|---:|---:|
| 2,231.85 | 1,762.58; 1,740.63; 2,126.13; 1,813.26; 1,779.95; 2,113.16; 1,963.93; 1,744.99; 2,101.75; 1,907.96 | 1,905.43 | 1,740.63–2,126.13 | 7/10 | 95,657,984 bytes (91.2 MiB) |

All ten returned PASS/ALLOW and process exit 0. This misses the per-run latency acceptance target while meeting the measured memory target. A preceding 512 MiB launch-profile sample also missed latency (6/10 under 2,000 ms). An instrumented profile observed roughly 360 ms schema initialization and 609 ms across Git subprocess time in one slower sample. The Stage 03 N4 result remains recorded separately as its actual 10/10 pass; it does not replace this final-candidate Stage 04 failure. No acceptance threshold was changed.

## Stage 04 disposition

Stage 04 execution is recorded, but the complete test gate is **not passed**: N4 fails and the N6 human assessment is pending; several individual T/X variants are marked partial above. The Stage 03 closeout and its seven-commit history remain intact. No Stage 05, release approval, publication, push, deployment, submission or upload occurred.
