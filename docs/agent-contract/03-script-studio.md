# Allo Agent Contract: Script Studio, providers and TTS

This module is part of the Allo agent operating contract. Read it together with `CLAUDE.md`.

## 8. Kenza Script Studio requirements

Script Studio is not a chat page and not a generic text generator. It is a specialized one-sided phone-call production system.

The detailed product and engineering specification is in:

`docs/KENZA_SCRIPT_STUDIO_SPEC.md`

### Core behavior

Generate one complete call script containing only Kenza's audible side.

Never generate the listener's spoken dialogue, except for a clearly labelled one or two word placeholder when a provider technically requires it. The listener must be implied through:

- Pauses
- Kenza's reactions
- Follow-ups
- Corrections
- Topic transitions
- Laughter
- Changes in tone
- Longer listening periods

The output must feel like a real couple speaking privately by phone, not like an audiobook, speech, monologue, romance novel, meditation, interview, customer-service interaction, or assistant response. If a requested mode intentionally differs, label the exception explicitly in the script metadata.

### Supported durations

Support approximately:

- 10 minutes
- 15 minutes
- 20 minutes
- 30 minutes
- 45 minutes
- Custom durations within that range

Estimate total duration using both spoken words and listener-response time.

Approximate planning ranges:

| Total call | Kenza spoken words | Listener response time |
|---|---:|---:|
| 10 minutes | 650 to 950 | 30% to 45% |
| 15 minutes | 950 to 1,400 | 30% to 45% |
| 20 minutes | 1,300 to 1,900 | 30% to 45% |
| 30 minutes | 2,000 to 2,900 | 30% to 45% |
| 45 minutes | 3,000 to 4,300 | 30% to 45% |

These ranges are guides, not padding targets.

### Script request fields

Support structured inputs such as:

- Call length
- Time of day
- Date or season
- Language
- Kenza location
- Listener location
- Relationship stage
- Current relationship mood
- Call reason
- Main topics
- Recent events
- Important memories
- Current problems
- Future plans
- Kenza mood
- Listener likely mood
- Affection level
- Humor level
- Flirtation level
- Content boundaries
- Ending style
- Script mode

Script modes may include:

- Casual daily call
- Before-sleep call
- Missing-you call
- Playful call
- Supportive call
- Relationship check-in
- Storytelling call
- Future-planning call
- After-argument call
- Surprise call
- Custom scenario

### Script quality rules

Scripts must satisfy the following, unless the user explicitly requests a labelled stylistic exception:

- Sound spoken rather than written
- Use short and medium-length turns
- Vary pause lengths
- Include meaningful listener space
- Use subtle TTS-friendly performance directions sparingly
- Contain multiple connected topics
- Include a subtle emotional arc
- Give Kenza independent agency, opinions, stories, responsibilities, goals, and boundaries
- Use memory naturally rather than listing facts
- Avoid major invented biographical details
- Avoid repetitive affection, filler, and generic reassurance
- Avoid constant questions and constant agreement
- End for a believable reason
- Remain pronunciation-friendly

### Required generated output

A generated script should contain production metadata, the complete one-sided TTS script, and a compact continuity report.

The app may store structured fields separately instead of requiring literal headings inside the final TTS playback text.

Required metadata includes:

- Call title
- Estimated total duration
- Estimated Kenza speaking time
- Language
- Call mode
- Starting mood
- Core topics
- Memories used
- TTS format

Post-script continuity data includes:

- Continuity notes
- Memories referenced
- Candidate new memories
- Unresolved topics
- Pronunciation notes

## 9. Script generation provider strategy

Claude Sonnet is the development agent responsible for implementing the feature. Do not confuse the coding agent with the runtime model inside the APK.

Do not add a paid runtime provider or embed an Anthropic API key without explicit approval.

Use a provider-neutral `ScriptGenerator` boundary.

An initial implementation may use the app's existing user-supplied Gemini API key because the repository already has a Gemini integration. It must remain replaceable.

Future implementations may support:

- A secure backend using Claude or another model
- Gemini text generation
- A local model
- Manual prompt-package export for Claude Sonnet
- Offline demo scripts

For any public distribution, do not embed long-lived private provider keys in the APK. Use a backend or signed-session mechanism.

Always distinguish the following, and document any category that does not apply:

- Free local or demo functionality
- User-supplied provider functionality
- Paid provider usage
- Features requiring a backend
- Features disabled because configuration is missing

## 10. Script Studio user experience

The final Android experience should support:

1. Open Script Studio from the home experience.
2. Create a new script request.
3. Select duration, mode, language, tone, topics, memories, and boundaries.
4. Generate with progress and cancellation.
5. Review the result before TTS playback.
6. Edit any line or production note.
7. Regenerate the full script or a selected segment.
8. Save drafts locally.
9. Duplicate and rename scripts.
10. Delete scripts with confirmation.
11. Segment long scripts without breaking conversational continuity.
12. Copy or export clean TTS text.
13. Export structured metadata and memory candidates.
14. Render or play the script through an approved TTS provider.
15. Pause, resume, seek, and stop playback.
16. Show a clear synthetic-voice disclosure before rendering or sharing.
17. Review candidate memories before durable storage.

Demo mode must allow the user to explore the UI with sample scripts without provider configuration or paid usage; where a demo limitation exists, label it in the UI.

Do not make a control appear functional when it is not implemented. Clearly disable or label unavailable controls.

## 11. TTS requirements

Write and render for spoken audio.

Use:

- Punctuation for rhythm
- Pronounceable names
- Words instead of ambiguous numeric strings where needed
- Short paragraphs
- Consistent pronunciation
- Provider-supported pause or SSML syntax only when explicitly supported

Do not assume all ElevenLabs voices support all SSML tags.

For long calls, segment audio into logical conversational sections. Do not cut in the middle of a listener-response sequence or emotional beat.

The TTS layer should support cancellation, playback progress, resource cleanup, and provider errors.
