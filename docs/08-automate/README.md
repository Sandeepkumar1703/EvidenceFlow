# Stage 08 · Automate

## Local qualification at 524acb9

[Current results and submission worksheet](../07-ship/qualification.md). All 62 required tests and ten N4 measurements passed. N6/T19 remains unresolved at 11/12. N7 and manual accessibility are pending. Release approval NOT_GRANTED. Earlier results below are historical.


## Native application review · 5dbfdae

[Validation dossier](../07-ship/native-validation.md) · [Independent assessment](../07-ship/human-review.md) · [Owner checklist](../07-ship/owner-checklist.md) · [Publication method](../07-ship/publication-method.md)

The 61 required application tests passed on the exact original application commit. Native verification allows the test gate only. Fresh N4 latency missed one of ten targets. N6/T19 remains unresolved at 11/12, N7 is pending and release approval is NOT_GRANTED. Earlier records retain their original scope.

## Historical application review at 24d2d84

[Validation dossier](../07-ship/candidate-validation.md) · [Independent assessment](../07-ship/candidate-review.md) · [Owner checklist](../07-ship/owner-checklist.md)

The application revision is fixed for this review. Later evidence-only commits identify the packaging revision separately. Release approval remains NOT_GRANTED. Older checkpoints below retain the status and candidate identities observed at the time.

## Latest integration checkpoint - 29 December 2026

The following checkpoint supplements the historical records
below and does not replace their original observations.

- Backend source revision: c09c049cebc5372b6940a60f617d59d25a4bdf56.
- Backend application tests: 55 passed.
- Browser action checks: 24 of 24 passed.
- HTTP security probes: 20 of 20 passed.
- Final original recovery checks: 9 of 9 passed.
- Two earlier intermittent recovery failures remain documented.
- Local CI configuration prepared; hosted execution unverified.
- Final integration revision has not yet been committed.
- Historical N4 result requires final candidate applicability review.
- N6/T19 unresolved at the previous aggregate score of 11/12.
- N7 human review pending.
- Manual accessibility and historical privacy review pending.
- Release approval NOT_GRANTED.

See the [latest integration evidence](../../codex-evidence/08-automate/2026-12-29-01.md).

No publication, deployment or competition submission is authorized.


## Current acceptance matrix at c6fcc6a

See the [validation record](../../codex-evidence/08-automate/2026-12-28-03.md). The [approved criteria](../01-understand/acceptance.md) remain unchanged. Local records cover all eight requested stages. Official competition eligibility and acceptance remain unverified.

| Stage | Verified scope | Status |
|---|---|---|
| Understand | [Problem and users](../01-understand/brief.md) | Documented |
| Plan | [Architecture](../02-plan/architecture.md) and [tests](../02-plan/testing.md) | Documented |
| Build | [Milestones](../03-build/traceability.md), seven CLI operations, two identical clean builds | Passed for exercised scope |
| Test | [Historical matrix](../04-test/README.md) plus 55/55 twice and fresh revision demo | Partial |
| Review | [Engineering review](../05-review/README.md) and current advisory review | Recorded, residual risks open |
| Document | [Guide](../06-document/README.md) and current addenda | Documented |
| Ship | [Local candidate](../07-ship/README.md) | Release blocked |
| Automate | Offline verification, packaging, link and draft controls | Local only, owner review pending |

| Requirement | Disposition |
|---|---|
| E1–E5, X1–X12, N1–N3, N5 | [Prior review](../05-review/traceability.md) retained for exercised cases. Rechecked exact revisions, receipt hashes, failure, stale gating, replay and redaction. No fresh exhaustive variant or network-isolation claim. |
| T01–T17 and T20 | Prior tested paths retained. T03/T12 partial for reverted changes and concurrent swaps. Process kill does not establish power-loss recovery. |
| N4 / T18 | Warm latency passed 10/10 on c6fcc6a. Earlier 4/10 retained. Observed memory passed with sampling limits. |
| N6 / T19 | Unresolved, 11/12. Fresh cards prepared only. Retain both reported timing sets and earlier assisted failure. |
| N7 | Pending human review. No release approval. |

### Current automation

Use the commands below. Task all runs verify, links and packaging. Task pack runs separately against committed scripts/pack.allow blob IDs. Review each proposed document before changing its pin. The default destination is target/final-draft/EvidenceFlow-DRAFT.zip with a SHA-256 sidecar. Choose a fresh target child with -PackDirectory for a repeat. The hard cap is 10,000,000 bytes including ZIP overhead. Repository links refer to the recorded commit. No automated check authorizes distribution.

## Original Stage 08 record

**Scope:** local repeatable checks and a screened Evidence Pack draft. No hosted workflow, publication, upload, deployment or submission is configured.

## Commands

From the repository root in Windows PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/stage08.ps1 -Task verify
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/stage08.ps1 -Task package
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/stage08.ps1 -Task links
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/stage08.ps1 -Task pack
```

`verify` runs offline Maven verification, local Markdown link validation, and checks that the Stage 07 blocker disclosures remain present. It does not decide release readiness. `package` creates the local versioned candidate and SHA-256 sidecar. `pack` copies only the allowlisted documentation and evidence tree to ignored `target/evidence-pack-draft`; it refuses an existing output path, screens sensitive patterns and disallowed file types, and enforces the 10 MiB ceiling. A failed command terminates with a nonzero PowerShell exit.

The script never invokes Git push, network access, deployment or submission. It does not create revision-bound evidence itself: use the existing `ef run`, `verify`, `gate`, `history`, `export` and `import` CLI operations on an isolated fixture. The CLI remains authoritative for exact revision, report integrity and ALLOW decisions.

## Observed validation

See the [Stage 08 session record](../../codex-evidence/08-automate/2026-12-27-01.md) for actual commands, exits and outputs. Automation tests cover successful link validation, full regression/package and output-path refusal. The pack operation screens sensitive patterns and file types; this is a best-effort pattern check, not a substitute for human review. The complete Evidence Pack draft is a local directory plus ZIP; confirm the official required container format before any later submission.

## Lifecycle and gate trace

| Stage | Status at Stage 08 closeout | Evidence |
|---|---|---|
| 01 Understand | Completed as documented | `docs/01-understand/` |
| 02 Plan | Completed as documented | `docs/02-plan/` |
| 03 Build | Completed; historical N4 pass retained with artifact limitation | `docs/03-build/` |
| 04 Test | Completed with unresolved failures/gaps; N6/T19 failed | `docs/04-test/` |
| 05 Review | Completed; limitations and defects recorded | `docs/05-review/` |
| 06 Document | Completed | `docs/06-document/` |
| 07 Ship | Local candidate prepared; release blocked | `docs/07-ship/` |
| 08 Automate | Local automation and draft evidence checks completed | this report and session record |

Lifecycle completion does not mean all acceptance criteria passed. N4 is 7/10 for the latest batch; N6/T19 failed; N7 pending; licensing and race/resource limitations remain. The automation checks disclosure and integrity steps but never returns a release approval.

## GitHub Copilot continuation · 2027-01-02

GitHub Copilot completed a fresh local takeover pass and kept the existing
Codex evidence separate. Fresh work corrected the 89-to-92 suite identity
declaration and separated Docker image IDs from registry manifest digests in
the release script.

The corrected `verigate:copilot-20270102-fixed` Docker candidate passed
the nine-scenario seed, demo and production HTTP/browser checks, accessibility
and reflow probes, upload/origin controls and timeout/rate-limit recovery
under the existing resource limits.

A fresh 100-case synthetic N4 batch produced 0/10 within the 2-second ceiling
(2.84945-second minimum, 3.57556-second maximum, 3.23013-second mean). N4
therefore remains unresolved and release-blocking. The pinned Trivy database
download did not complete within the bounded wait, so vulnerability scan status
is unavailable. N6/T19 and N7 remain human-gated. No hosted CI, publication,
deployment or submission action was performed.

### Fresh 2027-01-02 N4 and scan outcome

A corrected 100-case synthetic fixture used the unchanged 2,000 ms ceiling.
The isolated batch after stopping the two named local VeriGate containers
measured 6/10 within the ceiling, mean 1.93635 seconds, range
1.67876–2.16165 seconds. Other fresh batches measured 7/10 and 4/10. No
fresh 10/10 batch was obtained, so N4 remains unresolved.

The source Trivy archive scan passed exit 0. The Docker image archive scan
could not complete because the Java database download remained unavailable
within the bounded 25-minute attempt; it is not claimed as a pass.

## Unresolved acceptance and limitations

- N4 is unresolved (7/10 under the 2,000 ms limit); no new benchmark batch was run.
- N6/T19 failed; no independent timed usability assessment exists.
- N7 remains pending; this automation does not approve release.
- Source license choice and complete third-party license/current vulnerability review remain open.
- Reverted-change and concurrent reparse-point race coverage is limited; controlled process termination is not power-loss testing.
- Git child-process memory, OS-level peak memory and cold-cache performance are not fully measured.
- The local allowlist can omit later evidence unless deliberately updated; the pack is a draft pending owner review.
