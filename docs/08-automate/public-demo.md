# Historical EvidenceFlow demo tracker

For current VeriGate operations use the [release runbook](verigate-release.md). The following record describes the original local checkpoint.

Local work only. No public release or submission. Canonical branch release/competition-integration started at 5b17947. The qualified CLI and the sanitized predecessor 2db47a0 remain historical after any edit.

| Phase | Status |
|---|---|
| Recovery and cleanup | Reviewed the plan, gate rules, existing review packets and Git state. One application root. Preserve separate evidence-bound checkouts, prior failures, private backups, caches and third-party notices. No deletion. |
| Build | Verified the offline build. Runtime validation is separate. |
| Release | N6 blocked at prior 11/12, N7 pending. No external action. |


## Implementation checkpoint

- Production entry points are Dockerfile, render.yaml and demo/server.mjs. The service serves five fixed resources and exposes health, readiness and nine exact POST routes. Node invokes only the Java CLI verify operation. Shared fee source generation moved from live/worker.mjs to live/fixture.mjs. Pairing and local authorization remain unchanged.
- Maven and JUnit execute against synthetic repositories in the build, outside the web process. No public Maven command or client file input exists. The executable verifies the stored report bytes on each request. The user interface distinguishes capture from verification and keeps up to ten decisions in the current page, with no shared history API, session cookies, persistent state or account.
- Original Windows Maven regression passed 62 tests before two test portability corrections. The first Docker build omitted the manifest schema and attempted Windows junction and shell commands on Linux. The schema is now explicitly copied. The existing Windows checks remain in place and Linux tests exercise symbolic links and a POSIX timeout. The interim build with just the schema correction is not a release candidate.
- Standalone host fixture diagnostics retained successful pass, failure, missing and stale cases. An initial unavailable registration and a later unavailable skipped-case capture remain recorded. No unavailable case counts as success. The container must independently generate and verify its own fixtures.
- Both TypeScript checks, production asset equality, static Edge tests, guard tests and terminal timeout regression passed. Remaining checks include Linux container, security scan, manual accessibility and independent qualification.

## Source and cleanup inventory

| Path | Purpose and boundary |
|---|---|
| src, pom.xml, wrapper and schema | Java 21 CLI, independent JUnit policy and Maven build. Runtime includes the shaded verifier and fingerprint inputs. |
| demo, Dockerfile, render.yaml | Restricted HTTP service, checks and responsive verification screen. No private files or host-specific settings required. |
| live and frontend | Local paired worker and static replay. Only the shared fixture source, templates, stylesheet and mark enter the Docker context. No local server, cache or credentials in the runtime. |
| scripts, docs, codex-evidence, third-party | Automation, challenge evidence and required attribution. Personal records excluded from publication. |
| target, private, .evidenceflow, review, node_modules | Generated or ignored. Separate historical checkouts have repository-bound registrations, previous failed attempts, dependency caches or provenance. Never deploy from these directories. |

The duplicated fee source generator was avoided by extracting a shared function. No files, repositories, folders or dependencies were deleted. TypeScript, Playwright Core and axe are used by build or tests. No new production npm packages. Older SHA-bound artifacts must remain separate. The original parcel repository was not used.

## Render runbook | No external action yet

1. Clear N6, N7, manual accessibility, image security and privacy findings. Obtain explicit owner approval for the exact reviewed history, GitHub push and Render activation. Verify workshop eligibility and accepted upload format independently.
2. The intended repository is the existing EvidenceFlow GitHub repository. The private tracking ref origin/main last observed locally was c09c049. It is an ancestor of the private integration line and absent from the sanitized object store. A new branch alone cannot hide old objects on a public repository. Do not change visibility, merge private history, overwrite main, force push or transfer all refs. Recheck remote visibility, branches, tags, CI logs, releases and ancestry with authorized account access. If the existing repository contains private history, keep it private and seek a separate approved public destination. Never publish the original history.
3. The proposed public branch is release/public-demo. It is not an observed production branch. Push only the reviewed transformed commit to an approved clean destination after verifying the ref is absent or a fast-forward. Require pull requests, review and the Required release checks job, disallow bypasses and force pushes. Verify all jobs individually at the deployed SHA. Ensure the account permits zero-cost Actions minutes. Do not enable paid overages.
4. Render Web Service, Docker, name evidenceflow subject to availability, Singapore, Free, repository root, Dockerfile ./Dockerfile, context dot, health path /ready. No persistent disk, database, custom registry, secrets, deploy hook, start command override or extra services. Verify the dashboard quote and shared workspace quotas. Do not proceed if charges are possible. Confirm the specific commit has green CI before first creation. Use After CI Checks Pass for updates. Render can treat skipped and neutral jobs as successful, so keep the always-running aggregate gate and branch protection. Neither substitutes for human approval.
5. The runtime reads PORT (default 10000), binds 0.0.0.0 in Docker and uses Render's RENDER_EXTERNAL_HOSTNAME for HTTPS origin checks. Use the issued onrender.com address only. No custom domain support. GET /health and /ready expose no project data. Do not expose the worker or mount host sockets. No egress restriction is assumed on Render.
6. In a fresh signed-out browser check the real HTTPS hostname, response headers, readiness, a pass and each block, full revisions and test identities, phone layout, navigation and two independent tabs. Check cold restart and reset. Confirm the worker routes, uploads and private files stay inaccessible. Retain URLs, run IDs, timing and findings privately before recording acceptance.
7. Future changes go through local tests, reviewed commit, pull request, required CI and a verified deployment. For rollback disable auto-deployment, select the last reviewed good image if available or revert with a new commit and rerun CI. Verify the rollback against the recorded revision. Suspend the service if safety or cost is uncertain.

## Operating limits

[Render Free](https://render.com/docs/free) includes 750 hours per workspace per month, sleeps after 15 idle minutes and can take about a minute to wake. Filesystem changes are ephemeral. Bandwidth and build-minute overages may incur charges with billing enabled. Check quotas, payment methods and hard limits before deploying. [Free compute](https://render.com/docs/compute-plans) is 0.1 CPU and 512 MB. [Region](https://render.com/docs/regions), [Blueprint](https://render.com/docs/blueprint-spec) and [deploy behavior](https://render.com/docs/deploys) must be reconfirmed in the account.

The server limits active verification to one process group, returns 409 while busy, refills a global 30-request bucket per minute and rejects request bodies. This protects the small instance but cannot guarantee fair access during sustained traffic. No mutable per-visitor server records or access credentials. Cross-origin browser requests cannot supply the required origin and custom header without a preflight. This is a public read-only service, not authentication. Each verification has a 60-second limit and 128 MiB Java heap. The container needs writable lock files in the synthetic stores. No application route writes evidence or accepts repository contents. A 503 or timeout grants no decision. Repeated 403 suggests an origin mismatch. On 409 or 429 wait before retrying. On persistent 503 inspect private build and runtime logs, check toolchain parity and redeploy a reviewed image. Do not relax the gate.

## Local qualification matrix | 31 December

Read alongside [acceptance criteria](../01-understand/acceptance.md) and [prior qualification](../07-ship/qualification.md). Results below refer to development builds. Release decisions require exact commit evidence.

| Contract | Implementation and checks | Observed result and outstanding evidence |
|---|---|---|
| F1, F2, F3 | Policy, Git, Runner, ProcessRun. PolicyTest, InvocationTest and TestMatrixTest | Windows and Docker Linux each completed 62 tests with no skips, failures or errors. An earlier Linux timeout exposed a second read after EOF. The drain now reads further only when the first buffer filled. |
| F4, F5 | Reports, Manifest, Results. EvidenceTest and TestMatrixTest | Build-time seeded cases blocked modified XML, a skipped required test and a real failed assertion. Missing evidence blocked. |
| F6, F7 | History, Store, Imports. HistoryTest, StoreTest and ImportsTest | The identical replay kept one attempt and a PASS. The conflicting replay stayed quarantined and blocked. |
| F8, F9 | Decision, Main, Handoff. MainTest, HandoffTest and HumanHandoffTest | Tests passed. Review remains pending. The public projection omits private identifiers. The native export remains the review source. |
| N1, N2, N3 | TestMatrixTest, local worker, Docker seed and native logs | All nine fixtures checked in a network-disabled build step. Dirty and stale states blocked. Original independent sequence, restart and offline records remain scoped to their own revisions. Reconcile them before acceptance. |
| N4 | Retained 100-case benchmark | Prior qualified measurements stay intact. New verifier needs its own timings. Container request times measure a different workload. |
| N5 | Reports, IO, Docker context, demo server, Draft | Test suite passed. Security and archive review remain separate gates. |
| N6, N7 | [Human review](../07-ship/human-review.md) | BLOCKED. No eligible participant or reviewer available. No qualifying score or independent approval for this candidate. |
| Shipping | CI, Render Blueprint and publisher procedure | Local preparation only. No Actions run, live URL or release permission. |

A first runtime check failed because root-owned synthetic registrations were unreadable by the unprivileged verifier. Runtime group read permission now covers those fixtures. Only lock files are writable. A separate test observed two timeouts without gate values, rate rejection and successful health response. The initial capped HTTP concurrency test lost its socket during simultaneous local scanning and regression work. Keep this failure in the record.

## Runtime and browser evidence

- The separate paired worker completed 24 Edge actions with no page errors. Three axe runs left color contrast incomplete and reported no violations. The worker uses its previously pinned local executable.
- On the group-readable image, seven HTTP cases completed before a timeout during conflict. Docker also marked the container unhealthy after repeated five-second probe failures. Each probe launched a second Node process under the shared CPU cap. The Docker health command now uses Bash TCP and requires a 200 response from /ready. Java limits and the gate remain unchanged.
- The demo screen passed Edge keyboard navigation, displayed full revisions, isolated a second browser context, cleared history, recovered after offline failure and reflowed in emulated forced colors. Axe returned no violations or incomplete checks for the configured WCAG A/AA rules at 1280 (pass), 320 (stale) and 768 (failure) CSS pixels. Real screen-reader output, actual contrast themes, 200% browser zoom and visual review remain open. This is no claim of complete accessibility conformance.
- The five served assets total 15,587 bytes in the local build. The Linux shaded JAR digest is e7a911bf23ff5298a34f9436852a7dde7e13cd4d56be5297965d638fb4a05e30. Windows produced d75e09a67ca02903be4221e3a7c292ddbbee7d6583e32fe1ee39e70fc3be755c. Do not transfer qualification across binaries. Synthetic repositories and run IDs are created at image build. A hosted build must be checked separately.

## Bounded service candidate

The lighter probe reported healthy but a skipped-case request still reached the original 30-second limit. The final candidate permits 60 seconds for the verifier, with a 70-second browser deadline and 75-second socket inactivity limit. This is a deliberate trade-off. A single verifier can still keep other visitors waiting. The CLI result alone determines eligibility and the timeout path still issues no gate decision.

The locally built image manifest list digest is sha256:001b67eea04009143615e8a95593b615053ecf5136d48760fa8252943ec44c52. Docker reported 957,103,309 bytes. Under 0.1 CPU and 512,000,000 bytes with no additional swap, loopback readiness took 4,537 ms from the run command. Initial cgroup memory was 18,419,712 bytes. Fixture storage was 2,196 KiB. These are local observations, including Docker overhead.

| HTTP scenario | Actual verdict | Gate | Client elapsed ms |
|---|---|---|---:|
| Complete | PASS | ALLOW | 19342 |
| Failed assertion | FAILED | BLOCK | 22144 |
| No run | MISSING | BLOCK | 16859 |
| Different commit | STALE | BLOCK | 17519 |
| Required skip | INCOMPLETE | BLOCK | 28853 |
| Uncommitted edit | DIRTY_WORKTREE | BLOCK | 20935 |
| Identical replay | PASS | ALLOW | 13321 |
| Conflicting replay | CONFLICTING_EVIDENCE | BLOCK | 42654 |
| Modified XML | INTEGRITY_FAILURE | BLOCK | 20847 |

All nine returned HTTP 200 with the expected decisions. Restricted routes and invalid keys were inaccessible. Incorrect origin and missing verification headers returned 403, a body returned 413, and paired requests produced 200 and 409. The separate timeout and rate tests returned 504, 504 and 429 with no gate values and subsequent health succeeded. No simulated decision was substituted. These limited checks do not establish resistance to distributed traffic. Draft controls accepted a valid package and rejected all eight invalid cases. No public access or hosting charge was initiated.

The final image repeated the three browser views with zero axe violations and zero incomplete automated rules. Keyboard, isolated contexts, reset, forced-colors reflow and offline recovery passed. Docker reported healthy, cgroup peak memory 65,032,192 bytes, zero out-of-memory events and zero KiB in /tmp at both samples. The temporary service stopped. A separate capped PASS verification with JVM exit logging showed 2,108 KiB in the young generation and 5,374 KiB in the tenured generation at exit. This 7,482 KiB observation is not a peak heap measurement. No Render measurements exist.

## Security review boundary

The first scanner run timed out. A second offline Trivy run on the final saved image (config digest a3f612f902144f7e3ac0b6668c6f21ec723ad08b0301616ce45043fd51261d82) completed. Trivy reported Ubuntu 22.04 with 158 packages and one Java target. No HIGH or CRITICAL vulnerabilities or secrets were reported at that filter. The vulnerability database was updated 30 December at 19:15 UTC. This does not establish coverage of all binaries, including the copied Node executable, lower severity findings, or the hosted image. The workflow requires an image and source scan on each run. Review the hosted results before publication.

A separate offline scan of the demo directory, npm manifest and lock including development dependencies, and Maven POM reported zero matches at the same threshold. Maven child dependency resolution was incomplete. Treat this as partial coverage. The actual JAR scan and CI dependency review are separate controls.

## Evidence correction

The application snapshot c6568a9 and its local transformed counterpart f1715d8 had matching executable sources. A transcription error in the original Windows digest stopped the private packet helper before registration. The corrected value above came directly from two identical Windows binaries. The sanitized rebuild passed 62 required identities with zero failures, errors or skips. This correction changes documentation, session evidence and their packaging pins only. The correction revision requires independent native verification. Neither snapshot carries an approved human decision.
