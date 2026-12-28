# EvidenceFlow

See the [current acceptance matrix](docs/08-automate/README.md) and [candidate validation](codex-evidence/08-automate/2026-12-28-02.md). Warm N4 failed at 4/10 on 8d48dc6. N6/T19 scored 11/12. Release remains blocked.

**Local-first test evidence for exact Git revisions.** EvidenceFlow checks whether a declared JUnit suite actually ran and passed on the current clean commit. A green result for one commit does not carry forward to a different commit.

The CLI provides seven operations: `init`, `run`, `verify`, `gate`, `history`, `import` and `export`. A PASS means **ALLOW_TEST_GATE_ONLY**. It is not a security certification, complete test coverage, human release approval or deployment authorization.

## Start here

- [Developer and reviewer guide](docs/06-document/README.md): setup, quick start, CLI, evidence lifecycle, examples, known limits and release prerequisites.
- [Stage 03 build and toolchain record](docs/03-build/README.md)
- [Stage 04 actual test results](docs/04-test/README.md)
- [Stage 05 engineering review](docs/05-review/README.md)
- [Current requirements traceability](docs/06-document/traceability.md)
- [Stage 07 local candidate and release decision](docs/07-ship/README.md)
- [Sanitized Codex lifecycle evidence](codex-evidence/README.md)

## Current status

All eight lifecycle stages have local records. Release is withheld. The source license is Apache-2.0. N6/T19 remains unresolved and N7 is pending. Earlier reports describe their own artifacts. Performance results apply only to the measured build.

The supported development baseline recorded for the Windows x64 project environment is Temurin JDK 21.0.13.1+2, Maven 3.10.3, the committed Maven Wrapper, Git and a populated local Maven cache. Follow the [setup guide](docs/06-document/README.md#installation-and-setup). Review a fixture before executing its build: Maven tests run with the user's local permissions and are not sandboxed.

## Project purpose and record

This is a solo local project for the GeeksforGeeks Build with Codex challenge. The product addresses one question: “Which exact revision does this test evidence support?” Architecture, decision, manifest and threat-model details remain in the [approved Stage 02 plan](docs/02-plan/README.md). Historical execution evidence, including failures, remains in the Stage 03–05 reports; the documentation stage does not rewrite it.

## License

Original EvidenceFlow code and documentation are licensed under the [Apache License 2.0](LICENSE). Third-party components retain their own terms. See the [attribution index](NOTICE) and [original dependency texts](third-party/). The Maven wrapper retains its upstream headers. This license does not grant rights in private evidence or participant data.
