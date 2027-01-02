# VeriGate submission worksheet · 2 January 2027

**DRAFT. Release and independent assessments remain open.** These descriptions reflect the hosted baseline unless explicitly marked as a candidate feature.

## Project answer

VeriGate helps developers and QA reviewers check whether Maven Surefire evidence supports a specific Git revision. It compares a revision-linked manifest, SHA-256 hashes, JUnit outcomes and an explicit list of required tests. A reviewer can see missing, skipped, failed and undeclared cases, check required execution coverage and download a JSON report. The application distinguishes internally consistent uploads from independently authenticated execution. The demonstration uses nine synthetic scenarios and the same Java verification engine.

- [Production workspace](https://verigate-production.onrender.com/) supports project verification. No registration or pairing code is required.
- [Interactive demo](https://evidenceflow-9onp.onrender.com/) supports synthetic checks and project review.
- [User guide](../08-automate/project-review.md) and [release operations](../08-automate/verigate-release.md).
- Repository field blocked. The original history contains assessment material with unresolved permission. Do not share that history or change visibility to satisfy the public repository field.
- The local 0.1.2 candidate adds named observed identities, expands test details in the UI and updates bookmark handling. Only use that claim for a live deployment after confirming the digest and browser results.

## Stage map

| Stage | Evidence and boundary |
| --- | --- |
| 01 Understand | Problem, target users and acceptance criteria in the brief and requirements. |
| 02 Plan | Architecture, policy decision table and test plan. |
| 03 Build | Java verifier and frontend implementation records. The upload path uses the existing strict parser and outcome logic. |
| 04 Test | JUnit results, negative cases, upload, synthetic demo and browser checks. Technical tests do not substitute for human review. |
| 05 Review | Security, privacy and traceability records. Trust and manual review limitations remain. |
| 06 Document | Project workflow, release guide and application scope. |
| 07 Ship | Historical qualification, owner checklist and deployment evidence. Approval withheld. |
| 08 Automate | Local release automation and manually triggered validation workflow. Hosted results for historical versions cannot qualify the candidate. |

## Submission checks

The [organizer form](https://docs.google.com/forms/d/e/1FAIpQLScmhNGybHj5MBDIqfYy_u_bZWBR7xec9_VbiInaSVbRYESVjg/viewform) displayed a Submit control on 1 January 2027. It states a one-month window after the workshop and requests a public repository, a live URL or runnable release, and a Codex evidence pack. Workshop attendance was reported as 20 December 2026. The earlier 31 December submission target passed. No separate extension or eligibility decision is established by a visible button. Confirm eligibility directly.

The form described one supported file up to 10 MB and requested all conversations, replies and usage details. This archive contains curated summaries, not the complete private conversation record. Confirm whether ZIP, redacted summaries and a private review path are acceptable. Never upload raw session logs, individual assessment material or private project evidence to fill gaps. Confirm any separate public-post requirement. Obtain final owner approval before submission.

## Human gates

- N6/T19 remains at the historical 11/12. Obtain consent from a new independent, unexposed participant. Present fresh cards one at a time without hints. Time each using a separate stopwatch. Record their exact answers privately. Require 12/12 and at most 60 seconds per card. Preserve prior failures.
- N7 remains pending. A technically qualified independent reviewer must check the exact source and tested SHAs, clean state, suite declaration, actual XML outcomes, hashes, blocking reasons and release scope. Bind findings, reviewer decision and date to the reviewed artifacts. Earlier dossiers must be refreshed for a new revision.
- Automated accessibility checks do not establish current screen reader announcements, contrast-theme usability or full accessibility conformance. Record only actual observations tied to the reviewed build.
- Keep repository permission, qualified human review, functional verification, publication approval and final competition acceptance separate.
