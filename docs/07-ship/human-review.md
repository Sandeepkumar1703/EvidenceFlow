# Owner review | 5dbfdae

**Release approval NOT_GRANTED. N6/T19 unresolved at 11/12. N7 pending.** No new participant or reviewer decisions have been recorded.

## What to do next

1. Arrange an independent N6 session. Use the private assessment folder for this run. Show the three new cards separately in numbered order. Keep the key and observation sheet out of view. Use the [established procedure](n6-protocol.md) with these cards replacing its historical examples. Confirm no prior help. Obtain consent and record only in private storage.
2. Ask exactly “In your own words, identify the target revision, tested revision, why this is blocked, and the next action.” Start a stopwatch when each card is fully visible. Stop on completion. Record actual time to 0.1 seconds and the verbatim response. Give no hints or AI assistance. Score the exact full target and tested commit IDs, every blocking reason, and the appropriate next action. Only an unaided 12/12 with each card at most 60 seconds qualifies. Preserve failures and share only aggregate results.
3. Have a qualified human independently check the N7 chain below. Do not treat software-generated PASS or automated readback as a human decision.
4. Complete the [manual accessibility and publication checklist](owner-checklist.md). Resolve N4 and any new failures. Review the local transformed repository separately before requesting any remote action. Confirm organizer eligibility and deadline. The owner-selected target is 31 December 2026 at 19:43 IST.

## N7 independent review after restart

Use a trusted local copy of the application checkout with the original retained registration. A copied store bound to another Git directory cannot establish acceptance. Keep full IDs in the private review packet.

- [ ] Confirm application commit `5dbfdaedc67c29c66a73ddb5be3a1443c4b8a4b1` and clean checkout. Compare the tree and rebuilt JAR digest with the [dossier](native-validation.md). Verify the scope EVIDENCEFLOW-APPLICATION, version 1, suite ef-junit and all 61 required identities, including eleven distinct indexed invocations.
- [ ] From the private N7-application.json, compare run identity ___, policy digest ___, manifest digest ___, report hashes ___ and export digest ___. Independently inspect start and completion receipts, both clean snapshots, test outcomes, toolchain configuration and elapsed time. Recompute checksums from the files. A summary alone is insufficient.
- [ ] Restart the CLI with the recorded toolchain and run verify, gate and history with JSON output. Compare target, tested revision, selected run and policy. The exported review must remain PENDING until the human decision exists. Check that missing links, a different candidate or a changed policy cannot inherit approval.
- [ ] Review the independently retained passing and failed fee-rule fixture exports. Confirm their distinct targets, requirements, suites, policies, runs, digests and pending decisions. These fixtures do not supply application evidence.
- [ ] Inspect negative cases, import quarantine, export controls, worker cleanup risks, sampling limits, license notices, privacy redactions and unresolved gates. Confirm the current branch and the sanitized publication candidate have different Git identities. Require re-verification for any transformed release candidate.
- [ ] Record private reviewer reference ___, date/time ___, observed discrepancies ___, decision ___, rationale ___ and separate owner release authorization ___. Leave unknown or unperformed checks open.
