# Product brief

## Decision to support

Before handing over a change, a solo developer needs to answer “Did the required tests actually pass on the revision I am asking you to review?” A passed report may belong to an earlier commit, a modified checkout or a subset of tests. A reviewer cannot resolve those differences from a green badge or a coding assistant's summary alone.

**Hypothesis** — a local decision showing both revisions, the required cases, the execution record and any disqualifying reason will make review more reliable. [Technical evidence](research.md) supports the failure modes. Frequency, demand and time saved remain unknown.

## Users and journeys

| User | Trigger and action | Expected outcome |
| --- | --- | --- |
| Primary · solo Java developer using Codex or working manually | Names a requirement and its JUnit cases, commits a change and runs the suite. Makes a second source commit and rechecks before handoff. | Sees the earlier pass as stale, reruns and can cite a specific new run. A dirty checkout prompts a clean rerun. |
| Secondary · peer reviewer or challenge evaluator | Opens the sanitized candidate record. Compares requested and tested revisions, expected and observed cases, report integrity status and prior failures. | Can state what passed, what is missing, how to reproduce and whether a new review is needed. No raw chats required. |
| Release owner · often the same developer | Selects a candidate, checks the current gate and records a review decision. A regression appears and is later corrected. | Keeps the failed run and old review in history. Only the corrected revision with fresh evidence and matching review can be marked ready. |
| Project author preparing submission | Looks up a stage decision, its source session alias, models and actual validation. | Can explain Codex's contribution and limitations without sharing private transcripts or counting a summary as a test. |

## Smallest useful product

One trusted local repository, one developer, one requirement at a time and one fixed Maven module with a small, declared suite of ordinary JUnit 5 methods. A local command or equivalent simple interface captures an actual run and verifies it from persisted records. Provide human-readable and machine-readable verdicts. History must survive restart. A minimal export can link a sanitized session alias, a manual review and a release candidate to the same evidence. The command-line experience is sufficient for the demonstration.

The first milestone tests the gate only. The MVP also includes the thin requirement, review and release links. A full backlog, collaboration, AI scoring, automatic transcript ingestion into the product, multi-repository aggregation, multiple frameworks, parameterized or dynamic tests, flaky-test retry policies, hosted accounts, signing infrastructure and deployment automation are outside this scope. Do not interpret a passing suite as complete coverage or a release authorization.

## Feasibility and tradeoffs

- Prefer Java 21, Maven, JUnit 5 and Git for the local workflow. Capturing a process result, matching a bounded set of XML test identities and rechecking local files should fit a single process plus its test runner. Performance has not been measured. Avoid concurrent builds on the 8 GB laptop.
- A local file record is sufficient to investigate persistence and history. Spring Boot with OpenAPI, React with TypeScript, PostgreSQL, Docker and GitHub Actions remain preferences for needs that justify them. A UI, database, daemon, hosted runner and AI API should not be prerequisites for a verdict. No stack installation or architecture commitment in this stage.
- Keep evidence outside tracked inputs. Committing a report into the tested tree creates a different revision. An evidence-only commit, rebase or cherry-pick also needs its own run under strict equality. Prefer an external or ignored store and identify the tested revision on every export.
- The trust boundary is an honest local operator with control over the repository and runner. Digests reveal changed bytes relative to retained metadata. A person able to replace both the record and files can forge local evidence. No claim of independent attestation, hermetic builds or protection against a compromised host.

## Assumptions to resolve

| Assumption | How to challenge it | Consequence if false |
| --- | --- | --- |
| A1 · Local reviewers have difficulty identifying eligible runs. | Compare the task in [research](research.md) using real reviewers and existing CI or script output. | Reconsider the audience or stop expanding the tool. |
| A2 · Ordinary, stable test IDs are adequate. | Compare expected IDs against actual Surefire XML from the selected fixture. | Restrict unsupported cases and block ambiguous reports. |
| A3 · The owner accepts strict equality, no skipped tests and clean-only execution. | Confirm policy before Plan, including documentation-only commits. | Revise the acceptance matrix explicitly. |
| A4 · A suitable Java 21 and Maven installation can be made available. | Verify actual executable versions and a later authorized fixture run. | The experiment remains blocked until resolved. |
| A5 · Sanitized summaries suffice for judging. | Check challenge submission guidance before sharing. | Review redactions and request approval for any broader disclosure. |

## Risk register

Qualitative likelihood and impact are initial judgments. The solo owner owns each response.

| ID | Risk and trigger | Likelihood / impact | Mitigation and residual limit |
| --- | --- | --- | --- |
| R1 | Old XML or an operator-supplied SHA yields a false pass | High / high | Bind at execution, isolate outputs, compare full IDs, recheck digests. Reject unattached XML. Local forgery remains possible. |
| R2 | A filter, skip or renamed case hides a gap | High / high | Declare cases independently before execution. Compare identities and counts. Treat ambiguity as blocking. A wrong declaration can still omit a needed case. |
| R3 | Working files differ from the commit | Medium / high | Observe Git before and after, exclude uncontrolled inputs, block detected drift. Transient changes and ignored inputs remain a limitation. |
| R4 | A later failure disappears behind a pass or duplicate | Medium / high | Retain ordered attempts and prevent replay from advancing order. Block uncertain history. |
| R5 | Raw prompts, usernames or credentials escape | Medium / high | Ignore private material, allowlist exported fields, inspect files and diff before sharing. Ignore rules alone do not redact content. |
| R6 | Tool setup, RAM or scope threatens 18 January | High / high | Confirm Java availability, measure one serial run, keep services and UI optional. Cut presentation breadth before verification depth. |
| R7 | Session format changes or late events leave gaps | Medium / medium | Record sources and cutoff, reconcile the previous turn, mark unknowns and retain manual notes. |
| R8 | Existing CI or scripts already solve the need | Medium / high | Use a reviewer comparison before making differentiation claims. Do not compete on generic analytics. |
