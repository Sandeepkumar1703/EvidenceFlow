# Competition demonstration MVP policy

## Decision

This policy permits a public competition demonstration of VeriGate at a
reviewed source revision. It does not grant production certification or
release approval.

N4, N6/T19 and N7 are internal VeriGate qualification requirements. The
visible GeeksforGeeks Build with Codex page does not identify them as
organizer-mandated submission gates. This disposition does not replace
participant or reviewer evidence if an official invitation, form or
submission rules later require it.

## Demonstration eligibility

A competition demonstration candidate must have:

- a clean exact Git revision;
- 92 application test methods passing with zero failures, errors or skips;
- a fresh `run`, `verify`, `gate` and `history` result for the exact revision;
- an allowlisted, redacted export labeled `ALLOW_TEST_GATE_ONLY`;
- successful local demo and production environment checks;
- no private evidence, credentials or sensitive reports in public files;
- a live demo clearly labelled as synthetic and not as production certification;
- no public claim that N4, N6/T19 or N7 has passed.

## Deferred limitations

The following remain unresolved and must be displayed as limitations:

- N4/T18: warm latency may miss the two-second threshold;
- N6/T19: independent unaided usability assessment is deferred;
- N7: independent technical and release review is deferred;
- production certification: not granted;
- manual accessibility and Maven transitive dependency coverage: incomplete.

## Release boundary

Passing the demonstration evidence gate does not grant release approval.
The existing production service remains unchanged until separate release
requirements and owner authorization are satisfied.
