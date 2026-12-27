# Stage 03 closeout and Stage 04 test baseline

This table reconciles the approved Stage 02 backlog with the Stage 01 acceptance criteria and Stage 02 test plan. `Verified` means observed in this workspace or rechecked from retained artifacts. Historical evidence is labeled as historical and is not represented as a fresh run of the final CLI. Stage 03 closeout accepts the implementation backlog B01–B09 and N4 measurement. Full T01–T20, X1–X12, and cross-cutting N1–N7 test acceptance belongs to Stage 04; this is not a claim that the MVP test gate has passed.

## B01–B09 closeout

| Backlog | Status | Evidence and limits |
|---|---|---|
| B01 · Toolchain and CLI | Verified | Temurin 21.0.13.1+2 and Maven 3.10.3 were used by the portable toolchain. `mvnw.cmd -o package` exited 0 and produced the executable JAR. All seven CLI operations were exercised on a synthetic fixture. Java's `user.home` needed a process-local override so Maven used the existing cache. |
| B02 · Init and policy | Verified | Fresh synthetic fixture initialized at its full commit SHA, with a clean tree and a 100-ID independent declaration. Existing policy validation tests remain green. |
| B03 · Attempts and storage | Verified | The fixture recorded two distinct ordered attempts on the same revision. Restarted history listed both in descending sequence; replay created no third attempt. Existing unfinished-start and changed-start tests passed. |
| B04 · Isolated execution | Verified | Two current-code Maven captures used detached worktrees and returned PASS with 100 passed, no failures/errors/skips and exit 0. A first failed worktree attempt was retained with its cleanup note. |
| B05 · Manifest and integrity | Verified for exercised cases | Current tests checked manifest schema, process receipt, report digest, missing/changed quarantined artifacts and malformed claims. Full malicious-input and filesystem-link matrix remains in Stage 04. |
| B06 · Decision and gate | Verified for exercised cases | `verify` and `gate` agreed on PASS/ALLOW for the current synthetic revision. Existing precedence and outcome tests passed. Stage 04 still must exercise the full combined-verdict matrix and false-ALLOW controls. |
| B07 · A–D experiment | Historical evidence revalidated | The preserved parcel fixture has the documented four commits and a clean D HEAD. All four retained START hashes, manifest hashes and XML hashes matched; each manifest matched its sequence and revision. A/B/D each record 4 pass/0 fail/0 error/0 skip and exit 0; C records 3 pass/1 fail/0 error/0 skip and exit 1. This checks retained evidence integrity; it does not rerun A–D through the final CLI. |
| B08 · History and import | Verified for exercised cases | Newest-first history, limit, restart, exact local replay, external quarantine/replay, repository mismatch, unknown revision, conflicting sequence, malformed claim and changed/missing artifact checks passed. Claims are revalidated on restart and never gain execution authority. |
| B09 · Export and handoff | Verified as a pending-review handoff | The allowlisted export contains requirement/version, candidate SHA, run, policy digest, expected/optional IDs and outcomes. The final export scan found no home path. It labels only test-gate eligibility. Exact tuple, changed tuple, reject, reviewer alias and overwrite cases passed. Manual review and release approval remain pending by design. |

## E1–E5 retained demonstration evidence

| Step | Retained observation | Recheck in this closeout |
|---|---|---|
| E1 · A | PASS on `7c6e434409c715cdb750315439130ad8642cd455` | Git history, clean fixture, START/manifest/XML digests and 4/4 outcome counts match. |
| E2 · B | Stale A evidence before B run | Git history contains a distinct B commit; the recorded attempt targets B and its hashes match. |
| E3 · B | PASS on `09cabb06aad7ebc04dea88a9c9dca3a528aa0d36` | START/manifest/XML digests and 4/4 outcome counts match. |
| E4 · C | Intended boundary regression | Git history contains C; retained report has one failed case, process exit 1, and matching START/manifest/XML digests. |
| E5 · D | Fresh recovery PASS on `eb32437b96087f350c153d8acbae716bf6194e85` | D is current fixture HEAD and clean; retained report has 4/4 outcomes and matching digests. |

These are verified historical captures, not fresh final-CLI recaptures. Their original JAR and logs remain untouched.

## N4 verification

The approved method uses a fixed 100-case, approximately 1 MiB report set, one warm-up, ten serial full verifier processes, a monotonic wall clock and 50 ms working-set samples.

| Warm-up | Ten measured runs | Average | Range | At most 2,000 ms | Peak sampled verifier working set |
|---:|---|---:|---:|---:|---:|
| 1,793.07 ms | 1,692.88; 1,706.75; 1,634.09; 1,731.32; 1,848.13; 1,714.11; 1,715.31; 1,798.92; 1,712.76; 1,681.80 ms; all PASS/0 | 1,723.61 ms | 1,634.09–1,848.13 ms | 10/10 | 96,477,184 bytes (92.0 MiB) |

The fixture's report was 1,010,992 bytes. Memory sampling covered the verifier process and excluded its Git children. The result is under 512 MiB on the warm-cache Windows x64 environment. The final Stage 04 candidate must be remeasured if source or JAR changes; no cold-start claim is made.

## Stage 04 test matrix status at Stage 03 close

Stage 03 implementation acceptance is closed. The following complete execution matrix is the approved Stage 04 scope; none of these IDs is claimed complete merely because an adjacent unit test exists.

| Test | Stage 04 coverage to execute |
|---|---|
| T01 | Unborn/wrong repo, full SHA, no matching attempt and missing behavior |
| T02 | Same-SHA branch, new SHA, rewritten same tree and stale selection |
| T03 | Staged, unstaged, untracked, capture drift and runner drift |
| T04 | Policy/build/toolchain fingerprint matches and valid drift |
| T05 | Exact inventory, changed/deleted/extra report, changed manifest |
| T06 | Exact case set, zero, missing, substituted, extra, totals |
| T07 | Optional absence/skip, required skip, optional failure, invalid overlap |
| T08 | Complete v1, unsupported version, duplicate key, bad time/field/source/ID |
| T09 | Exact replay, changed ID payload, duplicate sequence, old pass vs newer block |
| T10 | XML malformed/oversized, duplicate case, inconsistent totals, unknown outcomes |
| T11 | DOCTYPE/entity denial and secure-parser controls |
| T12 | Parent/absolute/UNC/ADS/link/alias paths before outside reads |
| T13 | Private sentinels in logs/diagnostics, export allowlist, overwrite rejection |
| T14 | Success then failure, interruption/timeout, lock contention and recovery |
| T15 | Fixed invocation, assertion/error/runner failure, missing tool |
| T16 | Ten fixed decisions across restart; JSON/text parity; precedence combinations |
| T17 | Verify/gate parity, matching/missing/rejected/superseded review and X12 changes |
| T18 | Offline operation, missing cache and repeatable toolchain checks |
| T19 | Human identification of target/tested SHA, reason and action in stale/incomplete/failed handoffs |
| T20 | All seven CLI operations, invalid args, unsafe output, unavailable store, exit codes |

The Stage 04 run must also assess X1–X12 and N1–N7. N6 remains unverified until a human reviewer completes the timed handoff exercise; a Codex self-assessment cannot substitute. This is an outstanding Stage 04 acceptance check, not an implementation defect in B09. N7 and X12 must not turn a PASS into release approval. No release review is recorded by this project.

## Stage 03 decision

**Stage 03 Build closed on 27 December 2026.** B01–B09 implementation acceptance is documented above; N4 meets its stated warm-run thresholds with a sampled-memory limitation. No B01–B09 blocker remains. Stage 04's complete T/X/N validation remains outstanding and is not represented as passed. The owner has authorized Stage 04 after this closeout. Human release review stays pending.
