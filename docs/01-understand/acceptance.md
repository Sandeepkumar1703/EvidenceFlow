# Verification requirements and acceptance criteria

**Proposed behavior only.** No fixture, commit, test, benchmark or verdict was produced in Stage 01. A through D are scenario labels. Replace them with independently observed full Git object IDs during the future experiment.

## Functional requirements

| ID | Observable contract |
| --- | --- |
| F1 · Scope | Identify the repository, requirement ID and version, named suite, policy version, allowed invocation and non-empty expected set of unique class/method IDs before the run. Persist a fingerprint of this definition. Never derive expectations from the report being evaluated. |
| F2 · Revision | Resolve the target and tested commit from Git in the identified repository. For the first milestone target the current checkout. Observe the full commit and porcelain status with all non-ignored untracked files before and after execution and at verification. Require a stable clean checkout. A branch name or an operator-entered SHA is insufficient. |
| F3 · Execution | Start an identifiable attempt before invoking real JUnit 5 via Maven Surefire. Retain a local monotonic attempt number, unique run ID, invocation, runner/tool versions, timestamps with zones, elapsed time, exit outcome and newly generated XML from a fresh output location. Prevent leftover reports or concurrent runs from supplying evidence. |
| F4 · Integrity | Retain the report inventory, byte sizes and SHA-256 digests at capture. Bind these to the run, scope and revision in a retained record. Recheck the inventory and digests before trusting parsed results. A changed, missing or extra report blocks. Standalone XML or an assistant claim cannot create a qualifying run. |
| F5 · Completeness | Compare individual case identities with F1. Reconcile totals, failure, error and skip counts with parsed outcomes. Require an exact non-empty set, one completed passing outcome per ID, zero skips, failures or errors and exit zero. Reject unsupported, ambiguous, filtered or partial evidence. |
| F6 · History | Retain local attempts across restarts. For the same repository, requirement and suite, evaluate the newest started attempt for the target revision. Compare the active definition to that attempt. Never search backward for a pass after a newer block. Order by capture sequence, never import time or file timestamps. |
| F7 · Import | Re-reading an identical run ID and content is a no-op. A conflicting reuse is flagged and blocked without replacing the original. An unknown external import stays unverified. Rerunning identical tests creates a distinct attempt. |
| F8 · Explain | Return ALLOW only for PASS. Otherwise return BLOCK, stable reason codes, requested and observed revisions, run identity if known, expected versus observed outcomes and corrective action. Present the same decision in text and structured output. Missing values stay explicit. |
| F9 · Handoff | Link an optional sanitized session alias and a manual review to the requirement, revision and run. A candidate is ready only if a fresh evaluation passes and the approval matches the same requirement version, candidate SHA, policy and run. A rejection or missing approval prevents readiness. No automatic release or publish. |

## How to decide

First reject an unresolved repository or target (UNVERIFIED) and a dirty verification checkout (DIRTY). Select as in F6. If there is no target attempt, report STALE when only other revisions exist for this scope, otherwise MISSING. Identify the last relevant historical run separately. Returning to a previously tested clean SHA may reuse its valid latest run under unchanged policy. There is no time-based expiry in this proposal.

For a selected attempt, apply the following checks in order. Report secondary reasons when reliable. Stop parsing untrusted bytes on integrity failure. In every blocking case retain the prior history.

| Condition in order | Primary block code | Recovery |
| --- | --- | --- |
| Unknown or conflicting identity, provenance, ordering or scope | UNVERIFIED | Resolve conflict or establish a new trusted capture |
| Dirty during capture or observed HEAD drift | UNSTABLE | Restore a clean checkout and rerun |
| Definition or allowed invocation changed | POLICY_CHANGED | Run the declared suite under the current definition |
| Attempt unfinished, no reports generated or process could not start | INCOMPLETE | Diagnose runner and rerun |
| Recorded inventory or bytes differ | ALTERED | Preserve discrepancy and capture a new run |
| Malformed XML, inconsistent totals or ambiguous duplicate IDs | INVALID | Correct reporting and rerun |
| Reported failure/error or nonzero runner exit | FAILED | Distinguish test failure from runner failure in details, fix cause and rerun |
| Skips, empty, missing or unexpected cases | INCOMPLETE | Execute the full declared suite |

No matching block and all F1–F8 checks satisfied gives PASS. The test gate and candidate readiness in F9 are separate. A review cannot override a blocked test gate.

## Future experiment · core sequence

Use one small trusted repository with a fixed requirement, at least two named, non-parameterized JUnit 5 tests and a controlled change that one of them detects. Keep the expected suite unchanged during the sequence. Independently record Git HEAD, status, actual command, process exit, raw reports, counts, digests, run ID and gate output for each execution. Keep generated evidence out of the tracked inputs.

| Step | Action | Required observation |
| --- | --- | --- |
| E1 | Commit baseline A. Execute actual tests on clean A. | A agrees with independent Git output before and after. Both or all required tests executed and passed. PASS / ALLOW on A. |
| E2 | Change production source without breaking behavior. Commit B. Verify before running anything on B. | B differs from A. Show target B and tested A, STALE / BLOCK. Historical A remains a pass. |
| E3 | Run the same full suite on clean B. | New attempt bound to B. PASS / ALLOW only after verifying the B evidence. Replaying A cannot replace B. |
| E4 | Commit a controlled production regression as C. Run unchanged tests. | Previous evidence is stale before the run. The intended assertion fails on C, with corresponding JUnit failure and unsuccessful process result. FAILED / BLOCK on C. A build setup error does not demonstrate the regression. |
| E5 | Correct the production bug and commit D. Verify before and after rerunning. | Block before fresh evidence. PASS / ALLOW only after a complete green D run. Reports from C and its blocked verdict remain inspectable. |

## Future challenge cases

Exercise each variation independently against a known control. Where a case targets one rule, keep all earlier checks satisfied. For subset and skip cases capture the deficient execution directly, without editing a good report.

| ID | Variation | Expected result |
| --- | --- | --- |
| X1 | No commit or wrong repository / no matching evidence on any revision | UNVERIFIED / MISSING respectively, both block |
| X2 | Staged, unstaged or untracked source before verification, including after a valid pass | DIRTY and block until clean. No qualifying dirty capture. |
| X3 | A capture observation detects HEAD drift or a dirty checkout during execution | UNSTABLE even if clean again at later verification |
| X4 | Change one XML byte, delete a recorded file or add an unrecorded report | ALTERED on each, even when visible counts look good |
| X5 | Zero tests, one skipped, missing class or wrong test substituted with same total | INCOMPLETE for each otherwise valid zero-exit run |
| X6 | Duplicate an import, replay an older pass, then reuse an ID with changed content | Identical import leaves history count, order and verdict unchanged. Conflict is UNVERIFIED. No overwrite. |
| X7 | Copy old XML into the output area or attach it with a new SHA | A clean capture isolates old bytes. No new execution means no eligible pass. Unbound import is UNVERIFIED. |
| X8 | Same SHA has a pass then a failing run, or an interrupted newer attempt | FAILED or INCOMPLETE respectively. No fallback. A subsequent full passing execution may recover. |
| X9 | Malformed report, duplicate case ID, inconsistent counts / exit nonzero with green reports | INVALID for the first three. FAILED with runner detail for the last. |
| X10 | Revise required IDs or allowed command without changing HEAD | POLICY_CHANGED. Re-evaluate only with matching fresh evidence. |
| X11 | Switch branches at identical SHA, then rewrite to a distinct SHA with identical files | Same clean SHA and scope remain eligible. New SHA is STALE without its own evidence. |
| X12 | Approve a passing run, then change candidate SHA, supersede run or reject review | Only the original matching approval with a still-current pass qualifies. Old approval cannot transfer. |

## Non-functional requirements and success measures

All thresholds are proposed acceptance targets with no observed performance yet.

| ID | Acceptance target | Measurement |
| --- | --- | --- |
| N1 · Correctness | All five core steps and all variants X1–X11 meet expectations, zero incorrect ALLOW decisions. X12 also required for the MVP. | Save independent observations and compare each output to its row, counting missing observations as unverified. |
| N2 · Determinism | 10 of 10 evaluations of fixed inputs including after restart yield identical decision, reason, selected run and counts. | Compare structured fields excluding observation time. Verify a duplicate adds zero attempts. |
| N3 · Local operation | Complete the sequence offline after dependency provisioning, with no mandatory service, cloud account or model call. | Disable network for the demonstration and record dependencies and outcomes. |
| N4 · Resource budget | For a retained run of up to 100 cases and 1 MiB XML, target at most 2 seconds per verification across 10 warm invocations and at most 512 MiB verifier peak working set. | On the owner laptop record wall time including Git and report checks, and sampled process memory. Measure test runner and cold startup separately. |
| N5 · Privacy and safe input | Zero private identifiers, raw transcripts, credentials or absolute home paths in the reviewed export. Reject external XML entities, path escapes and oversized inputs. | Inspect exports against an allowlist and exercise benign invalid fixtures under explicit size limits. |
| N6 · Explainability | A reviewer can correctly identify target revision, tested revision, blocking reason and next action in each of three handoffs within 60 seconds each. | Time a stale, incomplete and failed example without verbal hints. Record errors and compare with existing reports. |
| N7 · Traceability | Every demonstrated candidate links to one exact requirement version, SHA, run and review, with optional session origin labeled. | Follow each reference after restart. Missing required links block readiness. |
