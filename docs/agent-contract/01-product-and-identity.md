# Allo Agent Contract: Product and identity

This module is part of the Allo agent operating contract. Read it together with `CLAUDE.md`.

## 2. Product identity

Allo is a native Android application written in Kotlin and Jetpack Compose. It recreates the useful visual and functional qualities of an iPhone call interface while remaining legally distinct and technically maintainable.

The verified repository currently includes components for:

- Incoming, outgoing, and active simulated calls
- Dial pad, ringtone, vibration, timer, mute, speaker, keypad, and DTMF
- Gemini Live and ElevenLabs voice-provider paths
- Real-time microphone capture and PCM playback
- Provider configuration in the app
- Persistent memory storage and post-call memory extraction
- Conversation watchers
- Scheduled call flows
- Consent disclosure
- Android unit tests
- GitHub Actions APK builds

Do not assume the structure remains unchanged. Inspect the current repository before every meaningful task.

## 4. Two-mode product architecture

Live Call Mode and Script Studio must use shared domain services where appropriate; any deliberate exception must be justified in the pull request that introduces it.

Prefer explicit boundaries around:

- Persona and identity
- User profile
- Relationship context
- Long-term memory
- Recent-call summaries
- Current emotional state
- Prompt and context assembly
- Live conversation transport
- Script generation
- Speech recognition
- Text-to-speech
- Audio capture and playback
- Session configuration
- Local persistence
- Consent and disclosure

A strong target architecture may include interfaces or components similar to:

- `PersonaRepository`
- `MemoryRepository`
- `RelationshipContextRepository`
- `KenzaContextAssembler`
- `ConversationProvider`
- `ScriptGenerator`
- `TtsRenderer`
- `AudioInput`
- `AudioOutput`
- `CallSessionController`
- `ScriptRepository`

Names must follow the current codebase. Do not create abstractions only for appearance. Add them when they improve testability, provider replacement, shared context, or maintainability. If a naming or abstraction deviation is unavoidable, document the reason next to the code.

## 5. Shared Kenza context

Create one layered Kenza context model used by both live conversations and generated scripts.

Recommended layers:

1. **Core identity**
   - Name
   - Background
   - Stable personality traits
   - Values
   - Boundaries
   - Interests
   - Communication style
   - Humor style
   - Ambitions and long-term goals

2. **User profile**
   - Verified facts about the user
   - Preferences
   - Work and projects
   - Communication style
   - Important relationships
   - Current challenges

3. **Relationship context**
   - Shared history
   - Important dates
   - Shared jokes
   - Recurring rituals
   - Emotional patterns
   - Future plans

4. **Recent memory**
   - Compact summaries of recent calls
   - Current events
   - Promises
   - Open questions
   - Follow-ups

5. **Current context**
   - Active call transcript or current script request
   - Current mood
   - Current topic
   - Current goal

6. **Retrieved memory**
   - Only relevant memories selected by topic, recency, importance, confidence, and emotional significance

Do not inject every stored memory into every interaction.
