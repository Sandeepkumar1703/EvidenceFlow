# Stage 02 · Plan

**Decision sought:** authorize a local CLI build and decide separately whether to provision its toolchain. The owner approved the direction and constraints in [Stage 01 closeout](../01-understand/summary.md). The design choices below are recommendations. No application, experiment, test execution or software setup occurred during planning.

## Reading order

| Question | Document |
| --- | --- |
| What is ready on Windows? | [Toolchain and approval boundary](toolchain.md) |
| What runs locally and why? | [Architecture and six decision records](architecture.md) |
| What exactly is retained? | [Record lifecycle and invariants](evidence.md) · [JSON Schema v1](manifest.schema.json) |
| Why is a run blocked? | [Precedence, selection and recovery](decisions.md) |
| What can be trusted? | [Threat model and input limits](threats.md) |
| What does the developer invoke? | [CLI specification](cli.md) |
| What proves the milestone? | [Real experiment design and traceability](testing.md) |
| What fits by 18 January? | [Backlog, schedule, model policy and definition of done](delivery.md) |
| What was actually done here? | [Sanitized Codex record](../../codex-evidence/02-plan/2026-12-22-02.md) |

## Completion checklist

- [x] Verified initial local commit b00728ee38cd692c7aa7f355f340404877bdc87f at 2026-12-22T22:28:54+05:30 and reconciled the previous native turn. Preserved the original snapshot.
- [x] Investigated Java and Maven under sandbox and Windows account views. No usable installations found. Setup remains subject to explicit approval.
- [x] Walked the clean capture, incomplete START, failed process, changed bytes, conflicting import and fresh recovery paths across CLI, storage, schema and decisions. A diagnostic event cannot substitute for a completed process manifest.
- [x] Parsed the proposed schema and checked internal references, required properties, bounds, closed objects, optionality and representative patterns. These are structural checks. Independent draft-07 validation and runtime semantic tests remain Build work.
- [x] Cross-checked all ten ordered verdicts, seven commands, 18 threat rows and 20 planned test families. All F1–F9, N1–N7, E1–E5 and X1–X12 identifiers appear in the test plan.
- [x] Checked that each core backlog dependency refers to an earlier task. The 23–34 hour estimate fits an assumed 42-hour Build window. Actual availability and any setup delay remain unconfirmed.
- [x] Reviewed the documentation-only scope, privacy exclusions, evidence sources and limitations. Stage 02 ends at the reviewed local planning commit. Its SHA is recorded outside its own tree.

## Before Build

1. Approve Stage 03 Build and the proposed four-commit experiment in a separate local fixture repository.
2. Approve the verified Temurin JDK 21 archive, Maven bootstrap, pinned wrapper, process-scoped environment and dependency cache population, or provide an existing approved toolchain.
3. Confirm or adjust the proposed optional policy and available time. By default the optional list is empty. Explicit opt-in permits absence or a skip, but a failure always blocks.

Publication, paid services and public branding remain outside current authorization.
