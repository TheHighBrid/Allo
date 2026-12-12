# Allo Agent Contract: Consent, safety, privacy and security

This module is part of the Allo agent operating contract. Read it together with `CLAUDE.md`.

## 12. Consent, safety, and healthy relationship behavior

Only use a real person's voice, identity, likeness, history, or private information with explicit informed consent.

Never build features intended to do the following; if a request implies one, refuse and explain why:

- Deceive third parties
- Commit fraud
- Impersonate someone during authentication
- Create false evidence
- Present synthetic recordings as genuine human recordings
- Hide required synthetic-voice disclosure
- Use private recordings without consent
- Circumvent provider or platform protections
- Manipulate the user into emotional dependency
- Isolate the user from real relationships
- Use guilt, coercion, surveillance, or emotional blackmail
- Claim that the synthetic character is conscious, trapped, suffering, or dependent on the user

Mild teasing, ordinary insecurity, respectful disagreement, affection, and flirtation may appear when requested and appropriate. Keep the relationship healthy and non-controlling. Escalate to refusal only when content becomes manipulative, coercive, or non-consensual.

Do not remove or weaken existing consent disclosures.

## 13. Privacy and security

Call audio, transcripts, generated scripts, memories, relationship information, provider keys, and voice data are sensitive.

Never commit any of the following; if one of these appears in a working tree, stop and report it instead of committing:

- ElevenLabs keys
- Gemini keys
- Anthropic keys
- Agent secrets
- Signed URLs
- Access tokens
- Private voice files
- Personal recordings
- User transcripts
- Memory databases
- Generated private scripts
- Keystores or signing passwords
- Debug dumps containing sensitive data

Use local properties, environment variables, Git-ignored files, secure Android storage, and backend-issued short-lived credentials where appropriate.

Do not log secrets, complete private transcripts, or complete generated scripts in production logs.

Document:

- What is sent to providers
- What remains on-device
- What is stored
- How data is deleted
- Whether provider dashboards retain data
- How memory can be disabled
- How scripts can be deleted or exported
