# Threat model and limits

**Assets.** Correct attribution of a test run, trustworthy selection of current evidence, availability of local history and privacy of source, logs and exports. The owner controls the runner, Git, JDK, Maven and local filesystem. A trusted build can execute arbitrary code with the user's privileges. The CLI provides no sandbox for hostile projects. Only approved local fixtures may be executed. Treat XML, imports, filenames and diagnostics as untrusted data.

**Boundary.** Inspect a trusted Git checkout → isolated runner → immutable local attempt → verifier → redacted review record. A detached worktree isolates stale build outputs but still shares Git metadata and the host. An external directory may enter quarantine only. It cannot establish execution authority.

| ID | Failure or abuse | Planned control and residual exposure | Test |
| --- | --- | --- | --- |
| H01 | Reuse an old green report | Empty runner output, observed process, exact SHA and ordered local starts. A dishonest build can manufacture files. | T02 |
| H02 | Edit, remove or append XML after execution | Check completion digest, inventory, byte lengths and report hashes on every decision. A rewritten trust store remains possible. | T05 |
| H03 | Record another revision or repository | Compare registration, full independent Git observations and event references. Reject caller-supplied provenance. | T01 |
| H04 | Uncommitted source edits | Block staged, unstaged and non-ignored untracked content. Detached checkout excludes pre-existing ignored inputs. | T03 |
| H05 | Source changes during execution | Check source and runner before and after. Detect observed HEAD or file drift. A change reverted between observations can escape detection. | T03 |
| H06 | Successful process with zero tests | Require nonempty declarations and actual observed executions. | T06 |
| H07 | Required test skipped | Reconcile status per ID even on exit zero. Only declared optional omissions allowed. | T07 |
| H08 | Subset or same-count substitution | Match exact independent case identities and counters. Wrong human requirements remain possible. | T06 |
| H09 | Replay or duplicate import | Identical sealed run is idempotent. Never advance sequence on import. | T09 |
| H10 | Conflicting execution claims | Preserve and flag ID collisions and broken ordering. Never choose by favorable outcome. | T09 |
| H11 | Truncated, malformed or oversized XML | Bound bytes before parsing, structural limits during parsing and strict dialect checks. | T10 |
| H12 | External entities or expansion | Reject DOCTYPE, deny external access and stop on unsupported controls. | T11 |
| H13 | Path escape, link or alias | Constrain paths and open only safe local files. Reject ambiguous filesystem mappings. | T12 |
| H14 | Leak secrets or personal data | Fixed arguments, private store, no report text in shared output, allowlisted redacted export and review. Ignore rules do not encrypt evidence. | T13 |
| H15 | Dependency or configuration drift | Compare policy, build and toolchain fingerprints. Pin build versions. Mutable caches and undeclared external inputs remain risks. | T04 |
| H16 | Forge manifest or rewrite both files and hashes | Require local registration and event lineage. External claims never qualify. Privileged history replacement is beyond local verification. | T08 |
| H17 | Crash, concurrent writers or hidden new failure | Exclusive per-store lock, monotonic START, immutable finalization and no fallback. A deleted terminal tail can evade local detection. | T14 |
| H18 | Command injection or malicious build | No shell fragments from users. Explicit trusted scripts and repository review. Untrusted builds require external isolation. | T15 |

## Bounded input profile

- Limit the manifest and each event to 1 MiB each, JSON nesting to 16, reports to 64 files, 2 MiB per report and 8 MiB total, 10,000 cases per attempt, XML depth 32, 64 attributes per element and 256 characters per case ID. Cap retained process diagnostics at 1 MiB per stream while continuing to drain pipes. Stream and enforce actual lengths even if preflight sizes differ. Reject oversized input before trusting content.
- Only one flat reports directory and permitted TEST-*.xml basenames. Deny absolute or drive paths, UNC, colons, alternate separators, dot segments, trailing dots or spaces, Windows reserved aliases, case collisions, devices, reparse points and symbolic links along the route. Compare normalized and real paths to the trusted root. Reject uncertain containment. Never extract archives. Read regular files once into bounded buffers, hash and parse the same bytes. A malicious local process racing file access needs stronger host isolation.
- Use the built-in JDK SAX provider with explicit secure processing, DOCTYPE prohibited, general and parameter external entities and external DTD loading disabled, XInclude off, external DTD and schema access empty, no network schema validation and a rejecting entity resolver. Reject unsupported controls at setup. Bound nesting, counts, lengths and attributes separately. Follow [Oracle JAXP guidance](https://docs.oracle.com/en/java/javase/21/security/java-api-xml-processing-jaxp-security-guide.html) and the [OWASP SAX guidance](https://cheatsheetseries.owasp.org/cheatsheets/XML_External_Entity_Prevention_Cheat_Sheet.html).
- Require a supported Surefire testsuite root, direct testcase children with classname and name, and at most one outcome marker (failure, error or skipped). Otherwise a valid completed testcase is a pass. Ignore bounded diagnostic content such as properties, system-out and system-err for outcomes. Reject unknown outcome constructs, retry markers, nested suites, duplicate IDs, illegal numbers and counter mismatches. No raw diagnostic data in decision output.

For independent provenance a future design would need an isolated trusted runner, authenticated identity, protected signing material and independently retained attestations or history. Hashes alone cannot prove execution or eliminate malicious build behavior.
