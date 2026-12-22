# Proposed CLI contract

Working executable name **ef**. These are interface examples only. Run from a registered repository root. One tracked declaration and one active suite per fixture. Use the current full HEAD as target, never accept a caller-supplied tested SHA. Default human-readable output, optional --json on every command. No arbitrary test command strings, URLs or implicit network calls.

| Command | Inputs and effect | Success or blocking output |
| --- | --- | --- |
| ef init | Trusted Git root with store ignore rule. Register local identity, initialize empty store and create a starter tracked declaration only if explicitly requested with --write-template. | Repository alias, next action. Never overwrite user files. Commit the completed declaration before running tests. |
| ef run | Load declared suite and runner, allocate start, execute, record and evaluate that attempt. | Run ID, actual command and exit when known, cases, both SHAs, evidence reference and gate result. A failed test is retained. |
| ef import DIR | Validate a local directory containing a manifest and reports. No archives or execution. | Identical local replay returns unchanged. Unknown source quarantined and blocked as INVALID_EVIDENCE. Conflicts are preserved and blocked. |
| ef verify | Recompute the current decision read-only from local history and actual bytes. | Selected run, primary verdict, ordered findings and remedy. No test execution. |
| ef history | List attempts by descending local sequence, with optional --limit N between 1 and 100, default 20. | Scope, SHA, sequence, recorded outcome, interrupted states and conflicts. Historical labels confer no current eligibility. |
| ef gate | Evaluate the release candidate's test gate through the same current verification path. | Identical verdict and exit semantics to verify. No publishing, signing, review bypass or readiness claim. |
| ef export FILE | Evaluate current scope and write a redacted decision summary to a new file under the ignored export root. | Relative output name and decision. No raw XML, logs, environment, credentials or private links. The summary cannot be re-imported as proof. |

## Exit and output contract

| Code | Meaning |
| --- | --- |
| 0 | PASS for run, verify, gate and export. For init, history and import only, successful operation including identical replay. |
| 1 | Any gate block except UNAVAILABLE. Also rejected or conflicting evidence on import. Export can write a blocked summary and return 1. |
| 2 | Invocation error, invalid arguments, unsafe destination or overwrite request. No new attempt. |
| 3 | UNAVAILABLE or operational failure including inability to persist or export. Never claim success after an I/O error. |

Use one UTF-8 JSON object on stdout when requested, no console chatter. Operational diagnostics go to stderr without secrets. Include output version, operation, operation status, scope, target SHA, tested SHA, run ID, sequence, gate ALLOW or BLOCK, primary verdict, reasons, informational notes, expected and observed IDs and counts, raw runner exit when available and next action. Use explicit null for unknown or inapplicable facts. No gate fields implying approval for history or import. Output version and manifest version evolve independently. Only export allowlisted fields and sanitized aliases. Never copy arbitrary report messages.

**Fixed runner profile.** Prefer the reviewed local Maven Wrapper (mvnw.cmd on Windows) with -o -B -DfailIfNoTests=true test in a new isolated worktree. Record actual tokenized arguments. The fallback is a separately declared verified Maven profile with identical goals. The Windows command interpreter, when needed for a reviewed .cmd script, receives a fixed invocation, never interpolated user input. Reject arbitrary overrides. Default one run at a time, 120 seconds before timeout. Capture bounded stdout and stderr privately and stop the process tree on timeout. An interrupted attempt stays visible and blocks. A cache miss is a runner problem, not an assertion failure.

**Candidate handoff.** Export includes the requirement version, candidate SHA, run ID and policy digest. A manual review references exactly this tuple. Re-evaluation and a matching positive review are required for readiness. Superseded attempts and rejected reviews invalidate readiness. The CLI reports only test eligibility in the first milestone.
