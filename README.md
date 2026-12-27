# EvidenceFlow

**Working name · Stage 03 Build closed · Stage 04 Test authorized**

A developer runs tests, edits the code and commits again. Which revision does the green report describe? EvidenceFlow checks actual JUnit evidence for a declared suite on the current clean Git revision. A previous pass stays in local history. A new revision needs its own run.

See [Windows setup and CLI usage](docs/03-build/README.md) and the [actual parcel experiment](docs/03-build/experiment.md). The seven local operations are ef init, ef run, ef import, ef verify, ef history, ef gate and ef export. Use only trusted, reviewed Maven fixtures. A PASS covers the declared test policy only.

History, import and export are implemented. Stage 03 closes with the B01–B09 implementation evidence and measured N4 result; the complete Stage 04 test gate remains in progress. Export records test-gate facts and a revision-bound review template; it leaves manual review pending and never grants release approval. Spring Boot, React, PostgreSQL and Docker runtime remain deferred. See the [Stage 03 traceability and test baseline](docs/03-build/traceability.md).

## Project record

Solo entry for the GeeksforGeeks Build with Codex One-Month Challenge. Workshop 20 December 2026, project start 22 December 2026, target submission 18 January 2027. Dates and judging weights come from the owner's brief.

| Read | Purpose |
| --- | --- |
| [Stage 01 summary](docs/01-understand/summary.md) | Findings, constraints, Git state and approval questions |
| [Product brief](docs/01-understand/brief.md) | Users, journeys, scope, assumptions and risks |
| [Research](docs/01-understand/research.md) | Competitor evidence and limits of the differentiation claim |
| [Acceptance specification](docs/01-understand/acceptance.md) | Requirements, decision rules, future experiment and measures |
| [Stage 02 plan](docs/02-plan/README.md) | Architecture, decisions, threats, CLI, tests, backlog and approvals |
| [Toolchain readiness](docs/02-plan/toolchain.md) | Read-only investigation and recommended setup |
| [Development evidence](codex-evidence/README.md) | Eight stages, private capture and sanitized records |
| [Agent instructions](AGENTS.md) | Stage boundaries and evidence responsibilities |

A session record documents development. Only an eligible test execution can satisfy the test gate.
