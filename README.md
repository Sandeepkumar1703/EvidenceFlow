# VeriGate

**Software Release Assurance Platform**

[Review a Java project](https://verigate-production.onrender.com/) · [Try the nine scenarios](https://evidenceflow-9onp.onrender.com/) · [Generate evidence](docs/08-automate/project-review.md) · [Release runbook](docs/08-automate/verigate-release.md)

VeriGate compares Maven Surefire evidence with a requested Git revision and an explicit list of required tests. Its Java 21 engine checks report names, byte counts, SHA-256 digests, test identities and outcomes. The hosted Node.js adapter accepts bounded JSON through a same-origin form. It never checks out or runs visitor code. Uploaded evidence is unauthenticated. Even **CONSISTENT** leaves the release gate **BLOCK**.

## Choose a workspace

| Environment | Root | Other routes |
| --- | --- | --- |
| Production | Verify My Project | /project also works. Demo-only assets and verification endpoints are unavailable. |
| Demo | Nine synthetic cases with captured evidence | /project opens the same upload workflow. Only a fixture gate may show ALLOW. |

No account, pairing code or VeriGate installation is required for hosted review. Use a clean checkout, Java, Maven, Git and Node.js to collect evidence if you do not already have a bundle. Review the files privately before sending them. Enter the repository, branch, full SHA and an independently maintained list of required tests. Select evidence.json and the corresponding XML, verify, then download the report. Keep private data local. An optional public GitHub branch comparison cannot prove execution.

The report distinguishes observed, skipped, missing and undeclared cases. Required execution coverage counts required tests that ran, including failures. Missing integrity or revision evidence can make metrics unavailable. The local 0.1.2 candidate adds expandable lists of required and observed identities. The deployed baseline returns counts and required identities. The latest ten reports stay in tab memory until cleared or reloaded.

## Local Docker check

Run one mode at a time. Open http://127.0.0.1:10000 and stop with Ctrl+C. To run production, change APP_ENV to production.

~~~sh
docker buildx build --platform linux/amd64 --load -t verigate:local .
docker run --rm --cpus=.1 --memory=512000000 --memory-swap=512000000 --pids-limit=96 --cap-drop ALL --security-opt no-new-privileges -p 127.0.0.1:10000:10000 -e APP_ENV=demo verigate:local
~~~

For prerequisites, test commands, environment differences, promotion and rollback, see the [operator guide](docs/08-automate/verigate-release.md). The [paired Windows worker](live/README.md) is a separate application. The TypeScript static preview uses historical replay and simulation. Neither is the public reviewer.

## Historical evidence

## Competition demonstration policy

VeriGate may be presented as a competition demonstration under the
[competition MVP policy](docs/07-ship/competition-mvp-policy.md). This
demonstrates test-evidence verification and application behavior only.
It is not a production certification.

N4, N6/T19 and N7 remain unresolved or deferred. The public demo is
synthetic; its PASS/ALLOW state does not constitute human release approval.
The public project evidence remains unauthenticated and the production
service is separate.

Earlier names, release procedures and measurements below describe their stated revisions. They do not qualify the current build. N6/T19 and N7 remain unresolved.

## Local qualification at 524acb9

[Historical results and submission worksheet](docs/07-ship/qualification.md). All 62 required tests and ten N4 measurements passed. N6/T19 remains unresolved at 11/12. N7 and manual accessibility are pending. Release approval NOT_GRANTED. Earlier results below are historical.


**Revision-bound test evidence. Verifiable release decisions.**

VeriGate is a local-first developer tool that determines whether
test evidence genuinely supports the exact Git revision being reviewed.

Built for the GeeksforGeeks Build with Codex challenge.

## Native application review · 5dbfdae

[Validation dossier](docs/07-ship/native-validation.md) · [Independent assessment](docs/07-ship/human-review.md) · [Owner checklist](docs/07-ship/owner-checklist.md) · [Publication method](docs/07-ship/publication-method.md)

The 61 required application tests passed on the exact original application commit. Native verification allows the test gate only. Fresh N4 latency missed one of ten targets. N6/T19 remains unresolved at 11/12, N7 is pending and release approval is NOT_GRANTED. Earlier records retain their original scope.

## The problem

A passing test report does not necessarily prove that the current
source revision is ready for release.

Reports can be stale, incomplete, modified, associated with another
commit, or generated before subsequent source changes.

VeriGate addresses this gap by binding test evidence to the
revision, working-tree state, declared test policy and recorded
execution results.

## The solution

VeriGate combines a Java verification engine with a TypeScript
interface and a controlled local execution service.

It provides deterministic test-gate decisions without treating
a successful test run as automatic human release approval.

## Key capabilities

- Exact Git revision verification
- Clean working-tree validation
- Required test-suite verification
- Detection of stale and incomplete evidence
- Evidence integrity validation
- Conflicting evidence detection
- JUnit XML evidence import
- Revision-bound execution history
- Private review evidence export
- Controlled local browser interface
- Fail-closed behavior when evidence is unavailable

## Architecture

```mermaid
flowchart TD
    A[Git Repository] --> B[Java Verification Engine]
    C[Declared Test Policy] --> B
    D[JUnit Execution Results] --> B
    B --> E[Revision-Bound Evidence]
    E --> F[Deterministic Test Gate]
    F --> G[CLI Results]
    F --> H[Controlled Local Interface]
    F --> I[Private Review Export]
    I --> J[Human Release Review]
```

The test gate and human release approval are separate decisions.

A PASS means ALLOW_TEST_GATE_ONLY. It does not constitute a
security certification or authorization to deploy.

## Technology stack

| Layer | Technology |
| --- | --- |
| Verification engine | Java 21 |
| Build system | Maven 3.10.3 |
| Testing | JUnit 5 |
| Frontend | TypeScript, HTML, CSS |
| Local service | Node.js 24 |
| Browser verification | Playwright |
| Accessibility checks | axe-core |
| Coverage | JaCoCo |
| Version control | Git |
| Continuous integration | GitHub Actions configuration |

## CLI operations

| Operation | Purpose |
| --- | --- |
| init | Initialize the evidence configuration |
| run | Execute the declared test suite |
| verify | Verify evidence against the current revision |
| gate | Evaluate test-gate eligibility |
| history | Inspect recorded execution attempts |
| import | Import supported test evidence |
| export | Generate private review evidence |

See the [developer guide](docs/06-document/README.md) for exact
command syntax, prerequisites and examples.

## Historical verification results before the native review

The following results were recorded during local validation.
They describe the tested artifacts, not every future revision.

| Verification | Recorded result |
| --- | --- |
| Backend source revision | c09c049 |
| Backend JUnit tests | 55 passed, 0 failed, 0 skipped |
| Backend line coverage | 75.06% |
| Backend branch coverage | 60.29% |
| Clean-workspace source checks | 29/29 passed |
| Browser action checks | 24/24 passed |
| HTTP security probes | 20/20 passed |
| Unexpected browser errors | 0 |
| Automated accessibility violations | 0 in three tested views |
| Final uninstrumented recovery scenarios | 9/9 passed |

Backend executable SHA-256:

```text
3bab460e4e1f0bdfc85c5bdc9b1e5406811cedd057a52a5f364cbecdfeca5d01
```

Historical warm N4 passed 10/10 on c6fcc6a. This result does not apply automatically to the current integration.
See [candidate validation](codex-evidence/08-automate/2026-12-28-03.md).

Earlier candidate results are maintained separately in the
historical validation records.

## Getting started

### Prerequisites

The locally validated development environment uses:

- Windows x64
- Java 21
- Maven 3.10.3
- Git
- Node.js 24 and npm
- Microsoft Edge for the browser test harness

A populated Maven dependency cache is required for offline execution.

### Build the backend

From a fresh development checkout:

```powershell
.\mvnw.cmd --batch-mode verify
```

Review the repository and test configuration before executing
Maven tests. Test execution is not sandboxed and uses local user permissions.

### Build the frontend

```powershell
npm.cmd ci --ignore-scripts --no-audit --no-fund
npm.cmd run check
npm.cmd run build
```

### Preview the static demonstration

```powershell
npm.cmd run preview
```

The static demonstration illustrates recorded and simulated
evidence scenarios. It does not execute Java verification
against an arbitrary repository.

### Controlled local application

The live interface requires a separately provisioned, verified
backend executable and trusted local toolchain configuration.

See the [local application guide](live/README.md) and
`scripts/setup-live.ps1`.

After successful provisioning:

```powershell
.\live.cmd
```

Follow the displayed local pairing instructions.

To stop the service:

```powershell
.\live-stop.cmd
```

The local worker is not intended for public internet exposure.

## Continuous integration

The repository includes a GitHub Actions workflow for:

- Java backend verification
- Frontend TypeScript verification
- Live application type checking
- Production frontend asset generation

The workflow does not automatically deploy the application.

Remote CI execution has not yet been verified.

## Known limitations and release status

- A timeout reporting race was corrected. Earlier untraced failures remain unexplained.
- The changed executable requires further N4 latency investigation.
- Manual accessibility contrast review remains outstanding.
- Clean-workspace installation was verified on the existing
  Windows host, not an independent machine.
- The local installer requires a trusted backend artifact and
  populated dependency cache.
- N6/T19 remains unresolved at 11/12.
- N7 human review remains pending.
- Public release approval has not been granted.

The project remains a local release candidate.

## Development lifecycle

VeriGate follows eight development stages:

Understand, Plan, Build, Test, Review, Document, Ship and Automate.

The [Codex evidence directory](codex-evidence/README.md)
contains curated lifecycle records. Historical results,
failed checks and missing metadata must remain distinguishable
from current verified results.

## Documentation

- [Requirements and acceptance](docs/01-understand/acceptance.md)
- [Technical plan](docs/02-plan/README.md)
- [Build and toolchain](docs/03-build/README.md)
- [Test results](docs/04-test/README.md)
- [Engineering review](docs/05-review/README.md)
- [Developer guide](docs/06-document/README.md)
- [Requirements traceability](docs/06-document/traceability.md)
- [Release decision](docs/07-ship/README.md)
- [Acceptance matrix](docs/08-automate/README.md)
- [Agent working agreement](AGENTS.md)

## License

Original EvidenceFlow code and documentation, now maintained as VeriGate, are licensed
under the [Apache License 2.0](LICENSE).

Third-party components retain their own terms. See the
[attribution index](NOTICE) and [dependency texts](third-party/).
The Maven Wrapper retains its upstream headers.

This license does not grant rights in private evidence or
participant data.
