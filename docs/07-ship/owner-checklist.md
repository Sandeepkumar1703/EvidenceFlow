# Owner checklist for the 24d2d84 application

Local review only. Release approval NOT_GRANTED. [Candidate dossier](candidate-validation.md) · [Independent review](candidate-review.md)

## Manual accessibility

Use the reviewed static build and an authorized local session on Windows. Test one narrow and one desktop viewport. For each step record browser, assistive technology version, viewport, state, observed result and defect privately. A blocked or untested step stays open.

- [ ] Without a mouse, use Tab, Shift+Tab, Enter and Space. Follow skip navigation, scenario buttons, expandable history, proof and retry. Confirm the visible focus order, no traps and no hidden controls receiving focus.
- [ ] With Narrator or NVDA, navigate headings and landmarks. Check button names and expanded states. Verify that a changed verdict, gate, busy state, timeout and disconnection are announced once and read in context.
- [ ] Compare stale and failed handoffs. Full target and tested hashes, reason, counts and next action must be discoverable without relying on color. Check short and long strings by keyboard at 200% zoom and 320 CSS pixels.
- [ ] Check high contrast, forced colors and reduced motion. Measure text contrast on badges, secondary text, links, disabled controls and focus indicators. Check active text at 4.5 to 1 for normal text or 3 to 1 for large text, and meaningful UI graphics at 3 to 1.
- [ ] Inspect keyboard focus and announcements during pairing, approval, navigating to examples and returning, loss of connection and recovery. A disconnected or expired UI must never suggest release permission.
- [ ] Record any axe incomplete checks separately. Preserve screenshots without pairing details or local paths. Retest fixes on a newly identified build.

## Publication sequence for the owner

1. Resolve historical privacy first. The private branch and the last locally recorded remote-tracking snapshot contain individual assessment material. Keep the originals restricted. Decide whether to obtain documented informed permission for disclosure or authorize a separate sanitized history with retained attribution. A later deletion, a mailmap or changing future email settings cannot clear earlier objects. Inspect every ref intended for publication, repository metadata, artifacts, logs and downloadable archives. Do not turn the existing repository public as a shortcut.
2. Recheck competition rules, workshop eligibility, permitted evidence formats and time zone directly with the organizer. The target of 31 December 2026 at 19:43 IST is owner-selected and unverified. Complete independent tests, manual accessibility and [human review](candidate-review.md). Record an actual release decision. Approval of local preparation does not authorize external actions.
3. After separate permission for private remote updates and hosted CI, verify the approved destination and branch, compare the remote history with local ancestry and review workflow permissions. Push only the reviewed branch by normal fast-forward to the approved private destination. Stop on divergence. Never push all refs. Record the full remote SHA, compare with the local SHA and retain the workflow URL, job IDs, logs and timestamps privately.
4. On that SHA inspect both Windows jobs in .github/workflows/ci.yml. Confirm Java 21, Maven 3.10.3, backend test counts, no skips, Node 24, both TypeScript checks and the build. A green build alone does not establish asset equality. Verify the five SHA256SUMS entries independently and check the logs for sensitive material. The workflow does not perform independent human review or all browser checks.
5. For a sanitized or changed commit, rebuild and bind a fresh dossier and draft to its exact history. Confirm the submission ZIP identifies the approved evidence revision and its documented application ancestor. Recheck byte size, allowlist, disclosures, checksums and privacy. Replace the local draft label only through explicit approval and a reviewed release process. Do not submit this draft as released.
6. Only after explicit public-repository authorization, publish the reviewed history with source, tests, license, notices, README and AGENTS.md. Verify anonymous read access to the intended revision without exposing other branches or private evidence.
7. After separate static deployment authorization, use a clean offline build with the locked dependencies. Compare review/upload against SHA256SUMS. Publish only app.js, index.html, mark.svg, style.css and the reviewed static host configuration vercel.json. Treat the configuration as deployment input. Exclude the repository root, runtime, server, API and caches. Verify the served asset bytes, response headers, navigation, keyboard access, simulation label and absence of API requests. Keep the Windows worker loopback-only. Do not publish a localhost URL.
8. With submission authorization, verify public URLs in a signed-out browser. Check whether a runnable local release link is also required. Attach only the approved archive below 10,000,000 bytes. Review the form, submit once and keep receipt and timestamps private.

## Proposed description

EvidenceFlow checks whether a test report actually supports the revision under review. The Java CLI verifies suite completeness, Git identity and evidence integrity. A controlled Windows application runs real tests on generated fixtures. The browser-only demonstration replays scenarios. A passing test gate still requires a separate human release decision.

Public repository ___ · hosted run ___ · static demo ___ · runnable release ___ · approved evidence SHA-256 ___ · receipt ___
