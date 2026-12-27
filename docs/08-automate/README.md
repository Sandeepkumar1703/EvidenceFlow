# Stage 08 · Automate

**Scope:** local repeatable checks and a screened Evidence Pack draft. No hosted workflow, publication, upload, deployment or submission is configured.

## Commands

From the repository root in Windows PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/stage08.ps1 -Task verify
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/stage08.ps1 -Task package
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/stage08.ps1 -Task links
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/stage08.ps1 -Task pack
```

`verify` runs offline Maven verification, local Markdown link validation, and checks that the Stage 07 blocker disclosures remain present. It does not decide release readiness. `package` creates the local versioned candidate and SHA-256 sidecar. `pack` copies only the allowlisted documentation and evidence tree to ignored `target/evidence-pack-draft`; it refuses an existing output path, screens sensitive patterns and disallowed file types, and enforces the 10 MiB ceiling. A failed command terminates with a nonzero PowerShell exit.

The script never invokes Git push, network access, deployment or submission. It does not create revision-bound evidence itself: use the existing `ef run`, `verify`, `gate`, `history`, `export` and `import` CLI operations on an isolated fixture. The CLI remains authoritative for exact revision, report integrity and ALLOW decisions.

## Observed validation

See the [Stage 08 session record](../../codex-evidence/08-automate/2026-12-27-01.md) for actual commands, exits and outputs. Automation tests cover successful link validation, full regression/package and output-path refusal. The pack operation screens sensitive patterns and file types; this is a best-effort pattern check, not a substitute for human review. The complete Evidence Pack draft is a local directory plus ZIP; confirm the official required container format before any later submission.

## Lifecycle and gate trace

| Stage | Status at Stage 08 closeout | Evidence |
|---|---|---|
| 01 Understand | Completed as documented | `docs/01-understand/` |
| 02 Plan | Completed as documented | `docs/02-plan/` |
| 03 Build | Completed; historical N4 pass retained with artifact limitation | `docs/03-build/` |
| 04 Test | Completed with unresolved failures/gaps; N6/T19 failed | `docs/04-test/` |
| 05 Review | Completed; limitations and defects recorded | `docs/05-review/` |
| 06 Document | Completed | `docs/06-document/` |
| 07 Ship | Local candidate prepared; release blocked | `docs/07-ship/` |
| 08 Automate | Local automation and draft evidence checks completed | this report and session record |

Lifecycle completion does not mean all acceptance criteria passed. N4 is 7/10 for the latest batch; N6/T19 failed; N7 pending; licensing and race/resource limitations remain. The automation checks disclosure and integrity steps but never returns a release approval.

## Unresolved acceptance and limitations

- N4 is unresolved (7/10 under the 2,000 ms limit); no new benchmark batch was run.
- N6/T19 failed; no independent timed usability assessment exists.
- N7 remains pending; this automation does not approve release.
- Source license choice and complete third-party license/current vulnerability review remain open.
- Reverted-change and concurrent reparse-point race coverage is limited; controlled process termination is not power-loss testing.
- Git child-process memory, OS-level peak memory and cold-cache performance are not fully measured.
- The local allowlist can omit later evidence unless deliberately updated; the pack is a draft pending owner review.
