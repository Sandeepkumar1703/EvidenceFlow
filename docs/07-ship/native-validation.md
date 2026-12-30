# Native application validation | 30 December 2026

Local candidate only. **Release approval NOT_GRANTED.** [Independent review](human-review.md) · [Owner checklist](owner-checklist.md) · [Historical dossier](candidate-validation.md)

## Exact application identity

| Field | Value |
| --- | --- |
| Application | `5dbfdaedc67c29c66a73ddb5be3a1443c4b8a4b1` |
| Source tree | `43703dd636f750e2481ad16e31079daec82a05ab` |
| Backend implementation | `45ee5c3c4de283de443a006ea15fda90057f9fd2` |
| JAR | 3,628,093 bytes |
| JAR SHA-256 | `f7038d36ee13fbe806c7cb194b8b26dc62b6aaf647a64d6710ea5c4d52b14fea` |
| Scope | EVIDENCEFLOW-APPLICATION, version 1, ef-junit |
| Policy SHA-256 | `89b4e7d435f2fb7336caf47f2b83e00c7129bd248b662551708136403b69d157` |
| Manifest SHA-256 | `1a10dfb955e55bc5b6304a4dd5ea7ffe87542d50cd704c7304f6aa43345d46dc` |
| Export SHA-256 | `c75fd38bb7e0622a3565599c8222445a21205d4e7f18c2f1c90e567b3a13b446` |
| Private N7 packet SHA-256 | `4bd17cd850e718453e3950ee0aee2bd98bd0d85c8126e53b05625a0f9c6c7168` |

The archive label identifies the descendant documentation and evidence commit. The application run is valid for the exact application revision above. Checking out a descendant or a transformed commit requires a new run. No earlier PASS transfers automatically.

## Native matching

The owner originally integrated the application manually with ChatGPT assistance. Codex performed the following engineering and validation work. The previous application had no root declaration. Its eleven indexed Surefire methods could not pass the old grammar. The fixture guard also refused the tracked Maven wrapper metadata. A first correction let Maven finish all 60 tests on 79a4e85, but native capture stopped with INVALID_EVIDENCE. The local manifest validator and import schema still required simple names. The failed capture remains private.

The root declaration now fixes 61 required IDs, zero optional tests and optionalPolicy none. All 55 original IDs remain. Six regression tests cover legacy aliases, distinct invocations, malformed indices, duplicate and mixed method families, missing/skipped/failed outcomes, wrapper restrictions and local/imported round trips. The supported indexed form is the exact single-String Surefire signature followed by a canonical one-based decimal index from 1 through 10000. Arbitrary display names and other signatures stay unsupported. Input order, spelling, indices and case retain their existing exact-match semantics. XML outcomes are sorted by identity. A simple method ending in empty parentheses retains its legacy alias. The only .mvn exception is the tracked, pinned wrapper properties file in the exact expected directory structure. Extra files remain blocked. Execution still uses the controlled Maven launcher.

A clean offline Maven verification with Java 21 and Maven 3.10.3 passed 61/61 with no failures, errors or skips. Notice checks covered nine pinned artifacts, fourteen original JAR texts and project notices. JaCoCo recorded 924/1222 lines (75.61%) and 631/1032 branches (61.14%).

In a separate detached worktree, native run executed Maven again in 86,518 ms. All 61 tests passed. Native run, verify and gate each returned PASS and ALLOW on the identical target and tested commit. History selected the same local attempt. Export returned ALLOW_TEST_GATE_ONLY and human review PENDING. Independent readback checked the original 55 IDs, all 61 declared identities in each set of eleven XML files, zero skips, both clean snapshots, run references, policy, receipts and all native report hashes. The private N7 packet retains the exact run identity. No fee-rule result was substituted for this run.

## Timeout and browser checks

On the old implementation a controlled process-tree termination failure reproduced loss of the timeout message. The server entered closing mode and the next poll reported disconnection. Synchronous process termination could also delay responses. Earlier intermittent failures lack a failure-time trace, so attribution of every earlier observation is unknown.

The new timer publishes the terminal error before asynchronous cleanup. The server ignores late worker results, retains the busy barrier until both closure and cleanup, and rejects new work on uncertain cleanup. Authenticated status and job reads remain available until expiry or shutdown. The deterministic browser regression holds the cleanup callback, rejects duplicate and competing requests, then reports a simulated cleanup failure following real termination. It checked the closed gate, terminal error, refusal of new work and absence of the worker PID. Process-tree cleanup cannot be guaranteed after OS-level failure or a crash. Stop the service and inspect remaining processes before restarting after uncertain cleanup.

The clean browser checkout matched all 163 tracked paths. Both TypeScript projects passed. Separate LF and CRLF builds matched all five static hashes and the historical simulation labels. Static Edge checks exercised five widths, two full interaction sequences, four axe scans, offline file opening and seven private-path denials. Live Edge checks passed 24/24 actions, all seven CLI operations across 85 invocations and 20/20 HTTP checks. Dirty, stale, changed, failed, skipped-required, interrupted, policy-mismatched, corrupted, missing and conflicting evidence blocked. A malformed import was rejected without replacing existing trusted evidence. Passing and failed fixture exports were independently traced to distinct runs and report hashes. Both human reviews are pending.

All three unmodified recovery batches passed timeout, expiry and server loss (9/9). The separate deterministic failure regression passed. Forced disconnection displayed Gate closed. No unexpected browser errors. No remaining test worker or server lock was found at teardown. Earlier intermittent failures remain recorded. The four static and three live axe scans reported zero automated violations under the selected WCAG 2.0/2.1 A and AA rules. All three live scans left color contrast incomplete. Manual review remains mandatory.

Private application and browser record SHA-256 `37c85d969ec3b8840d8a364e7f44c4d504251c187d6f80d3757e825ecada8f2a`. Both old and new private runtimes were checked and retained. Local setup was exercised on one Windows host only.

## N4 fresh batch

This build changed executable bytes. The earlier 10/10 does not qualify it. The unchanged protocol used one excluded warm-up plus ten serial fresh verifier JVMs, 256 MiB heap cap, the retained synthetic 100-test fixture at 61e549a758d6ba09a6f80f282a8236ed1b3c2aad and 1,010,770 XML bytes. Each of ten raw results returned PASS and ALLOW with 100 passing identities, matching revisions and exit 0.

| Invocation | Wall time (ms) |
| --- | ---: |
| 1 | 1521.64 |
| 2 | 1986.40 |
| 3 | 2207.99 |
| 4 | 1558.22 |
| 5 | 1747.35 |
| 6 | 1540.79 |
| 7 | 1557.66 |
| 8 | 1626.89 |
| 9 | 1532.28 |
| 10 | 1597.64 |

**N4 latency failed, 9/10 within 2,000 ms.** Mean 1,687.686 ms. Highest observed OS process peak 74,747,904 bytes, within 512 MiB. Polling every 50 ms may miss peaks and excludes Git children. Cold start, other machines and UI latency are separate. Preserve the miss and investigate the slow tail before any new qualification batch.

## Reproduction and review

Use a dedicated local clone of the original application commit with normal Git metadata and no existing registration. Keep approved tools and Maven cache outside the clone. Configure the process with Java 21 on PATH, EF_MAVEN_HOME pointing to Maven 3.10.3 and MAVEN_USER_HOME containing its trusted offline repository. Use Windows Git, Node 24 and the locked offline dependencies. Review the code before executing the build. This is trusted local execution with normal user privileges.

1. Confirm the full HEAD and a clean Git status. Run offline Maven verify with the explicit repository location. Compare target/ef.jar to the digest above. Do not treat a successful build alone as a gate result.
2. Run the following commands from that clean checkout. Registration is a one-time operation. The export filename must be unused. Use a new checkout for a new independent capture. Keep the store, outputs and identifiers private.

```powershell
java -Xmx256m -jar target/ef.jar init --json
java -Xmx256m -jar target/ef.jar run --json
java -Xmx256m -jar target/ef.jar verify --json
java -Xmx256m -jar target/ef.jar gate --json
java -Xmx256m -jar target/ef.jar history --json
java -Xmx256m -jar target/ef.jar export application.json --json
```

3. Compare the exact target and tested identities, required invocation list, statuses and run links. Preserve a non-PASS result. Use the [independent worksheet](human-review.md) for human acceptance. Never copy a registration between repositories.
4. In a separate checkout of that revision, run the locked npm restore, both TypeScript checks, build and static browser test. Provision the exact reviewed artifact using scripts/setup-live.ps1. With temporary loopback startup authorized, run live/timeout-test.mjs, live/test.mjs and live/guards.mjs using Node. Review the actual outcomes and confirm teardown.

## Release boundaries

N6/T19 remains unresolved at 11/12. N7 independent review, manual accessibility, hosted CI and separate public action approvals remain pending. The same-host checks do not establish portability. See the [transformation record](publication-method.md). No data was pushed or deployed.
