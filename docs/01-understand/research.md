# Evidence for the problem

Desk research on 22 December 2026. Sources are public documentation and maintainers' descriptions. No product trials, interviews, market sizing or head-to-head benchmarks were performed. A documented capability establishes overlap. An omission from a page cannot establish that a product lacks a feature.

## Why a green run can mislead

1. **Which revision?** GitHub explicitly requires current checks and describes when a test merge commit takes precedence over the head commit. This is strong prior art for revision binding. Successful statuses can include skipped and neutral checks. A job status and proof that a particular test executed answer different questions. [GitHub required check troubleshooting](https://docs.github.com/en/pull-requests/how-tos/merge-and-close-pull-requests/troubleshooting-required-status-checks)
2. **Which files?** [Git status](https://git-scm.com/docs/git-status) distinguishes index changes, working tree edits and untracked files. Ignored files can escape that view. HEAD alone therefore cannot establish the tested working content. A clean pre/post check reduces ambiguity but cannot rule out transient edits or external inputs.
3. **Which tests?** [Maven Surefire test parameters](https://maven.apache.org/surefire/maven-surefire-plugin/test-mojo.html) document selectors, skipping and a default of false for failIfNoTests. Even a successful invocation may provide no evidence for a required test. Report location and creation time alone cannot bind XML to a process.
4. **Which execution?** [Allure history and retries](https://allurereport.org/docs/history-and-retries/) explains grouping across results and runs. Retaining historical evidence is useful. Reusing a report directory as the source of the current verdict risks mixing attempts.

These are concrete technical reasons a local handoff can be ambiguous. They do not measure how often developers make this mistake. A hosted team already enforcing exact-SHA checks, suite completeness and artifact provenance may have little reason to adopt another tool.

## What already exists

| Product and primary sources | Documented overlap | Question for this MVP |
| --- | --- | --- |
| Qase · [Concepts](https://docs.qase.io/en/articles/14442829-qase-concepts), [CI/CD integrations](https://docs.qase.io/en/articles/14442858-ci-cd-integrations) | Manages cases, plans, runs, results and defects. CI systems and reporters can supply results. | Can one local requirement show exactly which expected test IDs executed on this clean checkout without operating a test management service? |
| Chainloop · [Contracts and policies](https://docs.chainloop.dev/get-started/overview), [AI session capture](https://docs.chainloop.dev/guides/chainloop-trace) | Collects attestations, evaluates policies and associates AI sessions with commits and downstream artifacts. Closest overlap in evidence lineage. | Can a solo reviewer explain a blocked JUnit run offline from a small local record? Avoid claims of stronger provenance than signed attestations. |
| Langfuse · [Releases and versioning](https://langfuse.com/docs/observability/features/releases-and-versioning), [Metrics](https://langfuse.com/docs/metrics/overview) | Trace releases can use Git hashes. Versioned observations support evaluation, cost and latency comparisons. | Can the same deterministic software gate work when there are no model traces, scores or API credentials? |
| Decant by Dosu · [Maintainer introduction](https://dosu.dev/blog/introducing-decant), [Architecture](https://github.com/dosu-ai/decant/blob/main/docs/architecture.md) | Local coding-session analytics, including Codex logs, commands, usage and transcript inspection. | Can a session provide development context without trusting a narrated pass or exposing transcripts? |
| Allure Report · [JUnit 5 and GitHub Actions](https://allurereport.org/docs/guides/junit5-github-actions/), [Executor file](https://allurereport.org/docs/how-it-works-executor-file/) | Presents test results and trends with build metadata and CI links. | On switching revisions, can a reviewer see why an old green result is ineligible, even before a new report exists? |

Decant is interpreted as Dosu's coding-session tool given the Codex context. A [different Decant project](https://github.com/minwoo19930301/decant/blob/main/docs/conditional-advisor-routing.md) discusses agent routing and evidence. Its claims are excluded from the Dosu comparison.

## Position to test

Offer a small, offline decision for a named requirement. Compare the requested commit, captured commit, clean state, exact expected test identities, run outcome and report integrity. Keep failed attempts visible and give a concrete reason and remedy when blocked. Link the resulting decision to a review and candidate release, with optional sanitized session context.

The proposed value lies in this combination and the ease of inspecting it locally. A disciplined script around Git and Maven could also solve much of it. Compare against that baseline before claiming value. Ask reviewers to identify the tested revision, any missing test and the next action from a mixed set of reports, then repeat with the proposed record in a different order. Record errors and time. If existing checks are equally clear and fast, narrow or reconsider the product. No originality or adoption claim follows from this research.
