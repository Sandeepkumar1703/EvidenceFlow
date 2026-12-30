# EvidenceFlow controlled local application

The live application connects the browser interface to the
verified Java CLI through a controlled Windows loopback service.

Unlike the static demonstration, the live application executes
real Git and JUnit operations against server-generated fixtures.

## Supported environment

- Windows x64 with C:\Windows as the system directory
- Java 21
- Apache Maven 3.10.3
- Git for Windows
- Node.js 24 and npm
- Microsoft Edge for browser QA
- Trusted, populated offline Maven repository

The application was installed and tested in a clean workspace
on the original Windows host. Independent-machine compatibility
has not yet been established.

## Verified backend artifact

Source revision:

```text
2d8063b85159d690d618ca02d16c5351cb284892
```

Artifact: ef.jar

Size: 3,628,480 bytes

SHA-256:

```text
70a6eaa0d719e2972658bfb7ce7009ccd9791f0fc11c7844e000c79ef9ffec6a
```

The recorded offline build completed successfully with 62 passing
JUnit tests, zero failures, zero errors and zero skipped tests.

The checksum identifies this particular verified artifact.
A different build must not be substituted without review.

## Installation

### 1. Obtain trusted prerequisites

Prepare the verified backend JAR, an extracted Maven 3.10.3
distribution and a populated Maven dependency repository.

These prerequisites are not bundled with the source checkout.

The installer does not download dependencies, install system
software or start a service.

### 2. Restore frontend dependencies

From the project root:

```powershell
npm.cmd ci --ignore-scripts --no-audit --no-fund
npm.cmd run check
npm.cmd run build
```

For an offline installation with a populated npm cache:

```powershell
npm.cmd ci --offline --ignore-scripts --no-audit --no-fund
```

### 3. Provision the verified runtime

Replace the example paths below with trusted local paths.

```powershell
.\scripts\setup-live.ps1 `
    -BackendJar "C:\trusted\ef.jar" `
    -MavenHome "C:\trusted\apache-maven-3.10.3" `
    -MavenRepository "C:\trusted\repository"
```

Java and Git are discovered from PATH by default.

If necessary, provide the optional JavaExe and GitExe parameters
with absolute executable paths.

The installer creates:

```text
private/runtime-2d8063b/
    ef.jar
    toolchain.json
    cache/repository/
```

Existing runtime directories are not overwritten.

If installation fails, preserve the failed staging directory
and review the reported error. Use a fresh workspace for a
new installation rather than deleting existing evidence.

Follow the applicable PowerShell execution policy. Do not
change system-wide policy or bypass organizational restrictions.

### 4. Validate the live application

```powershell
.\node_modules\.bin\tsc.cmd -p live --noEmit
```

Validate the runtime checksum and configuration:

```powershell
node --input-type=module -e "import {jar,pin,hash} from './live/config.mjs'; if(hash(jar)!==pin) process.exit(1); console.log('Runtime integrity: PASS')"
```

Run the separate timeout regression with node live/timeout-test.mjs. If cleanup cannot be confirmed, the server refuses new work. Stop it and verify worker termination before restarting.

## Start and stop

After service-start authorization, open PowerShell in the
EvidenceFlow project directory.

```powershell
.\live.cmd
```

Open the URL printed by the launcher. The default address is
http://127.0.0.1:4175/. If occupied, another loopback port may
be selected.

Keep the launcher window open.

In a second PowerShell window, run the approval command shown
by your own browser tab:

```powershell
.\live-approve.cmd CODE
```

Replace CODE with the displayed twelve-character challenge.

A challenge expires after three minutes. An approved session
lasts one hour. New approval replaces the previous session.
Refreshing the same tab retains its session.

To stop the local service:

```powershell
.\live-stop.cmd
```

Wait for the launcher to exit. Do not use system-wide process
termination.

## Static demonstration

The static preview is separate from live execution.

```powershell
npm.cmd run build
npm.cmd run preview
```

The static preview illustrates recorded and simulated evidence
scenarios. It does not execute the Java CLI.

## Security boundaries

- The live service is intended for local loopback access only.
- Never expose the worker directly to the public internet.
- Only predefined operations and controlled fixtures are supported.
- Arbitrary repository paths and uploaded build scripts are not accepted.
- Maven execution is not sandboxed and uses local user permissions.
- Private runtime data, reports, logs and exports must remain private.
- A test-gate PASS is not human release approval.

## Earlier validation and limitations (before 45ee5c3)

- Backend tests: 55/55 passed.
- Browser action checks: 24/24 passed.
- HTTP security probes: 20/20 passed.
- Clean-workspace installation: passed on the existing host.
- Final uninstrumented recovery checks: 9/9 passed across three runs.
- Two uninstrumented timeout checks failed intermittently.
- The timeout root cause remains unconfirmed.
- Manual accessibility contrast review remains outstanding.
- N6/T19 remains unresolved at 11/12.
- N7 human review remains pending.
- Public release remains withheld.

These results describe the tested local artifacts, not every
future build or installation.

## Demonstration path

1. If needed, initialize a repository. Expect MISSING. Run tests to capture four real JUnit cases.
2. Expand Evidence integrity and the newest history entry. Compare full revisions, run ID and digests. The recorded duration is Maven elapsed time. The spinner covers the whole operation.
3. Try Stale revision. An actual empty commit invalidates the previous PASS. Verify and Check gate read existing evidence without rerunning tests.
4. Choose Failing test, then Recover & rerun. Look for a new revision and two distinct records. Required skip demonstrates that a Maven exit of zero can still block.
5. Try Changed report. Verification checks bytes and rejects the modified XML. The demo moves originals aside privately before damage. Withhold completion removes a real END record from consideration to reproduce incomplete capture. It does not kill Maven.
6. Use Evidence tools for repeat import of a passing bundle or a private review export. A rejected malformed import and a valid current run can coexist. The receipt describes import, while the test gate describes the current local attempt. A conflicting identity blocks that attempt.
7. Reset or Missing evidence creates a new initialized repository and keeps the previous one. History shows only the active fixture. The separate [examples page](http://127.0.0.1:4175/examples) identifies historical replay and independent simulations. Use the navigation link if your port differs.

If a worker stops or validation fails, the UI clears eligibility. Verify the fixture or reset it. Do not repair a damaged record in place. The worker retains private data under private/live/&lt;fixture ID&gt;/.evidenceflow, including exports, reports and logs. Recovery starts a new capture. No automatic deletion or public file endpoint is provided.

## Architecture and API

The browser loads [ui.ts](ui.ts) from the same origin as [server.mjs](server.mjs). The server grants a single authenticated session, starts at most one short-lived [worker](worker.mjs) and exposes only its latest job. The worker provisions a private Git checkout, generates a fixed fee rule and four JUnit cases, and invokes the pinned CLI with argument arrays. Java runs the declared offline Maven profile in a detached worktree and retains authoritative evidence. The worker reads history and executes gate after every action. Verify adds a separate verification call. The browser receives a normalized projection. The gate is never calculated from a scenario name.

The only public GET paths on this loopback service are /, /examples, /live.js, /live.css, /style.css, /app.js and /mark.svg. Every API call uses POST with **zero body bytes**, Content-Type application/json, the exact Origin and Host, and X-EF-Session containing a random 32-byte hex value generated in the tab. There are no JSON arguments, path parameters, repository selectors or query options. State is bound to a single active fixture to avoid accepting user-specified paths. Action and job calls also carry X-EF-Request, a 16-byte hex identifier. The UI creates one per action and reuses it only for polling.

| Endpoint under /api/ | Effect |
|---|---|
| pair | 202 with a short challenge until approved locally, then 200. The bearer is never included in the URL. |
| status | Verified build revision, initialized flag, busy state, latest job key and session expiry |
| job | Poll the current key for phase, start time and a final data or error object |
| init, missing | Create and register a new controlled fixture |
| run, verify, gate, history | Capture current suite, independently verify, check gate or refresh the latest 50 history rows |
| pass, fail, multiple, skip, recover | Commit the named trusted variant and run Maven |
| dirty, stale, changed, policy | Establish a passing baseline if needed, then edit locally, commit an empty revision, change source or change requirement version |
| interrupt, corrupt, delete | Preserve the displaced file privately, then withhold END, change XML or remove XML from the attempt |
| import, invalid, conflict | Replay a local bundle, try malformed XML with recomputed inventory, or submit a conflicting manifest. No uploads. |
| export | Write a unique summary inside private evidence storage. No destination argument. |

An action returns 202. Job details carry fixture ID, observed time, target and tested IDs, run ID, requirement version, counts in pass/fail/error/skip order, duration in ms, findings, integrity hashes, gate, verdict, receipt and bounded history. Unknown facts are null. The worker requires the fixed FEE-1 scope and parcel-fee suite. A valid blocked decision is a completed job. Operational errors close the gate. HTTP 400 means malformed protocol, 401 authentication needed, 403 origin or host rejected, 404 unavailable route or job, 405 wrong method, 409 busy or duplicate, 412 initialization required, 429 capacity limit, and 503 shutdown. Never use HTTP success as a test verdict.

Implementation differences from the proposal include a single active fixture, empty-body typed operations, a local approval command, and bounded server-generated import and export. No registration of arbitrary repositories is supported. Read [the engineering review](../docs/05-review/README.md) before changing this boundary.
