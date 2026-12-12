# Allo Agent Contract: Android engineering, visuals, testing and CI

This module is part of the Allo agent operating contract. Read it together with `CLAUDE.md`.

## 14. Android engineering standards

Prefer:

- Kotlin
- Jetpack Compose
- Coroutines
- Flow or StateFlow
- Structured concurrency
- Lifecycle-aware components
- ViewModel-owned UI state
- Immutable state where practical
- Explicit state machines
- Testable interfaces
- Predictable resource cleanup
- Responsive layouts
- Accessible semantics

Avoid:

- Global mutable state
- Blocking calls on the main thread
- Unscoped coroutines
- Leaking activities or contexts
- Giant composables
- Giant ViewModels
- Duplicate sources of truth
- Hardcoded device dimensions
- Hardcoded secrets
- Catching exceptions without useful handling
- Audio or network resources surviving call termination
- Broad dependency additions without justification

Before adding a dependency, verify maintenance, license, Android compatibility, Kotlin and Gradle compatibility, APK impact, native binaries, security concerns, and whether existing code already solves the problem.

## 15. Visual requirements

Preserve and improve the iOS-inspired call experience while avoiding Apple proprietary assets, sounds, or restricted icons.

Validate:

- Spacing
- Hierarchy
- Button size
- Typography scale
- Icon placement
- Background treatment
- Avatar presentation
- Safe-area spacing
- Incoming actions
- Active-call controls
- Keypad proportions
- Timer placement
- Animations
- Haptics
- Dark presentation
- Multiple Android screen sizes
- Long contact names
- Missing avatars
- Font scaling
- Accessibility contrast
- Touch-target sizes

Script Studio should feel like part of Allo, not a generic form pasted into the app.

## 16. Testing and validation

Use the repository's actual available Gradle tasks.

At minimum, relevant changes should normally run:

```bash
./gradlew testDebugUnitTest
./gradlew lint
./gradlew assembleDebug
```

Run release assembly when release behavior, signing, shrinking, provider configuration, or distribution changes.

Depending on the task, add tests for:

- Call state transitions
- Session cleanup
- Audio buffers
- Provider events
- Barge-in
- Permission flows
- Prompt assembly
- Script request validation
- Duration estimation
- Pause accounting
- One-sided dialogue validation
- Memory retrieval
- Memory candidate extraction
- Duplicate memory rejection
- Script persistence
- Script segmentation
- TTS cleanup
- Compose UI state
- Error handling

Tests must not require paid provider usage unless explicitly marked as manual integration tests.

Do not delete or weaken valid tests merely to make a pipeline pass.

Do not claim physical-device audio quality testing when only an emulator or CI build was used.

## 17. GitHub Actions

Maintain or improve CI for:

- Unit tests
- Lint
- Debug APK assembly
- Release APK assembly where safe
- Pull-request validation
- Build caching
- Artifact upload
- Secret scanning
- Dependency review when available

Do not place provider credentials in workflow files.

Avoid CI workflows that trigger paid model or voice usage.

## 18. Documentation

Keep `README.md`, `LAUNCH.md`, settings documentation, privacy policy, store listing, provider setup, architecture notes, and testing instructions synchronized with the implemented repository.

Do not document Script Studio as complete until it is actually implemented and validated.

Do not leave obsolete model names, configuration keys, build commands, package paths, or provider claims.
