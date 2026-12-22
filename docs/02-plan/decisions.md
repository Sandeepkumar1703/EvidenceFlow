# Gate decision table

One primary verdict, zero or more secondary findings and one boolean gate. Only PASS allows. Eligibility is scoped to the local repository, requirement, suite and current clean commit. It says nothing about untested behavior, deployment safety, independent authenticity or human release approval.

## Selection before evaluation

1. Resolve the registered repository, HEAD, status, active declaration and available toolchain under the store lock. Reject unknown identity or missing observations. Use stable requirement ID and suite ID as lookup keys. Compare versions and fingerprints **after** selection to avoid hiding a superseding attempt.
2. Read the local event chain for that scope. Ignore quarantined external submissions for selection. Validate order, unique identities and completion links. An identical replay leaves order unchanged. Two real attempts with different IDs are ordered history, even when outcomes disagree.
3. Select the highest locally allocated START sequence for this exact SHA. A newer incomplete or failed attempt on this SHA supersedes a pass. Later activity on another SHA cannot supersede this one. With no match, report STALE if the scope has other-revision starts, otherwise MISSING. Show the latest historical reference separately. No age expiry. A return to an identical clean SHA may reuse the current valid run.
4. Check the selected attempt and applicable conflicts. A conflicting duplicate of a known ID creates a local conflict marker against that attempt, never a new successful run. Preserve both copies separately. A fresh trusted attempt may supersede an attempt-specific conflict. A broken global sequence or repository binding needs explicit reconciliation. Do not silently repair history.
5. Collect independently observable reasons, sorted by the table, then stable reason code and case/path in ASCII order. Emit a primary verdict from the first applicable row. Never infer results from unreadable, oversized or changed bytes. Unknowns due to another block stay unknown. A dirty checkout alone, for example, is not evidence of failed tests.

| Priority | Verdict | Trigger | Next action |
| --- | --- | --- | --- |
| 1 | UNAVAILABLE | No Git/HEAD, unreadable store, missing required tool, unsafe lock state, failed observation or unsupported secure parser controls | Restore prerequisites and retry |
| 2 | CONFLICTING_EVIDENCE | Different payload for a known ID, duplicate sequence, contradictory terminal records or ambiguous binding | Inspect the conflict and obtain a trusted run |
| 3 | INTEGRITY_FAILURE | Sealed manifest or inventory entry missing, added report, byte size or SHA-256 mismatch against retained record | Preserve discrepancy and recapture |
| 4 | INVALID_EVIDENCE | Unsupported schema, unsafe path/XML, invalid policy, wrong identity, false provenance, duplicate case, inconsistent totals or structurally invalid claims | Correct inputs and rerun locally |
| 5 | DIRTY_WORKTREE | Any observed dirty source or runner, or HEAD changed across capture, even if later restored | Stabilize and clean before rerun |
| 6 | STALE | Only different-SHA evidence exists, or a formerly valid declaration, invocation profile, build or toolchain differs from current inputs | Execute against current inputs |
| 7 | MISSING | No local attempt in the requested scope | Run the declared suite |
| 8 | FAILED | Trustworthy assertion failure or test error, or completed process with nonzero exit | Distinguish TEST_FAILURE, TEST_ERROR and RUNNER_FAILURE. Inspect and correct cause |
| 9 | INCOMPLETE | Unfinished or timed-out run, no fresh reports, zero executed cases, missing or skipped required ID, or undeclared extra case | Execute the entire declared suite |
| 10 | PASS | Latest matching trusted attempt, all checks satisfied, exit zero, every required case passed exactly once and no failing optional case | Allow this test gate only |

Use specific reasons within each row. Missing report after sealing is an integrity violation. A clean run that generated no report is incomplete. An absent required field in a supplied manifest is invalid. A START with no terminal record after lock recovery is incomplete. Failure to start because Maven is absent is unavailable. An interrupted process has no fabricated exit. A completed Maven build failure with no XML is FAILED with RUNNER_FAILURE and INCOMPLETE details, never a proven assertion failure.

**Combined cases.** A failure with a skipped required test yields FAILED plus INCOMPLETE. Dirty B with only A yields DIRTY_WORKTREE plus STALE. Altered XML with dirty input yields INTEGRITY_FAILURE plus DIRTY_WORKTREE, with no inferred assertion result. An unavailable tool and an independently established conflict yield UNAVAILABLE plus CONFLICTING_EVIDENCE. Optional omissions under the explicit policy are notes only.

**Stage 01 crosswalk.** DIRTY and UNSTABLE become DIRTY_WORKTREE. ALTERED becomes INTEGRITY_FAILURE. POLICY_CHANGED becomes STALE when the old declaration was valid. INVALID becomes INVALID_EVIDENCE. Split UNVERIFIED into availability, invalid provenance and identity conflicts. Retain PASS, MISSING, STALE, FAILED and INCOMPLETE with the above clarifications. These terms govern the planned CLI and tests.
