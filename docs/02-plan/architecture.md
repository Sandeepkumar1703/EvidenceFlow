# Local verification engine · architecture proposal

The first deliverable after authorization is a Java 21 command-line application working against one trusted, local, single-module Maven repository. The demonstration fixture is a separate local Git repository. This prevents changes to challenge documentation from silently changing the candidate. [Toolchain readiness](toolchain.md) is a prerequisite. The decisions here are proposals within the [approved constraints](../01-understand/summary.md).

## Boundaries and data flow

| Boundary | Input → output | Responsibility |
| --- | --- | --- |
| CLI | Arguments → request, text or JSON, exit code | Validate arguments and render a single decision. Never turn an exception into success. |
| Git and policy readers | Explicit root → canonical local identity, HEAD, dirty states, versioned declaration | Run Git with explicit working directory, sanitized environment and bounded output. No branch labels as identity. |
| Capture | Declaration and clean HEAD → ordered attempt and raw observations | Lock, allocate, isolate, run one fixed Maven command, retain outputs even on failure. |
| Evidence reader | Local index, manifest and bounded report bytes → validated facts or findings | Check provenance and bytes before parsing. Recompute outcomes. No process execution on import. |
| Pure evaluator | Target, policy, ordered facts and findings → verdict and reasons | Apply [one decision table](decisions.md) with no I/O, network, current time or random choice. |
| Local store | Immutable records and append events → ordered history | Single writer, atomic publication, explicit incomplete states. Never make file timestamps authoritative. |

**Capture sequence.** Resolve repository root, full HEAD and status using Git CLI. Use rev-parse --verify HEAD^{commit} and status --porcelain=v1 -z --untracked-files=all with submodule changes visible. Reject uninitialized HEAD, shallow ambiguity, unsupported submodules, sparse checkouts, symlinks or unreviewed build inputs for this first fixture. Require a tracked suite declaration. Observe the original tree before and after. Verify target status again before a gate decision.

Under the repository lock persist a START event with scope, sequence, full SHA and attempt ID before starting the runner. Create a fresh detached Git worktree for exactly this commit in a unique local scratch directory outside the source root. Validate its HEAD and cleanliness, including absence of old report output. Use only trusted build scripts, no user-defined shell fragments. Run the fixed offline Maven test invocation there, with bounded logs and a timeout. Observe both trees again even on failure. Require ignored build output under target only in the isolated fixture. Copy fresh Surefire XML into the attempt directory, fingerprint, parse and seal the result. A nonzero process can still yield valuable failed assertions. Never reuse another run's directory.

Unfinished START remains blocking after interruption. Publish files via temporary siblings and atomic rename on the same local volume. Append a numbered completion record referring to the exact manifest digest. Represent ordered events as separate bounded JSON files created exclusively. Verify contiguous allocation, one terminal record per start and matching scope. If storage cannot be trusted, block. Never break an active lock automatically. Remove only a verified tool-created worktree after capture, never force-clean the user's checkout. On unexpected files or cleanup failure preserve the location privately and report it.

**Persistence.** An ignored .evidenceflow directory in the original root holds a random repository UUID bound locally to the canonical Git common directory, a single-writer lock, event records, runs by ID, quarantine and redacted exports. Require ignore protection at init. The tracked suite declaration remains separate. Moving or copying an initialized store to another checkout requires reinitialization or explicit future migration. Bind the local identity, not a remote URL. A fresh clone cannot silently inherit trusted history. Treat copies, XML, logs and raw manifests as private.

**Failure boundary.** Argument errors leave no attempt. After resolving scope and a clean HEAD, write START before provisioning the runner. A terminal diagnostic must identify that START and classify unavailable tools, observed drift, timeout or invalid input using the same precedence as verification. Diagnostic records never allow. When storage cannot record even a start, return UNAVAILABLE and report that no attempt was persisted. Do not describe a previous PASS as the outcome of this invocation.

## Decision records

| ADR | Selected approach and reason | Alternative and cost |
| --- | --- | --- |
| 01 · Runtime | One Java 21 module with plain argument handling, ProcessBuilder, NIO, JAXP and MessageDigest. One pinned maintained JSON library with strict parsing, explicit data types and no polymorphic loading. JUnit Jupiter 5 for tests. | Spring Boot, DI and a web UI add startup and resource costs before the gate has value. Hand-written JSON risks ambiguous parsing. |
| 02 · Build | Prefer a pinned Maven Wrapper after verified bootstrap. Pin JUnit 5 and a compatible stable Surefire 3.x plugin. Confirm one supported XML dialect against [Surefire reports](https://maven.apache.org/surefire/maven-surefire-plugin/) and [JUnit Maven integration](https://docs.junit.org/5.13.4/user-guide/). | Global Maven is a fallback. Gradle and multi-module support add configuration variants. |
| 03 · Git | Installed Git CLI matches native checkout semantics and supports detached worktrees. Bound subprocess cost and handle missing Git. | JGit avoids process startup but adds a dependency and separate behavior to validate. In-place runs risk mixed reports and ignored inputs. |
| 04 · Evidence | Fixed UTF-8 JSON v1 plus exact-byte SHA-256, a small ordered local store and bounded JDK SAX parsing. | SQL, object stores and XML DOM add infrastructure or memory. Digests alone cannot authenticate a writer. |
| 05 · Policy | Scope by repository, requirement and suite. Choose latest target attempt, verify current policy and exact case identities. Keep other findings visible alongside one primary verdict. | Latest passing or last imported result can hide failures. Counts alone miss substitutions. |
| 06 · Extension | Keep CLI presentation outside evaluation. A future Spring Boot/OpenAPI adapter can consume the same decision DTO. A React view can read redacted history. | Duplicating rules in the UI risks disagreement. PostgreSQL, Docker and hosted execution stay deferred until need is demonstrated. |

No server, account, AI API, signing service or database is required. A future review record must bind exactly to requirement version, candidate SHA, policy and run. Test eligibility alone cannot grant release approval.
