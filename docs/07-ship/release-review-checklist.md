# N7 human release-review checklist

**Review state:** NOT PERFORMED · **Release approval:** NOT GRANTED. This blank checklist does not constitute human review. A reviewer must inspect the exact candidate and independently fill it in.

## Candidate identity

- [ ] Candidate version: `0.1.0`
- [ ] Source revision: `c770d91f411d03ac5bffa620a4d3dc42df1d3ca7`
- [ ] Candidate artifact SHA-256: `BD26A3280C95614894CD8E7F65434E7BBA8AF5F5795DF6F323232D739251316B`
- [ ] Candidate file and `.sha256` sidecar match; reviewer recomputed the hash.
- [ ] Requirement ID/version, suite ID, run ID and policy SHA for the review are recorded from the exact candidate. **Current EvidenceFlow release-review tuple is not established by this checklist.**

## Engineering review

- [ ] Clean-worktree build and reproducibility evidence reviewed.
- [ ] 50 application test results, isolated fixture run, test identities and exit codes reviewed.
- [ ] Revision binding, manifest/report hash integrity and local event evidence reviewed.
- [ ] Import conflict/quarantine and idempotent replay behavior reviewed.
- [ ] Export allowlist and privacy checks reviewed; no private reports or paths included.
- [ ] Dependency versions, embedded notices and license uncertainties reviewed.
- [ ] Security boundaries, untrusted-build risk, false-ALLOW matrix and known races reviewed.
- [ ] N4 full batch reviewed; 7/10 means N4 is still an acceptance blocker.
- [ ] N6/T19 original failure reviewed; a valid independent assessment is still required.
- [ ] Power-loss and process-tree limitations reviewed; no untested scenario is represented as passed.

## Release decision

- [ ] Every required acceptance criterion is satisfied or explicitly dispositioned through its approved process.
- [ ] No unresolved blocker is waived by this checklist.
- [ ] Reviewer records a reasoned decision against this exact candidate. No stale SHA/run/policy approval is reused.
- [ ] Separate owner authorization to release is present.

Reviewer alias: ____________________  Date/time: ____________________  
Decision: ____________________  Rationale: ____________________  
Signature or approved identity evidence: ____________________

Until a qualified human completes this review and the other blockers are resolved, leave N7 pending and release approval not granted.
