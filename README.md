# EvidenceFlow

**Working name · Stage 02 Plan complete · Awaiting Build authorization**

A developer runs tests, edits the code and commits again. Which revision does the green report describe? EvidenceFlow is a proposed local tool that would answer this question for a specific requirement and test suite. It would retain the earlier pass as history and block the new revision until it has qualifying evidence of its own.

The approved first milestone is a local Java 21 CLI with Maven and JUnit 5. Only a complete passing required suite on the same clean revision can qualify. The [planning record](docs/02-plan/README.md) specifies evidence, failure handling and the future A–D experiment. There is no application to run yet. Spring Boot, React, PostgreSQL and Docker runtime remain deferred.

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

A session record documents how the project was developed. Only an actual, qualifying test execution could satisfy the proposed test gate.
