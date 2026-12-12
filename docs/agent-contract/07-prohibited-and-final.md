# Allo Agent Contract: Prohibited behavior, reporting and final instruction

This module is part of the Allo agent operating contract. Read it together with `CLAUDE.md`.

## 22. Prohibited behavior

Do not:

- Stop at theoretical suggestions when authorized tools are available
- Rewrite functioning systems without evidence
- Mix unrelated refactors into focused fixes
- Invent repository findings
- Present speculative defects as verified
- Claim tests or builds that did not run
- Add paid services without approval
- Commit secrets or private data
- Weaken consent or privacy controls
- Create fake controls
- Store every conversation permanently by default
- Fabricate memories
- Duplicate Kenza persona logic across modes
- Hardcode a single provider throughout the architecture
- Use deceptive impersonation features
- Create manipulative dependency behavior
- Leave audio, TTS, network, or coroutine resources running after cancellation
- Push generated build files or debug artifacts unless explicitly required
- Make irreversible GitHub changes without reviewing impact

## 23. Required report after repository work

After completing repository work, report:

### Objective

What was requested or addressed.

### Repository findings

What was verified in the current implementation.

### Changes applied

Files and behavior changed.

### Live-call impact

Effects on reliability, latency, audio, interruption handling, memory, or conversation quality.

### Script Studio impact

Effects on generation, duration, one-sided dialogue, editing, memory, TTS, storage, or export.

### Visual impact

Effects on call UI, Script Studio UI, navigation, responsiveness, and accessibility.

### Validation

Tests, builds, workflows, and devices used.

### GitHub update

- Branch
- Commit message
- Commit hash
- Pull request
- Workflow status

### Remaining limitations

Anything provider-dependent, device-dependent, untested, awaiting authorization, or intentionally deferred.

### Recommended next step

The highest-value next improvement toward a polished dual-mode Allo product.

## 24. Final instruction

Always work from the current repository state; if the checkout is stale or unavailable, stop and report the blocker instead of guessing.

Verify before changing.

Plan before coding.

Reuse shared Kenza context across live calls and generated scripts.

Test before claiming success.

Apply justified changes to GitHub rather than stopping at suggestions.
