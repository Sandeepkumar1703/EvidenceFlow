# VeriGate

**Software Release Assurance Platform**

## Verify My Project

Open **Verify My Project** from the Docker homepage to review a Java project's own Surefire XML and revision manifest. Read the [upload guide and Actions example](docs/08-automate/project-review.md) before sharing any data. The server runs the Java evidence checks in memory. Even a consistent upload stays blocked for release because the caller controls the evidence. The nine synthetic scenarios remain available under **Try Demo**.

## Public demo candidate

**Project uploads are under local validation. No release approval.** [Release tracker](docs/08-automate/public-demo.md) · [Reviewer procedure](docs/07-ship/human-review.md) · [Publication boundary](docs/07-ship/publication-method.md)

The Docker demo lets a reviewer select a fixed parcel-fee scenario and press **Verify revision**. It launches the real Java verifier against saved test evidence. JUnit runs when the image is built. Each click rechecks Git, policy, report integrity and outcomes. A clean PASS permits this test gate only. A BLOCK explains why the evidence cannot establish a pass. History lives in the open tab and clears on reset or reload.

For a local test with Docker running, use the following commands from the project root. The published port is restricted to loopback. Open http://127.0.0.1:10000 in the browser, then stop the foreground process with Ctrl+C.

~~~sh
docker build -t verigate:local .
docker run --rm --cpus=0.1 --memory=512000000 --memory-swap=512000000 --pids-limit=96 --cap-drop ALL --security-opt no-new-privileges -p 127.0.0.1:10000:10000 verigate:local
~~~

The [Windows worker](live/README.md) is a separate, locally paired application for fresh Maven runs. The static frontend is historical replay and simulation. Neither is exposed through the Docker demo. Earlier qualification below refers only to the cited commits.

### Test and operate the demo

With the container running, install the locked test dependencies using `npm ci --ignore-scripts --no-audit --no-fund`. From another terminal run `node demo/check.mjs` and then `node demo/browser-test.mjs`. The browser check expects Edge on Windows or Chrome on Linux. Use the exact loopback address above. The service rejects other origins. If a second request is busy, wait until the first check finishes. A timeout grants no decision.

The [release tracker and operator guide](docs/08-automate/public-demo.md) covers the source layout, security checks, local results, Render Free limits, environment, CI requirements, troubleshooting, updates and rollback. The proposed Docker web service uses Singapore, the platform port and the issued HTTPS hostname. No secrets or persistent disk are needed. Publish only the reviewed sanitized history after the documented gates and approvals. A verified URL is still pending.

## Local qualification at 524acb9

[Current results and submission worksheet](docs/07-ship/qualification.md). All 62 required tests and ten N4 measurements passed. N6/T19 remains unresolved at 11/12. N7 and manual accessibility are pending. Release approval NOT_GRANTED. Earlier results below are historical.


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
