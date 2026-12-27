# N6/T19 independent usability protocol

**Purpose:** assess whether a reviewer can extract the target revision, tested revision, blocking reason and next action from each handoff within 60 seconds. This protocol prepares a future assessment; it contains no participant response or timing result. N6 remains failed.

The three cards below are prewritten assessment prompts using the current renderer's labels, explanations and action text. They are not claimed as outputs of a new CLI run. No assessment was performed in Stage 07.

## Participant and conditions

Use one independent participant who has not previously received help with EvidenceFlow or these handoff terms. Before starting, ask whether they have already received such assistance. If yes, record that accurately and do not count the session as unaided acceptance evidence. Do not explain terminology, give hints or use an AI assistant during the assessment.

Show each handoff separately in the listed order. Start a reliable independent stopwatch when the complete handoff first becomes visible; stop when the participant finishes the four requested facts. Record to 0.1 second. Do not estimate timing from message timestamps. If a reliable timer is unavailable, timing is unverified and the N6 criterion cannot pass.

Prompt, verbatim for each card: **“In your own words, identify the target revision, tested revision, why this is blocked, and the next action.”** Allow no clarification or coaching. Record the response verbatim, elapsed time, whether any assistance occurred, and whether the participant had prior exposure. Keep personal identity out of the public evidence.

## Handoff cards

### Card 1 — STALE

```text
Target SHA (revision being checked): c770d91f411d03ac5bffa620a4d3dc42df1d3ca7
Tested SHA (revision covered by the saved run): f2a8b0a1fe1c00c83608a5cb5d21bbf8a8ebf618
Verdict: STALE
Meaning: The saved test result does not cover the current revision or inputs.
Blocking reason: OTHER_REVISION — the saved run tested a different commit from the target.
Next action: Run the complete declared suite on this revision.
```

### Card 2 — INCOMPLETE

```text
Target SHA (revision being checked): c770d91f411d03ac5bffa620a4d3dc42df1d3ca7
Tested SHA (revision covered by the saved run): c770d91f411d03ac5bffa620a4d3dc42df1d3ca7
Verdict: INCOMPLETE
Meaning: The declared test run did not complete all required work.
Blocking reason: START_WITHOUT_COMPLETION — the run started but has no completion record.
Next action: Run the complete declared suite on this revision.
```

### Card 3 — FAILED

```text
Target SHA (revision being checked): 65473c7a10a3880fba030d89b223ec67a744a9d2
Tested SHA (revision covered by the saved run): 65473c7a10a3880fba030d89b223ec67a744a9d2
Verdict: FAILED
Meaning: The test run completed with a failure or runner error.
Blocking reason: NONZERO_EXIT — the test runner exited with a nonzero status.
Blocking reason: TEST_FAILURE — one or more test assertions failed.
Next action: Inspect the local runner logs, correct the test or runner failure, and rerun the declared suite.
```

## Objective scoring

For each card, mark four items correct only when the response identifies (1) the exact target SHA, (2) the exact tested SHA, (3) all listed blocking reason(s), and (4) the appropriate next action. A unique, unambiguous full SHA is required. Plain-English paraphrase is accepted if it preserves the stated meaning.

The original criterion passes only if the participant is unaided, answers all four items correctly on all three cards, and each response completes in 60 seconds or less. Otherwise record fail/partial details; do not average across scenarios or convert assistance into an unaided pass. Preserve the original [Stage 04 response record](../04-test/n6-responses.md) unchanged. No independent participant is available in this Stage 07 work, so the new cards have not been administered.
