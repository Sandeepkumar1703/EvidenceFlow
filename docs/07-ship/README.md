# Stage 07 · Ship — local preparation closeout

## Local qualification at 524acb9

[Current results and submission worksheet](qualification.md). All 62 required tests and ten N4 measurements passed. N6/T19 remains unresolved at 11/12. N7 and manual accessibility are pending. Release approval NOT_GRANTED. Earlier results below are historical.


## Native application review · 5dbfdae

[Validation dossier](native-validation.md) · [Independent assessment](human-review.md) · [Owner checklist](owner-checklist.md) · [Publication method](publication-method.md)

The 61 required application tests passed on the exact original application commit. Native verification allows the test gate only. Fresh N4 latency missed one of ten targets. N6/T19 remains unresolved at 11/12, N7 is pending and release approval is NOT_GRANTED. Earlier records retain their original scope.

**Historical candidate c6fcc6a · release withheld.** Warm N4 passed 10/10. N6/T19 failed at 11/12. N7 pending. Apache-2.0 applied. See the [validation record](../../codex-evidence/08-automate/2026-12-28-03.md) and [current matrix](../08-automate/README.md).

The Ship record below describes its original candidate. Stage 08 subsequently received local authorization. The current JAR matches both clean builds. Commons, Plexus and Snappy fixes verified in the exercised plugin classpaths. Broader dependency, attribution and private draft review remain open.

[Current unsigned review checklist](current-review.md)

## Original Stage 07 report

**Disposition:** Local release preparation is complete. **Release authorization is withheld.** No public repository, push, deployment, competition submission or upload was made. Stage 08 is not authorized.

## Candidate

| Field | Verified value |
|---|---|
| Product version | `0.1.0`, from `pom.xml` |
| Source revision used for the candidate build | `c770d91f411d03ac5bffa620a4d3dc42df1d3ca7` |
| Candidate artifact | `target/release-candidate/ef-0.1.0.jar` (local, ignored) |
| SHA-256 | `BD26A3280C95614894CD8E7F65434E7BBA8AF5F5795DF6F323232D739251316B` |
| Size | 3,546,582 bytes |
| Checksum file | `target/release-candidate/ef-0.1.0.jar.sha256` |
| Build environment | Windows x64, Temurin 21.0.13.1+2, Maven 3.10.3, offline existing cache |

The artifact was built from a fresh detached worktree at the source revision above. The full application suite passed 50/50 with zero failures, errors or skips. The rebuilt JAR matched the previous `BD26…` SHA-256. Its manifest reports `Main-Class: ef.Main` and `Build-Jdk-Spec: 21`; the package filename and POM provide version `0.1.0`. The CLI has no separate version command.

The runnable package was exercised on a new local no-hardlinks clone of the preserved parcel fixture. `init` returned 0; initial verify correctly returned `MISSING`/1; `run` captured four passing cases on `eb32437b96087f350c153d8acbae716bf6194e85`; verify and gate returned PASS/ALLOW/0; history listed the run; redacted export returned `ALLOW_TEST_GATE_ONLY`, `PENDING`, `NOT_GRANTED`; identical import returned `UNCHANGED`/0; verify still passed. The clone is private and local. The original parcel fixture was not modified. All seven operation help forms also returned 0.

## N4 bounded performance investigation

The current Stage 05 profile already measured Git subprocess time as a material cost. One Stage 07 instrumented diagnostic on the retained 100-case fixture, with the same candidate JAR, measured 3,235.08 ms wall time; profile counters were 534.00 ms entry uptime, 572.58 ms Git, 184.00 ms XML parsing, 134.96 ms history loading, 68.71 ms report read/hash, 331.70 ms CLI startup and 18.55 ms JSON serialization. The instrumented run emitted PASS/ALLOW JSON, but that diagnostic harness did not capture a reliable OS exit code. It is not an N4 measurement. Profiling and sampling add overhead.

These measurements show time in process startup, required Git observations and XML parsing. The Git observations and report checks protect revision binding and artifact integrity, and Stage 05 had already reduced the Git probes. This single instrumented profile does not justify further optimization without weakening or redesigning security-sensitive work. No product code or threshold was changed.

One full approved N4 batch was then run on the clean-worktree candidate: one warm-up and ten serial `verify --json` launches; fixed 100-case report (1,010,770 bytes); fixture revision `61e549a758d6ba09a6f80f282a8236ed1b3c2aad`; `-Xmx256m`; monotonic process wall time; process working-set refresh every 50 ms. Exact candidate SHA is listed above. All ten runs returned PASS/ALLOW, exit 0 and the same target/tested fixture revision. Results:

| Warm-up | Ten measured ms (all retained) | Mean | Range | At or below 2,000 ms | Peak sampled verifier working set |
|---:|---|---:|---:|---:|---:|
| 2,053.34 | 1,778.00; 1,670.08; 2,063.05; 1,702.78; 1,721.86; 2,267.18; 1,727.42; 1,999.32; 2,051.48; 1,760.65 | 1,874.18 | 1,670.08–2,267.18 | **7/10** | 92,450,816 bytes (88.1 MiB) |

N4 remains **unresolved** because every measured verification must satisfy the unchanged two-second ceiling. The sampled working set was below 512 MiB, but excludes Git child processes and is not an OS-level peak. Warm-cache state, host contention and 50 ms sampling limit attribution. The raw JSON outputs and measurements are preserved under ignored `.evidenceflow/stage07-n4-final-c770d91-20261227/`. Earlier Stage 03–05 batches remain untouched.

## Requirements and release decision

- **N4:** unresolved; final candidate measured 7/10. Release blocker.
- **N6/T19:** failed. Original responses and AI-assistance disclosures are unchanged. A standalone independent-participant protocol is ready at [N6 protocol](n6-protocol.md); no participant or timing result was created.
- **N7:** pending. The [human release-review checklist](release-review-checklist.md) is prepared and unsigned.
- **Race/interrupt risks:** reverted mutation and concurrent reparse-point swaps remain outside deterministic coverage. The controlled process kill is not power-loss testing.
- **Dependencies/licenses:** locally inventoried in [dependency and license notes](dependencies-and-licenses.md); offline vulnerability status is not known and the project has no selected source license.
- **Competition submission:** [readiness checklist](submission-readiness.md) prepared only. Stage 08 remains outstanding; the Evidence Pack is not assembled.

No release readiness or approval is claimed. The candidate can be inspected and run locally, but it cannot be called release-ready while N4/N6 and licensing/review conditions remain unresolved. Any later candidate change requires a new hash and applicable full verification. The human review must bind to that exact candidate and must be performed by its reviewer.

## Reproduction and troubleshooting

From a fresh checkout at the intended source revision, first verify the tracked source is clean. Use the already approved portable Java 21/Maven 3.10.3 setup from [Stage 06](../06-document/README.md#installation-and-setup), then:

```bat
call scripts\use-toolchain.cmd
.\mvnw.cmd -o -B verify
Get-FileHash target\ef.jar -Algorithm SHA256
```

The actual isolated build command exited 0 and reported 50 tests, zero failures/errors/skips. Maven Shade printed existing module/overlap warnings. The approved offline cache was required; the Maven clean plugin was unavailable in the Stage 05 environment. A normal user can run the candidate from a reviewed fixture with Java 21:

```bat
java -Xmx256m -jar ef-0.1.0.jar --help
```

The CLI uses the shell's current directory as repository root. Run `ef init` only in a reviewed, committed fixture with a valid `ef-suite.json`. A missing cache/tool is `UNAVAILABLE`; a stale revision is not evidence for the current commit. Do not force-delete retained worktrees or histories.

See [release notes](release-notes.md), [dependency/license notes](dependencies-and-licenses.md), the [full test report](../04-test/README.md) and the [engineering review](../05-review/README.md).
