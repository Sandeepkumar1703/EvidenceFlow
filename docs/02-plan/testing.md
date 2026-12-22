# Test strategy and traceability

**Future work only.** No project build, test fixture or simulated result is included. The [acceptance specification](../01-understand/acceptance.md) supplies F, E, X and N IDs. The [decision table](decisions.md) supplies the refined vocabulary. Every row below describes an expected oracle, never a result.

## Real demonstration

Use a separate temporary local Git repository with the reviewed wrapper, root POM, ignored target and store, tracked requirement and fixed JUnit Jupiter 5 cases. Build a small parcel fee rule using integer units. For nonnegative weights the fee is 500 through 1,000 g inclusive and 800 above it. Reject negative weight. Require named tests for negative, 999, 1,000 and 1,001 g. Keep these tests and the suite definition fixed across all four commits. No network after prefetch.

| Step | Change and action | Independent observation required |
| --- | --- | --- |
| E1 · A | Commit baseline and run the actual Maven suite via the CLI. | Compare full Git HEAD and clean states with capture. Retain raw exit, four executed IDs and XML. Expect PASS. |
| E2 · B | Refactor production code to extract a named threshold and separate the band calculation. Commit without running tests. | Verify and gate before any new execution. Expect STALE with tested A and target B. Old history intact. |
| E3 · B | Execute the same suite. | Record the actual verdict. Expect PASS for an equivalent refactor. Investigate rather than conceal any other outcome. |
| E4 · C | Change the inclusive boundary to exclusive in production and commit. Verify stale first, then run. | Require the 1,000 g assertion to fail in real XML, nonzero Maven exit and FAILED. Setup failure or an unrelated error does not count. |
| E5 · D | Restore correct production behavior, commit and check before and after rerunning. | STALE then fresh PASS. D must have its own SHA even if its tree matches B. Retain the C failure and demonstrate it in history. |

Save the actual commit log, independent Git checks, tool versions, timestamps, commands and exit codes, manifests, raw reports, digest checks, gate output, redacted export and any corrections. Use distinct temporary stores for destructive negative controls. Never rewrite the original demonstration evidence. Stop on a discrepancy and record the cause.

## Requirement-to-test matrix

Each ID denotes a future test family. Exercise each listed variant individually against a fresh control. For malformed-content tests use correctly fingerprinted invalid input to reach parsing. Change bytes after sealing only when testing integrity precedence.

| ID | Refs | Positive control | Negative control and oracle |
| --- | --- | --- | --- |
| T01 | F1 F2 X1 | Registered repository, full current SHA, declared scope | Unborn HEAD → UNAVAILABLE. Wrong identity or abbreviated SHA → INVALID_EVIDENCE. No attempts → MISSING |
| T02 | F2 F3 E1 E2 E3 X7 X11 | Same clean SHA on another branch remains PASS | New SHA, rewritten identical tree or copied prior output cannot transfer a pass. Only old starts → STALE |
| T03 | F2 X2 X3 | Both trees remain stable | Stage, modify or add source, switch HEAD or detect runner drift → DIRTY_WORKTREE |
| T04 | F1 F3 X10 | Matching declaration, command and build and runtime digests | Valid historical config differs → STALE. Unauthorized selector or inconsistent claim → INVALID_EVIDENCE |
| T05 | F4 X4 | Exact bytes and inventory validate | Edit one byte, delete a sealed report, change manifest or add report → INTEGRITY_FAILURE. Do not parse altered bytes |
| T06 | F5 X5 | Every required ID once, totals derived correctly | Zero, missing, substituted or extra cases on exit zero → INCOMPLETE. Empty required declaration → INVALID_EVIDENCE |
| T07 | F5 X5 | Explicit optional absence and optional skip allowed | Required skip → INCOMPLETE. Optional failure → FAILED. Overlap or implicit optional declaration → INVALID_EVIDENCE |
| T08 | F1 F4 X1 X7 | Supported complete v1 record and trusted local events | Unsupported version, duplicate key, bad time, missing field, unknown source or invented local ID → INVALID_EVIDENCE |
| T09 | F6 F7 X6 | Identical replay returns unchanged count and order | Same ID with other bytes or duplicate sequence → CONFLICTING_EVIDENCE. Older replay cannot unblock latest failure |
| T10 | F4 F5 X9 | Real pinned Surefire XML at allowed limits | Broken XML, limit plus one, duplicate case, inconsistent totals or unknown outcome → INVALID_EVIDENCE |
| T11 | F4 N5 | Ordinary document passes with hardened parser | Harmless isolated DOCTYPE and entity fixtures rejected with no resolver access. Unsupported secure control → UNAVAILABLE |
| T12 | F4 N5 | Local regular file inside store | Parent, absolute, UNC, alternate stream, link or alias → INVALID_EVIDENCE before outside read |
| T13 | F8 N5 | Redacted export has only allowed fields | Synthetic private markers in diagnostics absent from stdout, stderr and exports. Refuse overwriting files |
| T14 | F3 F6 X8 | New distinct successful run restores eligibility after failure | Pass then fail → FAILED. Pass then crash or timeout → INCOMPLETE. Active lock → UNAVAILABLE |
| T15 | F3 F8 E4 E5 X9 | Fixed approved command, actual zero exit and recovered PASS | Assertion, test error or completed nonzero with green XML → FAILED with distinct reasons. Reject command overrides. Missing tool → UNAVAILABLE |
| T16 | F8 N1 N2 | Ten fixed evaluations across restart match, JSON and text agree | Permute inputs, repeat import and vary clock. Verify every combined case and all precedence pairs with independently observable findings |
| T17 | F8 F9 N7 X12 | Release gate matches verify. Review matches exact exported tuple | Missing, rejected or superseded review prevents manual readiness. PASS alone cannot authorize release |
| T18 | N3 N4 | Cached offline sequence and warm verification under budgets | Missing cache prevents success. Record any budget breach separately from test verdict |
| T19 | F8 N6 | Reviewer identifies four requested facts within target | Record each missed fact or timeout across stale, incomplete and failed cases versus existing reports |
| T20 | F8 N1 | All seven commands with valid arguments including history across restart | Missing arguments, unsafe output, unavailable store and blocked evaluation exercise codes 2, 3 and 1 respectively. No partial success |

## Execution layers and measurement

- Unit tests cover set equations, config and byte fingerprints, policy, ordering, classification and reason sorting. Generate pairwise decision combinations at the pure evaluator boundary without implying those combinations can all be observed from corrupted bytes.
- Integration tests use throwaway real Git repositories, separate worktrees, actual local Maven processes and JUnit reports. Test crash recovery, lock contention, no working-tree damage and no reuse across unrelated repositories. Run CLI tests as subprocesses, capturing stdout, stderr, JSON, exit and filesystem effects.
- Security regressions use benign local sentinel files and a deny-all resolver with access counters. Verify bounded rejection at each limit, no external access and no secret reflection. No real credentials, hostile repository execution or outbound requests.
- For N4 use a fixed maximum 100-case, 1 MiB report set. Measure cold launch separately. After one warm-up, time ten full CLI verifications including Git checks with a monotonic stopwatch, recording all samples and maximum. Target each at most 2 seconds. Sample verifier working set at 50 ms intervals plus OS-reported peak where available. Target at most 512 MiB for the verifier. Report measurement gaps, runner and child costs separately on the owner's 8 GB laptop.
- Acceptance requires E1–E5 and X1–X11, all meaningful variants and zero false allows, then X12 for the review handoff. Run the documented demonstration from a fresh local setup. Preserve failed attempts and mark unperformed reviews and measurements pending.
