# EvidenceFlow 0.1.0 — local release notes

**Candidate source:** `c770d91f411d03ac5bffa620a4d3dc42df1d3ca7`<br>
**Local artifact:** `target/release-candidate/ef-0.1.0.jar`<br>
**SHA-256:** `BD26A3280C95614894CD8E7F65434E7BBA8AF5F5795DF6F323232D739251316B`<br>
**Size:** 3,546,582 bytes. The checksum is in `target/release-candidate/ef-0.1.0.jar.sha256`.

This local candidate packages the Java 21 CLI for exact-revision Maven/JUnit evidence. It includes seven operations: initialize, run, verify, gate, history, import and export. Test eligibility is separate from manual review and release approval. No runtime service, database or network endpoint is included.

## Verified in this candidate

- Clean detached-worktree offline `verify`: 50 tests passed, zero failures/errors/skips.
- Independent clean-worktree rebuild matched this JAR SHA-256.
- Fresh local fixture smoke: init, run, verify, gate, history, export and identical import replay worked; the four declared parcel tests passed on the tested revision. Export remained `ALLOW_TEST_GATE_ONLY`, manual review `PENDING`, release approval `NOT_GRANTED`.
- All seven help routes returned 0; `java -jar ef-0.1.0.jar --help` returned 0.

## Known issues and release state

- N4 is unresolved: only 7/10 verifier runs met the 2,000 ms threshold. The threshold was not changed.
- N6/T19 failed; no independent unaided human result or reliable timing exists.
- N7 human release review is pending.
- Race coverage, power-loss behavior, child-process memory and current dependency vulnerability status remain limited/unverified.
- The application repository has no selected source license. Several local dependency POMs omit license declarations. Review the exact redistribution notices before any external release.
- Maven Shade emits module and overlapping resource warnings. No current online advisory scan was run.

This is a local engineering candidate, **not an approved release**. No public package, GitHub push, deployment, competition submission or upload is authorized.
