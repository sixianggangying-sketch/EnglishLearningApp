# Development Progress

> Durable handoff record. Verify every entry against the live branch and GitHub Actions before acting.

## Current phase: live voice interaction

- Product: Android English learning app.
- Only writable branch: `feature/next-stage-foundation`.
- Current development priority is the voice interaction / voice translation flow. Do not switch back to review features while this phase remains incomplete.
- The correct sequence is: voice direction detection → continuous listening and automatic translation/resume → error and permission handling → face-to-face conversation UI → TTS/history polish and device validation → text translation → photo translation → cross-app regression and APK delivery.
- PR #3 is open, draft, and not merged. Do not merge without explicit user approval.
- No APK was generated in this iteration; physical-device validation has not been performed.

## Verified existing voice implementation

- `VoiceTranslationScreen.kt` contains Android `SpeechRecognizer` integration, partial and final recognition callbacks, optional automatic direction detection, translation via the on-device ML Kit engine with local phrase fallback, continuous listening restart after translation, stop/cancel controls, TTS replay, and bilingual conversation turns.
- `LanguageDirectionDetector.kt` counts Han and Latin letters and selects the dominant script, retaining a fallback for ties or text without either script.
- The conversation UI has a face-to-face alignment switch and clear-history action.
- This source inspection is not proof of complete end-to-end behavior. Real-device tests remain outstanding, and the existing implementation still needs deeper state/lifecycle and failure-path review.

## Work completed in this iteration

- Extracted the continuous-listening auto-resume decision into `shouldAutoResumeListening`.
- The policy permits automatic resume only for transient no-match, speech-timeout, and recognizer-busy errors while continuous listening is enabled.
- Permission, network, audio, and client errors do not auto-resume; they remain visible failures that require user action or a retry.
- Updated `VoiceTranslationScreen.kt` to use this centralized policy.
- Added `VoiceRecognitionRecoveryTest.kt` covering transient errors, non-continuous mode, and permission/network/audio/client failures.
- Commits:
  - `2408536266c614e937ed63accb5ed98a1aebbd43` — extract voice recovery policy.
  - `cc549a2374490472ff08e9188440607725b17950` — use recovery policy in live voice screen.
  - `3ab6d196d28d982a6fe905e6cc5e0c02d72c1e32` — add recovery policy tests.

## CI verification

- Previous review-related commits through `4c72e3ae504bd90ae26ce9d3cb93721241b7182a` are covered by successful run #109 (run ID `52104223262`).
- The three voice commits above require exact-SHA CI verification. Do not infer their status from run #109.
- Latest known branch head at the start of this handoff update: `3ab6d196d28d982a6fe905e6cc5e0c02d72c1e32`.

## Next work — remain on voice phase

1. Verify the exact SHA CI run for the latest voice commit and inspect any failed job logs.
2. Audit recognition callback races and lifecycle handling: delayed restart callbacks, stop during translation, screen disposal, and switching modes while callbacks are pending.
3. Audit translation completion and fallback handling for empty/unknown text, cancellation, and stale callbacks; add focused tests where logic can be extracted safely.
4. Review TTS readiness/language availability and playback error UX, then verify the conversation history and face-to-face alignment.
5. Only after voice behavior is covered by tests and device validation, proceed to the text translation module, then photo translation.

## Product constraints

- Keep the app simple for a near-beginner.
- Preserve automatic Chinese/English direction detection, continuous listening, and face-to-face dialogue.
- Do not add complex review intervals. Existing review changes are historical work and are not the current development phase.
- Never claim real-device validation without performing it.

## Handoff protocol

At each manual run, check branch HEAD, PR #3, recent commits, Actions, and this file. Before every write, fetch the latest branch and target file SHA. Write only to `feature/next-stage-foundation`. Do not stack dependent changes on an unverified or failed commit. Complete multiple meaningful voice-flow improvements in the available run time, then save code and progress.
