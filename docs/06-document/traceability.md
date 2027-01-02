# Stage 06 documentation traceability

**Current candidate c6fcc6a · release withheld.** Warm N4 passed 10/10. N6/T19 failed at 11/12. N7 pending. Apache-2.0 applied. See the [validation record](../../codex-evidence/08-automate/2026-12-28-03.md) and [current matrix](../08-automate/README.md).

## Historical documentation coverage

This matrix maps the owner's Stage 06 documentation requirements to the published project record. `Documented` does not mean the related acceptance criterion passed. Historical evidence remains unchanged and is distinguished from current status.

| Documentation requirement | Canonical location | Coverage / current status |
|---|---|---|
| Product overview, problem, objectives, intended users | [Guide](README.md); [brief](../01-understand/brief.md) | Documented. One developer/reviewer, exact-revision test evidence; local CLI scope. |
| Architecture and component responsibilities | [Guide](README.md); [architecture and ADRs](../02-plan/architecture.md) | Documented, linked to approved single-module Java design. |
| Workflow, evidence lifecycle, manifest/integrity | [Guide](README.md); [evidence format](../02-plan/evidence.md); [schema](../02-plan/manifest.schema.json) | START → fixed run → sealed report inventory → current verification; interrupted attempt remains blocking. |
| Installation, Windows setup, online/offline build | [Guide](README.md); [Stage 03 setup](../03-build/README.md) | Commands and tested Windows x64 baseline documented. Other platforms unverified; clean-plugin cache limitation disclosed. |
| Quick start, repository registration, all seven CLI operations | [Guide](README.md); [CLI contract](../02-plan/cli.md) | `init`, `run`, `verify`, `gate`, `history`, `import`, `export`; invocation forms and exit codes included. |
| PASS/ALLOW, STALE, FAILED, INCOMPLETE and recovery examples | [Guide examples](README.md#reproducible-examples-and-actual-observations); [parcel experiment](../03-build/experiment.md); [Stage 04 test report](../04-test/README.md) | Historical examples are marked as observed; compact summaries are distinguished from illustrative command patterns. |
| History, identical replay, conflict/quarantine | [Guide](README.md); [Stage 04 test report](../04-test/README.md) | Exact replay unchanged; external claim quarantined; integrity conflict rejected; imports do not grant execution authority. |
| Export redaction and manual review | [Guide](README.md); [review implementation](../../src/main/java/verigate/Handoff.java) | Allowlist and pending handoff documented. N7 human review is pending; no approval inferred. |
| Security model, trust boundaries and threat coverage | [Guide](README.md); [threat model](../02-plan/threats.md); [Stage 05 review](../05-review/README.md) | Limits cover local privilege, untrusted builds, mutation/reparse-point races and unsigned local evidence. |
| Test strategy, results, requirements traceability | [Stage 02 testing](../02-plan/testing.md); [Stage 04 report](../04-test/README.md); this matrix | 50 application tests passed at Stage 05 closeout. T19/N6 failed; T03/T12 race variants remain limited. |
| Performance method and complete result history | [Guide](README.md#tests-requirements-and-performance); [Stage 03 experiment](../03-build/experiment.md); [Stage 04](../04-test/README.md); [Stage 05](../05-review/README.md) | All recorded batches retained and artifact hashes attached where actually recorded. N4 currently unresolved on final Stage 05 artifact (7/10). Memory excludes Git children; OS peak unavailable. |
| Dependencies, build reproducibility and limitations | [Guide](README.md); [POM](../../pom.xml); [Stage 05 review](../05-review/README.md) | Pins and reproducible JAR correction recorded. Vulnerability review incomplete; no current scan claimed. |
| Contribution, maintenance, release prerequisites | [Guide](README.md); [AGENTS.md](../../AGENTS.md); [delivery plan](../02-plan/delivery.md) | Local scope and no release readiness documented. Stage 07 Ship remains unstarted and requires separate authorization. |
| Codex lifecycle, attribution and evidence-pack preparation | [Codex evidence index](../../codex-evidence/README.md); [Stage 06 entry](../../codex-evidence/06-document/2026-12-27-01.md); [guide](README.md) | Stages 01–06 linked; manual ChatGPT-assisted recovery remains distinguished from Codex. Missing telemetry/transcript not reconstructed. Evidence Pack not assembled; 10 MB maximum noted. |
| Privacy and internal-link quality | Stage 06 guide and evidence entry; validation recorded in Stage 06 Codex entry | Paths are project-relative; private `.evidenceflow`, raw transcripts and credentials are excluded. Internal local links checked. |

## Current acceptance roll-up

| Requirement family | Current documented result |
|---|---|
| B01–B09 | Stage 03 implementation closeout recorded as complete. |
| E1–E5 | Historical real revision-bound experiment preserved and revalidated; not a new Stage 06 execution. |
| T01–T18, T20 | Stage 04 exercised variants and Stage 05 regression results recorded. T03/T12 live race variants remain limited/unverified. |
| T19 / N6 | Failed: no complete unaided four-fact response; reliable response timing unavailable. |
| X1–X11 | Passed for exercised Stage 04 matrix; limitations are stated in the Stage 04 and Stage 05 records. |
| X12 / N7 | Tuple predicate tested; actual human review remains pending. |
| N1–N3, N5 | Passed for documented exercised cases. |
| N4 | Unresolved: final reproducible Stage 05 JAR had 7/10 within the unchanged 2,000 ms limit. Prior passes remain historical. |
| Stage 06 documentation | Completed. This does not clear acceptance blockers or authorize Stage 07/release. |

No row above waives a requirement or substitutes documentation for an unperformed test or human review.
