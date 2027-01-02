# Verify My Project

Use the Docker application's /project page for a single-module Java project using Maven Surefire. Production opens the project workspace at / and /project. The demo opens its nine synthetic scenarios at / and offers project review at /project. The historical static preview and paired Windows worker have separate trust models.

## Collect a fresh run

1. Review the generator linked from the page, or copy demo/generate.mjs from this source tree. Save it outside your checkout as ../generate.mjs. It uses Node.js built-ins and Git. You do not need the VeriGate CLI or a pairing code.
2. Use a dedicated clean checkout of your own trusted project. Use a branch rather than a detached HEAD for this local example. In Bash, run the following commands with your canonical GitHub repository URL.

~~~bash
sha=$(git rev-parse HEAD)
branch=$(git branch --show-current)
status=0
mvn -B clean test || status=$?
node ../generate.mjs https://github.com/OWNER/REPO "$branch" "$sha" "$status"
~~~

3. Inspect target/evidence.json and target/surefire-reports/TEST-*.xml privately. Surefire can record system properties, credentials, personal paths, failure text and output. Only send shareable evidence. Configure the runner to suppress sensitive data and regenerate from scratch if necessary. Never upload private reports to a public service.
4. Enter the project label, repository, branch, full lowercase SHA and all expected identities independently of the report. Use one package.Class#method per line. A plain trailing () is normalized in XML. Indexed String and int cases use method(String)[1] or method(int)[1]. Match the exact Surefire identities. No optional tests in this mode. Undeclared tests block. Select the manifest and matching XML files, verify, inspect the findings and download the JSON summary. A reload clears the tab. Downloaded files remain on your device.

The optional GitHub button uses the [public branch endpoint](https://docs.github.com/en/rest/branches/branches#get-a-branch) without authentication, redirected requests or cookies. GitHub sees your IP, repository and branch. A match describes a point-in-time branch tip. It does not authenticate a run. API failures do not prevent offline comparison of claims. No server-side repository access.

## Example GitHub Actions workflow

Copy demo/generate.mjs to tools/generate.mjs in the project. For shareable test data only, put this example under .github/workflows/evidence.yml in that project. Run manually on a trusted branch. Use an existing free runner allowance and no paid overages. Inspect which reports the project produces before enabling artifact upload. People with repository read access may be able to download artifacts.

~~~yaml
name: Collect Java test evidence
on: workflow_dispatch
permissions:
  contents: read
jobs:
  collect:
    if: github.ref_type == 'branch'
    runs-on: ubuntu-latest
    timeout-minutes: 15
    steps:
      - uses: actions/checkout@v4
        with:
          persist-credentials: false
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
      - uses: actions/setup-node@v4
        with:
          node-version: '24'
      - name: Run tests and collect evidence
        shell: bash
        run: |
          set -eu
          status=0
          mvn -B clean test || status=$?
          node tools/generate.mjs "$GITHUB_SERVER_URL/$GITHUB_REPOSITORY" "$GITHUB_REF_NAME" "$GITHUB_SHA" "$status"
          exit "$status"
      - uses: actions/upload-artifact@v4
        if: ${{ !cancelled() && hashFiles('target/evidence.json') != '' }}
        with:
          name: surefire-evidence
          retention-days: 1
          if-no-files-found: error
          path: |
            target/evidence.json
            target/surefire-reports/TEST-*.xml
~~~

Download and unpack the artifact locally. Select the files individually. No ZIP processing occurs on the server. The example records a claimed revision, tracked-file cleanliness at collection, process exit and report hashes. It cannot detect a dishonest runner, ignored inputs or a rewritten bundle. The generator refuses to overwrite an existing manifest.

## Request contract and limits

POST /api/review requires same origin, X-VeriGate set to verify, Content-Type application/json and a known length of at most 1 MiB. The Java request and manifest records enforce closed JSON schemas, including required fields, types, bounds, duplicate keys and no extra fields. Binary fields are base64 so the original bytes survive without JSON normalization.

- Request fields are project, repository, branch, target, required (1–100 distinct identities), manifest (up to 16 KiB decoded) and files (1–16 objects with name and base64). Use a short ASCII label, canonical https://github.com/OWNER/REPO and standard ASCII branch names.
- Manifest fields are version (1), repository, branch, commit (40 lowercase hex), exit (0–255) and reports. Each report requires path (reports/TEST-Class.xml), bytes and sha256. Each XML is at most 256 KiB, with a combined maximum of 512 KiB and 100 cases. Only the supported Surefire testsuite format is accepted.
- The server routes input to a dedicated Java process via stdin. No temporary user files, checkout, user commands, released lock transfer or report logs. The shared token bucket and single verifier bound resource use. Busy, timeout and malformed input responses give no gate decision. Retry later for 409, 429 or 504. Correct malformed inputs for 413, 415 or 422. There is no durable replay ledger or cross-session duplicate detection.
- A changed or unlisted report fails integrity. A conflicting duplicate or scope mismatch blocks. A different commit is stale. Execution failures, missing cases and skips produce actionable findings. Only internally consistent evidence returns CONSISTENT. All upload reports carry UNAUTHENTICATED_UPLOAD and BLOCK. Native checkout verification retains its own gate.

## Subsequent work

Authenticate an artifact digest with a trusted CI attestation and verify issuer, repository ID, approved workflow identity and revision, event, exact source SHA, run attempt and success against independent provider data. Require an independently approved test policy, complete inventory and replay controls before considering any new trust level. Keep the native gate separate.

Private URLs are declared identifiers only. Skip public lookup for them. Authenticated private access would need explicit OAuth authorization, least privilege, encrypted server credentials, revocation, tenant-scoped authorization and audit tests. Before persisting reports, design PostgreSQL ownership keys, row-level isolation, deletion, retention and opt-in consent. No account, stored project history or authentication exists in this MVP.
