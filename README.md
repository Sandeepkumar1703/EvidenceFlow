# EvidenceFlow

**Local-first test evidence for exact Git revisions.** EvidenceFlow checks whether a declared JUnit suite actually ran and passed on the current clean commit. A green result for one commit does not carry forward to a different commit.

The CLI provides seven operations: `init`, `run`, `verify`, `gate`, `history`, `import` and `export`. A PASS means **ALLOW_TEST_GATE_ONLY**. It is not a security certification, complete test coverage, human release approval or deployment authorization.

## Start here

- [Developer and reviewer guide](docs/06-document/README.md): setup, quick start, CLI, evidence lifecycle, examples, known limits and release prerequisites.
- [Stage 03 build and toolchain record](docs/03-build/README.md)
- [Stage 04 actual test results](docs/04-test/README.md)
- [Stage 05 engineering review](docs/05-review/README.md)
- [Current requirements traceability](docs/06-document/traceability.md)
- [Sanitized Codex lifecycle evidence](codex-evidence/README.md)

## Current status

Stages 01–06 (Understand, Plan, Build, Test, Review and Document) have been completed as work stages. Acceptance is not fully satisfied: N4 is unresolved on the reviewed artifact, N6/T19 failed, N7 human release review is pending, and documented race and dependency-review limitations remain. Stage 07 Ship has not started. See the [current traceability](docs/06-document/traceability.md); do not treat historical passes as current approval.

The supported development baseline recorded for the Windows x64 project environment is Temurin JDK 21.0.13.1+2, Maven 3.10.3, the committed Maven Wrapper, Git and a populated local Maven cache. Follow the [setup guide](docs/06-document/README.md#installation-and-setup). Review a fixture before executing its build: Maven tests run with the user's local permissions and are not sandboxed.

## Project purpose and record

This is a solo local project for the GeeksforGeeks Build with Codex challenge. The product addresses one question: “Which exact revision does this test evidence support?” Architecture, decision, manifest and threat-model details remain in the [approved Stage 02 plan](docs/02-plan/README.md). Historical execution evidence, including failures, remains in the Stage 03–05 reports; the documentation stage does not rewrite it.
