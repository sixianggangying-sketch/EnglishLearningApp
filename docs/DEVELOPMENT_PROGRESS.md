# Development Progress

> Durable handoff record. Verify every entry against the live branch and GitHub Actions before acting.

## Current phase: live voice interaction

- Product: Android English learning app.
- Only writable branch: `feature/next-stage-foundation`.
- Current priority is real-time voice interaction / voice translation. Do not switch to review features while this phase remains incomplete.
- Sequence: automatic language/direction detection → continuous listening and automatic translation/resume → error/permission/lifecycle handling → face-to-face conversation UI → TTS/history polish and device validation → text translation → photo translation → cross-app regression and APK delivery.
- PR #3 remains open, draft, and unmerged. Do not merge without explicit user approval.
- No APK was generated in this run; physical-device validation has not been performed.

## Verified voice implementation

- `VoiceTranslationScreen.kt` uses Android `SpeechRecognizer`, partial/final recognition callbacks, optional automatic Chinese/English direction detection, ML Kit on-device translation with local phrase fallback, continuous listening restart, stop/cancel, TTS replay, and bilingual conversation turns.
- `LanguageDirectionDetector.kt` counts Han and Latin letters and selects the dominant script, retaining the prior direction on ties/no-script input.
- The face-to-face conversation layout has alignment switching and clear-history controls.
- Source presence is not end-to-end completion evidence. Permission, lifecycle, callback races, TTS and device behavior still need deeper validation.

## Work completed

### Previous voice recovery policy

- Extracted `shouldAutoResumeListening`: only no-match, speech-timeout and recognizer-busy errors can auto-resume, and only while continuous listening is active.
- Added tests for transient errors and non-recoverable permission/network/audio/client errors.
- Commits:
  - `2408536266c614e937ed63accb5ed98a1aebbd43`
  - `cc549a2374490472ff08e9188440607725b17950`
  - `3ab6d196d28d982a6fe905e6cc5e0c02d72c1e32`

### Current run: stale callback and lifecycle protection

- Added pure policy `shouldRestartVoiceSession(continuousListening, generationMatches, recognizerAvailable)`.
- All three delayed restart paths (recognition error, blank recognition result, and post-translation restart) now check the session generation and recognizer identity before restarting. A stop or new listening session invalidates previously scheduled restarts.
- Incremented the voice session generation when a new listening session begins and when the user presses Stop.
- Added a regression test covering valid restart and each invalidation condition.
- On screen disposal, invalidate the current translation request and disable continuous listening before cancelling/destroying the recognizer. This prevents a late translation callback from updating the disposed screen.
- Commits:
  - `7aa195eb0f38fac17fa2ffa4c8c38499ddd8611b` — extract stale-session restart guard.
  - `0be74bcf5b7db0db45b99ff2dfd251b74ca5f242` — guard all delayed restart paths and invalidate on stop/new session.
  - `c8e87c6f767c14db414b67a6fe0c0b340f19bb8a` — test stale-session restart guard.
  - `4220acd3460e1e1e2ef0e3cfefd1a92872257782` — invalidate translation callback on screen disposal.

## CI verification

- Run #113, ID `52105144679`, exact SHA `841abf962b1d859e65477dfb134633397a234bc8`: **success**, including unit tests.
- Run #114, ID `52105540696`, exact SHA `7aa195eb0f38fac17fa2ffa4c8c38499ddd8611b`: in progress at last check.
- Run #115, ID `52105553204`, exact SHA `0be74bcf5b7db0db45b99ff2dfd251b74ca5f242`: in progress at last check.
- Run #116, ID `52105569273`, exact SHA `c8e87c6f767c14db414b67a6fe0c0b340f19bb8a`: queued at last check.
- Latest disposal change `4220acd3460e1e1e2ef0e3cfefd1a92872257782`: exact-SHA run not yet visible at last check.
- Do not claim the four latest voice commits passed until their own exact-SHA runs complete successfully.

## Next work — stay on voice phase

1. Poll runs #114–#116 and locate the exact-SHA run for `4220acd...`; inspect failed job logs and repair root causes.
2. Review TTS initialization races, language availability and playback failures; surface a clear fallback status rather than silently doing nothing.
3. Audit translation empty/unknown/error fallback behavior and ensure no invalid phrase is added to conversation history.
4. Review conversation history, replay language and face-to-face layout; add focused tests for extracted logic.
5. Continue with device validation when a suitable Android device is available. Only after voice is complete and evidenced, proceed to text translation, then photo translation.

## Product constraints

- Keep the app simple for a near-beginner.
- Preserve automatic Chinese/English direction detection, continuous listening, and face-to-face dialogue.
- Do not add complex review intervals. Review changes are historical and are not the current phase.
- Never claim real-device validation or APK generation without performing it.

## Handoff protocol

At each manual run, check branch HEAD, PR #3, recent commits, Actions, and this file. Before every write, fetch latest branch and target file SHA. Write only to `feature/next-stage-foundation`; never modify main or merge PR #3 without explicit approval. Continue multiple meaningful voice-flow work packages within the platform's available run time, and save progress before ending.

 
## Follow-up run: CI regression repair
- Confirmed exact-SHA CI outcomes for the previous voice-session commits: `7aa195e...` and `0be74bc...` passed; `c8e87c6...`, `4220acd...`, and progress-doc commit `f97dfeb...` failed in the unit-test compilation step.
- Root cause from GitHub Actions job log: `VoiceRecognitionRecoveryTest.kt:39:1 Syntax error: Expecting a top level declaration`. The delayed-restart test had been placed outside the test class due to an extra closing brace.
- Fixed the test class structure and moved `delayedRestartRequiresSameActiveSessionAndLiveRecognizer` inside `VoiceRecognitionRecoveryTest`.
- Fix commit: `55156a38e2c1dd5d122af765815597285c87d897`.
- Exact-SHA Actions run for this fix was not yet visible when checked. Do not mark the fix verified until its own run succeeds.
- Next: check Actions for `55156a38...`; then continue the TTS initialization/readiness and translation fallback audits. Keep the voice phase active.
