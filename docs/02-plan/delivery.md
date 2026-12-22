# Delivery plan · solo project

Dates are planning targets in India local time, not commitments about availability. Target submission **18 January 2027**. The owner expects an official deadline of 20 January, subject to confirmation. Verify the rules and time zone before relying on it. No submission or publication is authorized.

## Implementation backlog

Hours estimate focused solo work including tests and evidence for each item. Dependencies refer to completed items. F, N, E and X references come from [Understand](../01-understand/acceptance.md). T references identify [test families](testing.md). Sizing assumes the constrained single-module fixture and known toolchain.

| ID | Scope and references | Depends on | Done when | Hours | Risk | Tests and retained evidence |
| --- | --- | --- | --- | ---: | --- | --- |
| B01 | Toolchain and CLI entry · F3 N3 | Build and setup approvals | Verified versions, pinned wrapper, offline smoke check, CLI errors defined | 2–3 | High | T18 T20 · version and cache record |
| B02 | Init, identity and policy · F1 F2 | B01 | Registered repository, clean-state probes and independent required IDs | 2–3 | Medium | T01 T03 T07 · fixture status and policy hash |
| B03 | Attempts and local storage · F4 F6 | B02 | Exclusive ordered starts, atomic completion, restart and crash visibility | 3–4 | High | T05 T14 · event inventory and crash observations |
| B04 | Isolated Maven execution · F2 F3 | B02 B03 | Worktree fixed to SHA, pre/post snapshots, actual exits, bounded output and cleanup | 3–5 | High | T02 T03 T15 · Git observations and runner logs |
| B05 | Manifest, parsing and integrity · F4 F5 N5 | B03 B04 | Strict v1 reader, bounded XML, digests, counter checks and safe paths | 4–6 | High | T04–T08 T10–T12 · real and rejected artifact inventory |
| B06 | Evaluate, verify and gate · F5 F6 F8 N1 N2 | B05 | One evaluator, ten verdicts, consistent text, JSON and exits | 3–4 | High | T06 T07 T14–T16 T20 · decision comparisons |
| B07 | A–D experiment · E1–E5 | B06 | Five observations from four real commits, correct assertion and fresh recovery | 2–3 | High | T02 T15 · actual SHAs, XML and decision records |
| B08 | History and import · F6 F7 | B07 | Restart-safe readout, exact replay no-op, quarantine and conflict handling | 2–3 | Medium | T08 T09 T14 T20 · replay counts and conflict decisions |
| B09 | Export and handoff · F8 F9 N5 N7 | B08 | Redacted output and manual review binding demonstrate X12 | 2–3 | Medium | T13 T17 T20 · sanitized export and review record |

**Critical proof B01–B07:** 19–28 hours. **Essential CLI B01–B09:** 23–34 hours. The remaining stages provide independent checks, documentation and delivery. B07 must work before any dashboard work. Run high-risk checks with their owning items. Do not wait for Test to discover unsafe parsing or stale selection.

| Optional ID | Only after | Acceptance and value | Estimate and risk | Required test and evidence |
| --- | --- | --- | --- | --- |
| O01 | B09 and owner approval | Read-only OpenAPI adapter reproduces F8 decisions | 6–10 h, medium | T16 parity record |
| O02 | O01 and demonstrated review need | Minimal React history viewer reports identical F6 and F8 facts | 8–14 h, medium | T13 T19 review task and redaction evidence |
| O03 | B09 and explicit expansion | Broader JUnit identifiers preserve F5 completeness | 5–9 h, high | T06 T10 dialect compatibility cases |

Optional items are excluded from the competition baseline. No database or service work is scheduled.

## Schedule and capacity assumptions

| Window | Stage | Deliverable and stop condition |
| --- | --- | --- |
| 22 Dec | Plan | Reviewed documents, toolchain decision request, local commit. Stop for approval. |
| 23–26 Dec | Build | B01–B03. Verify dependencies and ordered storage. |
| 27–30 Dec | Build | B04–B05. Actual capture and hardened parser. |
| 31 Dec–2 Jan | Build | B06–B07. Reproduce A–D from real local Git history. |
| 3–5 Jan | Build | B08–B09. Finish minimal handoff and reserve recovery time. |
| 6–9 Jan | Test | Run full matrix and end-to-end replay, negative controls, timing, memory and reviewer check. Reserve final day for fixes. |
| 10–11 Jan | Review | Inspect critical paths, run privacy review, reproduce issues and retest fixes. |
| 12–13 Jan | Document | CLI guide, limitations, reproduction steps and demonstration narrative. |
| 14 Jan | Ship | Prepare local versioned candidate, checksum and fresh-directory smoke test. External release requires approval. |
| 15 Jan | Automate | Repeatable local verification and evidence checks. Hosted workflow only with separate approval. Recheck the final candidate after changes. |
| 16 Jan | Reconcile | Verify links, real commits, test records, model usage, privacy and challenge requirements. |
| 17 Jan | Buffer | Freeze scope, rerun changed candidate, resolve blockers and confirm submission approval. |
| 18 Jan | Submission target | Owner-approved submission only. Retain confirmation if submitted. |

Feasibility assumes about three focused hours per day over 14 Build days (42 hours), leaving eight hours against the high estimate. Individual windows assume time can shift between adjacent dates. Remaining work estimate is 25–30 hours across 6–16 January against about 33 hours at the same pace. The two days beyond the target are not budgeted. Available hours, holiday commitments, reviewer access and approval timing remain unconfirmed. Re-estimate after B01 and B05. If delayed, remove optional scope, defer nonessential presentation and preserve B07, safety controls and truthful evidence. Report any incomplete MVP tasks openly.

## Definition of done

- **Each item** meets its observable condition and linked positive and negative tests. Record actual commands, versions, exits, failed attempts, corrections, decision rationale, Git state and evidence sources. Review the diff, private exclusions and documentation. A skipped check is outstanding, never a pass.
- **Proof** requires all five real observations, independent Git and report checks, the intended failed assertion and recovery on a new SHA. An illustrative log or agent claim is insufficient.
- **MVP** includes B01–B09, all seven CLI operations, tested rule and threat coverage, E1–E5 and X1–X12, N1–N7 assessed with results and outstanding gaps disclosed. No false allows or unresolved critical privacy/integrity defects. A missed target remains open until corrected or explicitly accepted by the owner.
- **Submission candidate** is reproducible from documented inputs, has a matching current gate and review, preserves private originals, contains only screened evidence, and is rechecked if its SHA changes. No automatic publishing.

## Model and effort policy

| Task | Preferred selection | Evidence to keep |
| --- | --- | --- |
| Architecture, trust boundaries, security controls, ambiguous gate behavior and complex debugging | Strong reasoning-capable model at high effort | Why the decision is consequential, alternatives, independent checks and observed outcome |
| Bounded implementation or test design following an existing contract | Current suitable coding model at medium effort if selectable | Task scope, actual configuration, test results and corrections |
| Mechanical formatting, straightforward documentation and link maintenance | Lightweight model or low effort if available, or deterministic tools alone | Diff and validation outcome, any exception |

Choose by uncertainty and impact. Escalate if a mechanical change reveals a design risk. Do not switch to manufacture diversity. Record actual model and effort per turn and separate observed settings, human rationale and retrospective fit. If controls are unavailable preserve the current setting and record the limitation. Never collect hidden reasoning. Compare usage only with matched workloads and equivalent counter definitions.
