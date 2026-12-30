# Local qualification and submission worksheet

Release withheld. The original application commit is 524acb99b6336a66e50e29ef0fc335e2a7165bcd. A later documentation commit labels the archive. A transformed publication commit has its own identity and requires fresh verification. The previous [native dossier](native-validation.md) and all missed measurements remain historical.

## What to run

On the prepared Windows host open the retained application checkout under target/app30. In a dedicated cmd.exe from the project root use the following commands. Keep this checkout and its local registration together.

~~~bat
call scripts\use-toolchain.cmd
cd target\app30
git status --porcelain
git rev-parse HEAD
java -Xmx256m -jar target\ef.jar verify --json
java -Xmx256m -jar target\ef.jar gate --json
java -Xmx256m -jar target\ef.jar history --json
~~~

For a new checkout, follow the [native build and capture sequence](native-validation.md) with this revision and the 62-case declaration. For real fee-rule experiments follow the [Windows worker guide](../../live/README.md) using explicit Java and Git executable paths if multiple tools are on PATH. On the configured host the owner can start live.cmd, approve their own tab with the displayed command from the project root and stop with live-stop.cmd. The browser replay in review/upload/index.html works offline. Its historical figures describe scenarios. Only the controlled local worker executes Git, Java and Maven.

## Verification record

The Java change is 2d8063b85159d690d618ca02d16c5351cb284892. The application pins its JAR at 3,628,480 bytes and SHA-256 70a6eaa0d719e2972658bfb7ce7009ccd9791f0fc11c7844e000c79ef9ffec6a. Independent offline builds at both commits produced identical bytes and 62/62 passing tests each. The original 61 remain required. No optional tests, skips, errors or failures. The new regression exercises a changing checkout, both unsafe index flags and missing ignore coverage. The notice check verified nine artifacts, fourteen original texts and the project notices.

A separate native run at 524acb9 executed the suite again in 92,164 ms. All three sets of eleven Surefire reports matched the exact 62 IDs. Runner and source snapshots were clean. The start, completion, policy, manifest, report and export links were checked locally. Fresh run, verify and gate reported PASS and ALLOW. History selected the same attempt. Export allowed the test gate only. Independent human review is pending.

## N4 measurement

The supplied baseline averaged 2,331.939 ms with zero of ten within budget. Three overlapping Git profiles recorded cumulative subprocess durations, which cannot be subtracted from wall time. The four initial probes each protect distinct evidence. The final status must follow inspection. All five remain. Each pair runs one task on the caller, leaving one sibling thread. Two dedicated readers drain blocking pipes per process. Status omits unused divergence counts and index validation compiles its pattern once per inventory. Engine ordering, limits, cleanup, fingerprinting and XML checks are unchanged. No cached verdicts. Host load varied even during diagnostics, so this comparison cannot isolate the effect of each change.

One excluded warm-up took 1701.3175 ms. Ten serial fresh Java 21 processes used -Xmx256m and verify --json on the retained 100-case, 1,010,770-byte synthetic fixture at 61e549a758d6ba09a6f80f282a8236ed1b3c2aad. Each matched the target, tested commit, selected run, declared, executed and passing identities, exit zero, PASS and ALLOW.

| Run | Monotonic ms | Sampled bytes | OS peak observed in bytes |
|---|---:|---:|---:|
| 1 | 1124.625 | 72933376 | 73633792 |
| 2 | 1442.8377 | 72650752 | 72654848 |
| 3 | 1173.3313 | 72044544 | 72052736 |
| 4 | 1685.4166 | 72663040 | 73547776 |
| 5 | 1210.0856 | 73129984 | 73371648 |
| 6 | 1334.2936 | 72192000 | 72232960 |
| 7 | 1373.4088 | 72183808 | 72241152 |
| 8 | 1307.4901 | 71942144 | 71946240 |
| 9 | 1443.6791 | 73297920 | 73986048 |
| 10 | 1233.2686 | 74739712 | 74743808 |

Mean 1,332.84364 ms. All ten met 2,000 ms and 512 MiB. Working sets were polled every 50 ms, including the OS high-water mark where available. Late spikes may be missed. Git children and Maven are outside verifier memory. This batch qualifies this artifact on this host only.

## Acceptance matrix

| Scope | Status | Evidence and boundary |
|---|---|---|
| 01 Understand and 02 Plan | PASS | [Acceptance criteria](../01-understand/acceptance.md), [decision order](../02-plan/decisions.md) and [delivery plan](../02-plan/delivery.md) |
| 03 Build and 04 Test, F1–F8 | PASS | Exact declarations, checksum and checkout validation, attempt selection, import, replay, outcomes and explanations exercised by the suite and native run |
| F9 and X12 | PASS for implemented checks | Exact manual binding and rejection controls tested. Actual sign-off remains open |
| E1–E5, X1–X11, N1, T01–T17 and T20 | PASS for recorded cases | [Historical trace](../05-review/traceability.md) with current regression suite. Exhaustive fresh rerun of all historical variants is unverified. T03 and T12 retain transient-change and concurrent-swap limitations |
| N2 | PASS for fixed workload | Ten fresh decisions match on the same evidence. Duplicate import leaves the local attempt current |
| N3 | PASS for local execution | Offline Maven and local evidence. No new network-isolation claim |
| N4 and T18 | PASS | Ten of ten for correctness, latency and memory above |
| N5 and 05 Review | PASS for automated checks | XML, paths, receipts, export and package controls. Manual review of every historical disclosure remains open |
| N6 and T19 | FAIL | Last independent aggregate 11/12. Fresh exercise prepared, unadministered. Require 12/12 and each card within 60 seconds |
| N7 | BLOCKED | Independent reviewer must reproduce the chain after restart and record a decision |
| 06 Document | PASS | Guide, handoff and limitations recorded |
| 07 Ship | BLOCKED | Reproducible local artifact only. No release authorization |
| 08 Automate | PASS locally | Offline tests, pinned packaging and archive controls. Hosted CI remains unverified |
| Accessibility | BLOCKED | Manual keyboard, assistive technology, zoom, contrast and interruption review still required |
| Publication, hosting and submission | BLOCKED | Separate history review and approvals, public access, hosted checks and accepted evidence format pending |

Both TypeScript checks and the production build passed. LF and CRLF builds matched all five deployment inputs. The static Edge suite covered five widths, four axe scans, offline opening and seven private path denials. The live suite passed 24 actions across 85 CLI calls and 20 HTTP checks. Timeout, cleanup barrier, expiry, server loss and offline gate closure passed. Three live axe scans reported zero violations with color contrast unresolved. Keyboard checks reached the skip link, scenario buttons, history and retry. STALE at 320 CSS pixels had no page overflow. Replay labels shorten revisions. Check full hashes separately in the live view. Test high contrast, reduced motion, zoom, screen reader announcements and focus recovery manually. Archive controls accepted the valid fixture and rejected eight invalid variants.

## Independent review

Use the [human procedure](human-review.md) with the new private cards, packet and application identity above. Replace the historical case count with 62. Keep the facilitator key private. Review both fee-rule exports separately. Follow the [manual checklist](owner-checklist.md) against this build and the [publication method](publication-method.md). Do not transfer a decision across commits.

## Competition form worksheet

The [organizer form](https://docs.google.com/forms/d/e/1FAIpQLScmhNGybHj5MBDIqfYy_u_bZWBR7xec9_VbiInaSVbRYESVjg/viewform) requires an individual new project started and submitted within one month of workshop attendance, all eight stages, public source with history, AGENTS.md and tests, one supported evidence file up to 10 MB and a live or runnable release link with instructions. It welcomes additional automation. N4, N6 and N7 are internal acceptance criteria. None is listed as an organizer threshold. The [challenge overview](https://www.geeksforgeeks.org/build-with-codex) also mentions a public post. Confirm the workshop window separately from the owner's 31 December 2026, 19:43 IST target.

- Proposed title — EvidenceFlow | Exact-revision test verification
- Summary — EvidenceFlow checks whether the latest local JUnit run covers the required tests for the Git revision under review. It explains blocked results, preserves previous attempts and separates test eligibility from human release approval.
- Owner fields — confirm name, email, registered Codex email and actual workshop date privately.
- Repository and runnable release — provide only verified public links after approval. A static replay alone cannot demonstrate local execution.
- Evidence — the form requests comprehensive chat, response, time, model, effort, token and capability records. This screened draft contains summaries and known gaps. Confirm that redacted summaries and ZIP format are accepted before submission. Do not attach raw session logs.
