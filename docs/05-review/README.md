# Stage 05 · Review

**Status at Stage 05 closeout:** engineering review completed with open acceptance findings. Stage 06 had not started at that time. N6 remained failed and N7 human review remained pending. This review is not a release approval.

## Basis and scope

The approved Stage 02 delivery plan calls for review of critical paths, privacy, issue reproduction and retesting. This review uses the owner's 13-point Stage 05 checklist and the original architecture, decision table, threat model, CLI contract, test plan and AGENTS.md. The review did not expand the product scope or use external services.

## Findings

| ID | Severity | Finding | Disposition |
|---|---|---|---|
| R01 | High · open acceptance | The reviewed candidate does not meet N4's every-run 2,000 ms limit in any of three complete measured batches: 7/10, 8/10 and 7/10. All runs returned PASS/ALLOW, and sampled memory stayed below 512 MiB. No slow samples were discarded. | Keep N4 open for this candidate. Stage 04's earlier 10/10 result remains historical evidence for its distinct JAR. The diagnostic profile shows Git subprocess time as a material cost; system load and cache conditions were not controlled enough to justify a risky security-path optimization. |
| R02 | Moderate · fixed | A timed-out subprocess was forcibly terminated and classified INCOMPLETE, but bounded stdout and stderr already collected by drainers were discarded. | `ProcessRun` now returns a timed-out outcome with partial bounded logs and a null exit code. `Runner` persists the logs and records an INCOMPLETE terminal diagnostic without inventing a process exit. A focused regression and the full suite passed. |
| R03 | Moderate · documented residual | Source and runner cleanliness are observed before and after execution. A tracked mutation that is fully reverted between those snapshots is not observable from the current design. | This is explicitly identified as residual exposure in H05. A safe deterministic end-to-end injection needs a disposable fixture and a controlled lifecycle hook; no such hook exists. It is not claimed tested or closed. |
| R04 | Moderate · documented residual | Filesystem links are rejected when inspected, but a concurrent reparse-point swap between validation and file open is a check-then-use race. | A safe test can use only an isolated fixture and a benign outside sentinel, but a race without a deterministic barrier is nondeterministic and does not prove closure. It remains untested; stronger handle-based containment or a deterministic test seam is outside this review fix. |
| R05 | High · open acceptance | The fresh N6/T19 assessment received no complete unaided four-fact answer; timing was not measurable reliably. | Prior answers remain verbatim in `docs/04-test/n6-responses.md`. The text clarification does not alter the criteria or turn the result into a pass. A new assessment requires an independent participant without terminology help and a reliable timer. |
| R06 | Pending owner activity | N7's exact-tuple human release review has not occurred. `Handoff.reviewMatches` is a tested predicate, not an executed human review or release authorization. | Keep review and release approval pending. |
| R07 | Low · limitation | The dependency versions and Maven wrapper distribution are pinned, but this offline environment has no available dependency vulnerability scanner or verified transitive lock report. Current advisory status was not established. | No network scan or plugin fetch was attempted. Recheck dependency advisories when an approved offline source or explicit network review is available. |
| R08 | Moderate · fixed | Re-running `verify` and `package` on an already shaded `target/ef.jar` produced different archive hashes despite identical entry contents and timestamps; ZIP entry ordering differed. | Configured `maven-jar-plugin` `forceCreation` so the base JAR is rebuilt before shading. A new verify and two package runs now produce the same JAR SHA-256 `BD26A3280C95614894CD8E7F65434E7BBA8AF5F5795DF6F323232D739251316B`. |

No critical or high-severity code defect producing a false ALLOW was found in the reviewed implementation. R01 and R05 are acceptance blockers; R06 is deliberately pending human activity.

## Review evidence

### Correctness, binding and false-ALLOW controls

`Decision.primary()` follows the approved precedence and only returns PASS after a successful validation path marks a decision verified. Current verification selects the latest matching local START before comparing active inputs, checks completion linkage and exact manifest bytes, re-reads and hashes the report inventory, reparses the same bytes, compares process receipt and results, and blocks observed source drift. Imports remain quarantined and do not allocate or replace local attempts. Export contains an allowlisted record and labels a successful decision `ALLOW_TEST_GATE_ONLY`; its review starts `PENDING` and release approval is `NOT_GRANTED`.

Stage 04's negative matrix found no false ALLOW. The review also ran a forced termination on an isolated synthetic fixture: after the persisted START, the CLI and Maven child were force-stopped; there was no END; verify returned `INCOMPLETE / START_WITHOUT_COMPLETION` with exit 1; a fresh sequence 3 run returned PASS with runner exit 0. This was a controlled local process termination, not a power-loss test.

### Timeout correction and tests

Before the correction, `ProcessRun.execute` threw on timeout before returning captured stream bytes. The change preserves the existing timeout kill and incomplete classification, returns partial bounded streams and a null exit code, and writes the streams before the runner records INCOMPLETE. It does not serialize a fabricated process receipt. The test emits distinct markers to stdout and stderr, waits past the one-second limit, and verifies both markers, the timeout flag and the null exit.

| Command/check | Actual result |
|---|---|
| `mvnw.cmd -o -Dtest=PolicyTest test` | PowerShell exit 1: current-directory command was not resolved without `.` prefix. Corrected invocation below. |
| `.\mvnw.cmd -o -Dtest=PolicyTest test` | Exit 0; 3 tests passed, 0 failures/errors/skips. |
| `.\mvnw.cmd -o verify` after the fix | Exit 0; 50 tests passed, 0 failures/errors/skips. |
| `.\mvnw.cmd -o -q package`, repeated twice | All exit 0; `verify` and both package builds produced JAR SHA-256 `BD26A3280C95614894CD8E7F65434E7BBA8AF5F5795DF6F323232D739251316B`; full verify passed 50/50. |

Maven continues to report existing Shade overlaps and module metadata warnings. The offline cache could not supply `maven-clean-plugin`, so the Stage 05 full verification used the existing generated target tree; this is not a fresh dependency-resolution test.

### N4 results on Stage 05 candidates

All three batches used the same isolated 100-case fixture, its 1,010,830-byte Surefire XML, one warm-up, ten serial complete `verify --json` processes, `-Xmx256m`, a monotonic stopwatch and 50 ms refreshed process working-set sampling. Every measured process returned PASS/ALLOW with exit 0. Every measured run that exceeded two seconds remains included in its batch count.

| Candidate JAR SHA-256 | Warm-up ms | Ten measured ms | Mean | Range | At or under 2,000 ms | Peak sampled verifier working set |
|---|---:|---|---:|---:|---:|---:|
| `8E749C5E7EA9460BF4795BB0DD48474C9B1AE6C1FBD4E59E05001C747A685561` | 2,143.49 | 1,650.40; 1,720.31; 2,272.83; 1,700.42; 1,839.12; 2,119.10; 1,759.31; 2,002.33; 1,985.86; 1,698.76 | 1,874.84 | 1,650.40–2,272.83 | 7/10 | 91,922,432 bytes (87.7 MiB) |
| Final repeated-package JAR `455AFEA95570C0E2AB432FDA392079F850AADB8826FCB9DDA9C291A9C74B3293` | 2,025.19 | 1,679.34; 1,948.84; 2,109.82; 1,662.51; 1,758.73; 2,317.56; 1,676.35; 1,751.38; 1,852.82; 1,762.98 | 1,852.03 | 1,662.51–2,317.56 | 8/10 | 92,237,824 bytes (88.0 MiB) |
| Final reproducible JAR `BD26A3280C95614894CD8E7F65434E7BBA8AF5F5795DF6F323232D739251316B` | 2,083.91 | 1,691.19; 1,813.98; 2,407.58; 1,821.95; 1,952.95; 2,204.87; 1,671.07; 1,751.62; 2,055.13; 1,832.50 | 1,920.28 | 1,671.07–2,407.58 | 7/10 | 93,114,368 bytes (88.8 MiB) |

The earlier Stage 04 10/10 batch and all previous 6/10 and 7/10 batches remain recorded in `docs/04-test/README.md`; they are not replaced by these results. The final candidate is not represented as N4-compliant. One diagnostic profile on the first Stage 05 candidate measured 657.728 ms in Git subprocesses and 127.834 ms parsing XML in a 1,716 ms wall run. This is one diagnostic sample, not a controlled attribution. Memory samples exclude Git child working sets; OS-level peak reporting was unavailable.

### Architecture, privacy, build and evidence

- The single-module Java 21 CLI and pure decision ordering match the approved architecture. Import cannot establish execution authority. No code path turns a handoff into release approval.
- JSON remains versioned and machine-readable; text rendering is separate. Stage 04 regression tests compare JSON serialization and `Handoff.Export` serialization around rendering.
- Runner stdout/stderr, raw reports, manifests and ignored benchmark fixtures remain under `.evidenceflow/`. Public export is allowlisted. `git status` and ignore rules were inspected; no credentials or private raw logs were added to tracked files.
- Direct dependency versions, Maven plugin versions, wrapper version and Maven distribution SHA-256 are pinned in the POM and `.mvn/wrapper/maven-wrapper.properties`. The re-shading mismatch was corrected with `forceCreation`; verify and two package builds now match byte-for-byte. No external vulnerability scan was run.
- The Stage 02 plan contains no separate Stage 05 checklist file; this report follows its delivery-plan Review window and the owner's explicit checklist. No N6 response, timing, model setting, usage count or human release decision was invented.

## Disposition

Stage 05 engineering review is complete. N4 is not met by any of the three Stage 05 candidate batches, N6/T19 remains failed, and N7 release review remains pending. The documented transient-mutation and reparse-point races remain limitations. At Stage 05 closeout, Stage 06 awaited owner approval. This report does not establish release readiness.
