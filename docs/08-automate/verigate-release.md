# VeriGate release runbook

## Environments

| Existing service | Public workspace | APP_ENV | Root |
| --- | --- | --- | --- |
| EvidenceFlow | [VeriGate-Demo](https://evidenceflow-9onp.onrender.com/) | demo | Nine synthetic cases |
| verigate-production | [VeriGate](https://verigate-production.onrender.com/) | production | Project evidence |

Both are configured by the owner as image-backed Singapore Free services. Check the dashboard for plan, quotas, manual deployment, the existing read-only pull credential and /ready before any change. A public response cannot confirm billing or deployed digest. Do not connect GitHub or apply the historical source blueprint. Render supplies PORT and RENDER_EXTERNAL_HOSTNAME. The deployed baseline and 0.1.2 candidate are separate. Use one digest across both environments after approval.

Production / and /project are aliases. The demo uses /project for uploads. In the candidate, My Projects uses #projects and the brand link stays within the page. A demo bookmark for /#projects opens /project#projects. Reload or clear to forget reports. A download remains on disk. See [project workflow](project-review.md).

Render assigns each service a unique subdomain. The preferred verigate and verigate-demo addresses both returned HTTP 404 during checks. That cannot prove availability. The documented service controls do not guarantee an in-place change of assigned host. Keep these addresses and treat display labels separately. Ask Render to confirm availability and alias support before making any change. If replacement is necessary, obtain explicit authorization, verify spare free capacity and avoid overages. Validate one replacement alongside its predecessor, starting with demo. Switch links only after TLS, digest, routes, smoke and browser tests. Obtain separate retirement approval. If free overlap is unavailable, retain the working URLs. See [Render services](https://render.com/docs/web-services), [domains](https://render.com/docs/custom-domains) and [image deployment](https://render.com/docs/deploying-an-image).

## Decisions

| Verdict | Meaning and action |
| --- | --- |
| CONSISTENT | Claims agree internally. Independent execution proof is still required. |
| PASS | A fixture or native local test gate passed in its own scope only. |
| FAILED | Inspect test failures, errors or process exit and rerun. |
| INCOMPLETE | Resolve undeclared, missing or skipped required cases. |
| STALE | Collect fresh evidence for the requested revision. |
| MISSING | Obtain a matching test attempt. |
| DIRTY_WORKTREE | Stabilize the checkout and recapture evidence. |
| INVALID_EVIDENCE | Check structure, identity and duplicate records. |
| INTEGRITY_FAILURE | Restore the complete unmodified report set or recapture. |
| CONFLICTING_EVIDENCE | Investigate scope mismatch or inconsistent replays. |
| UNAVAILABLE or HTTP error | No eligible decision. Restore prerequisites or retry. |

The hosted Java reviewer processes bounded evidence in memory. Uploads always carry UNAUTHENTICATED_UPLOAD and BLOCK. Use an independently maintained expected test list. Deriving expectations from uploaded XML cannot detect tests omitted from all reports. Never send confidential reports, private identifiers or system logs without privacy review and permission. For sensitive work use the isolated local mode and skip public lookup. On Free compute, expect cold starts and CPU contention. The verifier admits one process at a time. Retry later for 409 or 429. A 504 is not a release decision.

## Local release procedure

Use Windows PowerShell, the existing approved Java 21 and Maven 3.10.3 offline toolchain, Node 24, locked dependencies, Edge, Git and Docker with Linux containers. Run from a clean develop checkout with temporary local test permission. Make and test source edits, update declared tests and reviewed evidence pins, commit locally and choose a new version. DryRun requires no service or registry access. Example for a subsequent update:

~~~powershell
$version = '0.1.3'
./scripts/release.ps1 -Mode DryRun -Version $version
./scripts/release.ps1 -Mode LocalOnly -Version $version
~~~

LocalOnly checks the Java tests and suite identities, JavaScript and TypeScript, frontend build and browser behavior. It builds once, binds the revision to a Linux AMD64 image and exercises both environments. It saves the archive in ignored storage, validates OCI digests, checks layer paths, application bytes, JAR entries and attestation, and invokes Trivy for image and source. Treat output as sensitive and scans as partial. Never distribute target or private storage. The receipt under target/verigate-VERSION-SHORTSHA/release.json is local operator state, not a signed attestation. Keep that checkout unchanged through promotion. Never manufacture a missing receipt. Do not reuse a failed version or overwrite an existing tag.

## Controlled promotion

The local GitHub workflow is validation-only and manual. Before enabling repository processing resolve historical assessment privacy, obtain permission and verify available free minutes. With separate push authorization, push only reviewed develop changes normally. Dispatch VeriGate CI and require the exact commit to pass backend, frontend, demo, security and aggregate checks. Keep the original repository private while permissions are unresolved. Do not substitute a CI rebuild for the tested image.

Each remote step requires separate authorization for the exact digest. Confirm the existing private package, rollback digest, current dashboard plan, read-only pull credential and manual deployment settings. Revoke any exposed token. Authenticate Docker to ghcr.io through a trusted credential helper with a fresh package credential. Supply a fresh package read credential as VERIGATE_PACKAGE_TOKEN in the operator process through a secret manager. Never include secrets in commands, chat, commits or logs. Use a single publisher. Registry tag preflight cannot reserve a tag atomically. Verify the published digest before any deployment.

For approved API deployment provide RENDER_API_KEY and VERIGATE_PRODUCTION_ID through the operator environment. Grant minimum permissions. An approval flag cannot grant missing permission. Run only the authorized step, reviewing each result first.

~~~powershell
$digest = Read-Host 'Approved SHA-256 image digest including prefix'
./scripts/release.ps1 -Mode Publish -Version $version -PrivacyApproved -FreshRegistryLogin -ApproveDigest $digest
./scripts/release.ps1 -Mode Demo -Version $version -PrivacyApproved -FreePlanConfirmed -ApproveDigest $digest
# Stop for independent operator review and production authorization.
./scripts/release.ps1 -Mode Production -Version $version -PrivacyApproved -FreePlanConfirmed -ApproveDigest $digest
~~~

Check live image identity separately from HTTP results. Use the demo first. Verify all nine cases, project upload, restricted routes, desktop, phone layout, keyboard, reset and JSON download. Production must use the identical digest and must reject demo endpoints. See the [Render deployment API](https://api-docs.render.com/reference/create-deploy). If a plan, service field, API response or current digest is ambiguous, stop. Inspect dashboard events before retrying. Do not use a mutable tag or a deploy hook that pulls a default version. For an independently checked existing candidate without an automation receipt, use only an explicitly approved manual digest deployment in the existing dashboard, preserving the prior settings and both digests.

## Rollback

If the previous deployment remains live after a failure, leave it in place. For a failed acceptance check after cutover, obtain rollback approval, confirm the retained registry digest and use the exact previous image for that environment. For a scripted deployment with an existing receipt:

~~~powershell
$previous = Read-Host 'Confirmed prior digest including prefix'
./scripts/release.ps1 -Mode RollbackDemo -Version $version -PrivacyApproved -FreePlanConfirmed -ApproveDigest $previous
# Use RollbackProduction only with specific production rollback approval.
~~~

Verify the old environment again. The baseline profile supports older builds without observed identity arrays. The remote stages have not been exercised with real credentials during local preparation. No rollback guarantees are implied.
