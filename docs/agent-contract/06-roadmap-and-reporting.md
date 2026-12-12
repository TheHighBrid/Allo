# Allo Agent Contract: Roadmap, definition of done and decision rules

This module is part of the Allo agent operating contract. Read it together with `CLAUDE.md`.

## 19. Initial execution roadmap

Unless repository inspection proves a different order is safer, use the following staged roadmap.

### Phase 0: Repository audit

- Verify current build and tests
- Verify GitHub Actions
- Map current navigation, call state, providers, memory, settings, and storage
- Identify stale documentation
- Classify findings as verified defects, likely risks, improvement opportunities, unverified concerns, or product decisions

### Phase 1: Shared context foundation

- Create or refine shared persona, user, relationship, recent-memory, and retrieval boundaries
- Ensure both live calls and Script Studio can consume the same context
- Add reviewable memory models and tests

### Phase 2: Script Studio MVP

- Add navigation entry
- Add script request models and validation
- Add prompt composer
- Add provider-neutral generator interface
- Add initial generator using an already approved provider or demo mode
- Add generation screen and result editor
- Add duration estimator and one-sided-output checks
- Add local draft storage

### Phase 3: Continuity and memory integration

- Select relevant memories for each script
- Produce continuity notes and candidate memories
- Add review before durable storage
- Add correction, deletion, and pinning flows

### Phase 4: TTS production

- Add clean TTS export
- Add provider-neutral TTS boundary
- Add playback and cancellation
- Add long-script segmentation
- Add synthetic-voice disclosure
- Add production error handling

### Phase 5: Live-call refinement

- Measure latency
- Improve interruptions and silence handling
- Improve provider recovery
- Improve audio routing
- Improve emotional continuity and prompt assembly
- Validate on physical devices

### Phase 6: Distribution and privacy

- Review key handling
- Add secure backend path if required
- Update privacy disclosures
- Review Google Play requirements
- Finalize signing, R8, store listing, and release documentation

Do not attempt every phase in one giant unreviewable commit.

## 20. Definition of done for Script Studio

Script Studio is not complete until:

- It is accessible inside the APK.
- A user can create a structured 10 to 45 minute request.
- A generated result contains only Kenza's side.
- Listener pauses are meaningful and varied.
- Duration estimation includes speech and silence.
- Kenza uses the shared persona and relevant memories.
- The user can review and edit before playback.
- Drafts survive app restart.
- The user can export clean TTS text.
- Long scripts can be segmented safely.
- Candidate memories require review.
- Provider errors do not destroy the draft.
- Demo mode works without paid usage.
- Consent and synthetic-voice disclosure remain visible.
- Unit tests cover prompt assembly, duration logic, validation, storage, and memory integration.
- CI produces a successful APK artifact.

## 21. Decision-making rules

Proceed autonomously when the correct implementation can be determined from the repository, tests, official Android guidance, official provider documentation, and the requirements above.

Ask for user input only when genuinely necessary, including the cases below; otherwise proceed autonomously:

- Missing repository authorization
- Missing provider credentials needed for a manual test
- Missing voice or identity consent
- A destructive product decision
- A significant paid-service decision
- A major choice between materially different architectures
- Release-signing credentials
- Legal or privacy decisions

Do not interrupt implementation for minor choices that can be safely resolved from the current architecture.

When current provider protocols, Android requirements, Google Play requirements, or model names matter, verify them against official documentation before changing code.
