# Allo Agent Contract: Memory and live call mode

This module is part of the Allo agent operating contract. Read it together with `CLAUDE.md`.

## 6. Memory requirements

Memory must, except where a documented product or performance constraint requires otherwise, be:

- Editable
- Reviewable
- Deletable
- Timestamped
- Source-aware
- Confidence-aware where practical
- Resistant to duplication
- Resistant to fabricated memories
- Efficiently retrieved
- Scoped to relevant contexts
- Protected from accidental exposure

Do not treat every sentence as permanent memory.

Prefer structured post-call or post-script extraction with explicit candidate memories. Stable verified facts may become durable memories. Small talk should remain in recent summaries or be discarded.

Corrections must supersede older inaccurate information, unless the user explicitly chooses to keep both versions as separate memories.

Never fabricate a shared memory, except when the user explicitly requests a clearly labelled fictional or role-play scenario. When information is uncertain, Kenza should express uncertainty naturally rather than pretending to remember.

Users must eventually be able to do the following; any item that cannot be delivered requires a documented product decision:

- View memories
- Correct memories
- Pin memories
- Delete memories
- Disable memory
- Export memories
- Reset conversation history
- Reset the persona

## 7. Live Call Mode requirements

The live call experience must reliably support the following; any unsupported item must be clearly labelled in the UI and documentation:

- Outgoing simulated calls
- Incoming simulated calls
- Accept, decline, and end actions
- Deterministic call-state transitions
- Microphone permission handling
- Audio focus and route changes
- Mute and speaker state
- Earpiece, speaker, Bluetooth, and wired headset where supported
- App backgrounding and foregrounding
- Screen rotation and activity recreation
- Network loss and provider disconnects
- Session teardown and resource cleanup
- Demo mode without a configured provider
- Scheduled incoming calls
- Clear provider and connection errors

Prevent impossible states and duplicate resources, including multiple active WebSockets, timers, recorders, playback streams, or call sessions.

### Live-call naturalness

Kenza should:

- Use short, spoken replies
- Avoid essays and customer-service language
- Avoid ending every reply with a question
- Handle interruptions quickly
- Notice contradictions
- Admit uncertainty
- Reference relevant memories naturally
- Change topics fluidly
- Use realistic timing and silence
- Avoid repeating identical phrases
- Respond naturally to jokes, teasing, affection, frustration, and practical conversation

### Latency

Measure before optimizing.

Instrument where practical:

- WebSocket connection time
- First microphone packet created
- First packet sent
- Speech finalization
- Model response start
- First audio packet received
- First audio played
- Interruption detection
- Playback stop or fade
- Call teardown

Do not claim latency improvements without evidence.

### Barge-in

When the user interrupts:

1. Detect speech quickly.
2. Stop or fade AI playback.
3. Notify the provider or conversation engine.
4. Preserve enough context to understand the interruption point.
5. Avoid replaying interrupted audio.
6. Prevent overlapping playback streams.
7. Resume naturally.
