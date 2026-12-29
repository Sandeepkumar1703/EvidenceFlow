# Independent review worksheet

Application source `24d2d84c7cf65cca7b4db7cff6e3bebfe8ec2db1`. Inspect the [candidate dossier](candidate-validation.md) first. Earlier forms describe earlier candidates. This blank worksheet grants no approval. Keep completed notes and identities private.

## N6 / T19 — independent assessment required

The previous aggregate remains 11/12. Use the three separately prepared, locally retained cards with the [established protocol](n6-protocol.md). Use the new cards in place of the old examples. Do not send the protocol, worksheet, key or other cards to the participant beforehand.

- [ ] Confirm a new participant has never received EvidenceFlow help or coaching. Obtain consent to record observations privately. Do not collect identifying information in shared records.
- [ ] Show one card at a time in order. Start an independent stopwatch when fully visible. Ask exactly “In your own words, identify the target revision, tested revision, why this is blocked, and the next action.” Give no hints or AI assistance. Stop after their response. Record to 0.1 seconds. Keep responses verbatim in ignored storage.
- [ ] Compare each response against its source card after the assessment. Require exact full target and tested SHAs, all reasons and an appropriate next action. Record inaccuracies, assistance, timing and the comparison with the underlying reports privately. Only 12/12 unaided with each card at most 60 seconds qualifies. Untimed, assisted or incomplete attempts cannot pass. Preserve earlier outcomes.

## N7 — independent trace after restart

Review state PENDING. No participant, review decision or signature is supplied. The application run and the generated fixture runs have separate identities.

- [ ] Verify clean source, tree, exact JAR and five public asset digests against the dossier. Recompute hashes locally. Confirm all required case identities and inspect failures, skips and negative controls. Verify notice coverage, CI limitations, resource constraints, known races and recovery failures.
- [ ] Record application requirement and version ___, policy digest ___, application run reference ___, candidate artifact digest ___ and independent review reference ___. Inspect actual records. Do not substitute a fixture ID, a Git commit alone or a digest of this worksheet for a missing field.
- [ ] For each demonstrated fixture, restart from the retained local records in an isolated copy. Independently follow requirement ID/version, suite, target/tested SHA, run, policy hash, reports, verification result and review status. Recompute export and manifest digests. Test absent and mismatched links. Preserve a missing link as a blocker. Check contradictory imports, quarantine and changed inputs. An optional session origin is not a required identity.
- [ ] Compare the recorded FEE-1 example with the application candidate. The example tests a generated fee rule. It cannot supply application-level approval. Verify the engine's simple-method profile limitation and keep native matching blocked until a supported, complete, exact application record exists.
- [ ] Verify the exact requirement, candidate, run and policy tuple before signing. Recheck after any candidate change. Record findings ___, review date ___, private reviewer reference ___, independent determination ___ and rationale ___. Record owner authorization separately. Never infer approval from a passing test gate.

[Manual checks and publication steps](owner-checklist.md)
