# Development evidence

## Local qualification at 524acb9

[Current results and submission worksheet](../docs/07-ship/qualification.md). All 62 required tests and ten N4 measurements passed. N6/T19 remains unresolved at 11/12. N7 and manual accessibility are pending. Release approval NOT_GRANTED. Earlier results below are historical.


## Native application review · 5dbfdae

[Validation dossier](../docs/07-ship/native-validation.md) · [Independent assessment](../docs/07-ship/human-review.md) · [Owner checklist](../docs/07-ship/owner-checklist.md) · [Publication method](../docs/07-ship/publication-method.md)

The 61 required application tests passed on the exact original application commit. Native verification allows the test gate only. Fresh N4 latency missed one of ten targets. N6/T19 remains unresolved at 11/12, N7 is pending and release approval is NOT_GRANTED. Earlier records retain their original scope.

## Historical application review at 24d2d84

[Validation dossier](../docs/07-ship/candidate-validation.md) · [Independent assessment](../docs/07-ship/candidate-review.md) · [Owner checklist](../docs/07-ship/owner-checklist.md)

The application revision is fixed for this review. Later evidence-only commits identify the packaging revision separately. Release approval remains NOT_GRANTED. Older checkpoints below retain the status and candidate identities observed at the time.

## Integration checkpoint - 29 December 2026

The latest local integration and verification are recorded in
[the integration evidence entry](08-automate/2026-12-29-01.md).

This work was performed manually by the owner with ChatGPT
assistance, separately from earlier Codex execution.

The historical records below retain their original candidate
identities, observations and limitations.


[Local N4 remediation and compatibility checks](08-automate/2026-12-28-03.md) · 55 tests and 10/10 warm runs. Private remote remains at d55361f.

[Dependency and privacy review](08-automate/2026-12-28-01.md) and [current release candidate](08-automate/2026-12-28-02.md). Private review only.

[Bounded remediation](08-automate/2026-12-27-07.md) records the 51-test builds, plugin fixes, single benchmark and fresh assessment preparation.

[Stage 08 remediation and resumed validation](08-automate/2026-12-27-06.md) covers the upgraded runtime, two clean builds, N4, N6 and the draft controls.

This ledger records the work of building the project. It cannot certify an application test. Use one dated Markdown entry per actual session in the relevant stage. If a thread spans stages, link its entries by a public alias and record each turn's scope separately. Empty stage directories reserve space only.

| Stage | Evidence |
| --- | --- |
| 01 Understand | [First session](01-understand/2026-12-22-01.md) |
| 02 Plan | [Understand closeout and planning](02-plan/2026-12-22-02.md) |
| 03 Build | [Provisioning and foundation](03-build/2026-12-22-03.md) · [Engine and parcel experiment](03-build/2026-12-23-04.md) · [B08/B09 recovery and measured verification](03-build/2026-12-27-05.md) · [Formal closeout](03-build/2026-12-27-06.md) |
| 04 Test | [Execution and measured gaps](04-test/2026-12-27-01.md) · [N4, security coverage and N6 continuation](04-test/2026-12-27-02.md) · [N6 feedback and final verification](04-test/2026-12-27-03.md) |
| 05 Review | [Engineering review](05-review/2026-12-27-01.md) |
| 06 Document | [Developer/reviewer guide and traceability](../docs/06-document/README.md) · [Stage 06 session record](06-document/2026-12-27-01.md) |
| 07 Ship | [Local release preparation and readiness assessment](../docs/07-ship/README.md) · [Stage 07 session record](07-ship/2026-12-27-01.md) |
| 08 Automate | [Stage 08 local automation and validation](../docs/08-automate/README.md) · [Session record](08-automate/2026-12-27-01.md) |

## Capture protocol

1. Start with [the template](TEMPLATE.md). Use local date plus sequence for the public alias. Confirm stage, task, authorization and starting Git state. Run git check-ignore on the exact private destination before recording anything there.
2. For this installation the active thread had a dated JSONL file under the user's Codex sessions directory. Match the runtime thread ID, session metadata ID and workspace before extracting any content. Never scan arbitrary sessions. If unavailable, rely on visible messages, actual tool results and manual notes. Do not infer user intent or reconstruct hidden reasoning.
3. Keep original attachments, exact user and visible assistant messages, exact calls and command inputs, timestamps, call outcomes, approvals, model settings and usage snapshots in ignored private storage. Use one folder per session under private/ within this evidence directory. Preserve the original local log in place. Exclude private reasoning and system or developer messages from extracts. Retain paths and IDs only privately. Local files are sensitive and ignore rules do not encrypt them.
4. Publishable entries are written separately from an allowlist. Summarize prompts and replies. Include relative paths, sanitized commands, observed outcomes, model and effort when exposed, usage cutoff, rationale, decisions, approvals and gaps. Exclude identifiers that link to private sessions, machine paths, employer references, raw outputs, personal data, secrets and credentials. Inspect git status, any staged diff and untracked files individually before sharing. No automatic upload.
5. At the last available checkpoint record elapsed time from actual timestamps and the latest cumulative usage once. Do not add cumulative rows together, double-count cached input or mix prior turns into a single-turn claim. Use turn counters where available. Mark the live tail pending. At the next opportunity reconcile the last response, remaining calls, usage and end event from the same thread and turn. Note unavailable fields explicitly if the source was lost. Preserve earlier observations with corrections.

Collection is procedural, supported by native Codex session logging and AGENTS.md. No custom watcher or unattended export is running. Session persistence, permissions, schema stability, approval-event visibility and final counter availability are not guaranteed. The local log remains the primary source for the tail beyond a private snapshot.

## Challenge evidence map

Weights are owner-provided, not awarded points.

| Criterion | Weight | Evidence to retain |
| --- | ---: | --- |
| Lifecycle coverage and depth | 30 | Dated decisions and outputs across the eight stages |
| Codex capability use and fit | 25 | Tool choice, commands, results, corrections and limitations |
| Model and reasoning-effort discipline | 20 | Actual settings per turn, selection context and usage with provenance |
| Working result and engineering craft | 15 | Reproducible runs, revision IDs, negative controls and reviews |
| Problem worth solving and originality | 10 | Primary sources, existing alternatives and reviewer observations |
