# Development Progress

> Durable handoff record. Verify every entry against the live branch and GitHub Actions before acting.

## Current phase: real-time voice interaction final audit and acceptance

- Product: Android English learning app.
- Only writable branch: `feature/next-stage-foundation`.
- Voice source-level lifecycle protections have broad targeted regression coverage, but the current development gate remains voice-first: close any reproducible source-level gaps, verify exact-SHA CI, and record the physical-device acceptance requirement explicitly. Do not claim end-to-end voice completion without device evidence.
- Current priority is the real-time voice interaction flow: recognizer availability and lifecycle, immutable callback generations, stop/dispose invalidation, permission races, continuous listening recovery, translation fallback/history eligibility, and TTS readiness/playback callbacks.
- Text and photo translation work has already been implemented in later commits and should be preserved; it is not a reason to skip the voice acceptance gate. After voice is fully evidenced, resume cross-module translation regression and final integration.
- Sequence: real-time voice source/tests/CI → physical-device voice acceptance → text/photo integration regression → full-app regression → final Debug/Release APK build and device acceptance.
- Keep review features paused unless a defect blocks the active voice work.
- PR #3 remains open, draft, and unmerged. Do not merge without explicit user approval.
- APK installation and physical-device validation remain outstanding; no device acceptance is claimed.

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

## Current execution: TTS language fallback and CI repair
- Rechecked the live branch and PR #3 before changes. Branch remains `feature/next-stage-foundation`; PR #3 remains open, draft, and unmerged.
- Confirmed the test syntax repair commit `55156a38e2c1dd5d122af765815597285c87d897`; its exact-SHA Actions run #118 (ID `52106750143`) was still in progress at the latest check.
- Added `isTtsLanguageAvailable` to centralize Android TTS locale availability checks. It accepts the documented non-negative availability values and rejects missing-data, unsupported and error results.
- Added unit coverage for all TTS availability outcomes.
- Updated single-translation auto-read, current-result replay and conversation replay to use the shared policy and show a clear status message when the device lacks the target language voice package, rather than silently doing nothing.
- Commits:
  - `4b0bcec6df75b4d2f82f98319f6ada7db6212c03` — extract TTS locale availability policy; exact-SHA run #120 (ID `52106867483`) was in progress at last check.
  - `e5f76c88894f73d63eb1ca07e423ba1b1dbbea01` — add TTS locale availability tests; exact-SHA run #121 (ID `52106880265`) was in progress at last check.
  - `d330b1b346637ead8e7e4df0f09de9d31df21995` — apply TTS fallback status to all three playback paths; exact-SHA run was not yet visible at last check.
- Earlier Actions run #119 (ID `52106774155`) for progress-doc commit `1ac0b81fa838d7e8a78f13340df767a2a526c9c5` was in progress at last check.
- No APK generated; no physical-device validation performed.
- Next: check exact-SHA CI for `55156a38...`, `1ac0b81...`, `4b0bcec...`, `e5f76c8...`, and `d330b1b...`. Fix any failure from its job logs, then continue auditing translation fallback/history and stale recognition callbacks. Keep voice interaction as the active phase.

## Current execution: CI verification and offline-result quality
- Exact-SHA CI now confirms:
  - `55156a38e2c1dd5d122af765815597285c87d897` — run #118 / `52106750143`: **success**.
  - `1ac0b81fa838d7e8a78f13340df767a2a526c9c5` — run #119 / `52106774155`: **success**.
  - `e5f76c88894f73d63eb1ca07e423ba1b1dbbea01` — run #121 / `52106880265`: **success**.
- Still in progress at the latest check:
  - `4b0bcec6df75b4d2f82f98319f6ada7db6212c03` — run #120 / `52106867483`.
  - `d330b1b346637ead8e7e4df0f09de9d31df21995` — run #122 / `52106897985`.
  - `dcc4ff3e8a6334565b5dd4df689e67ff57f2cd31` — run #123 / `52106929981`.
- Identified a voice-history quality bug: English offline word-by-word fallback can include bracketed untranslated tokens (for example, `你好 [unknownword]`). These partial references were previously eligible to enter conversation history and be auto-read.
- Added `isUsableVoiceTranslation` to reject blank/unknown results and any output containing bracketed untranslated tokens; kept the visible fallback text so users can still see that partial reference.
- Added tests for incomplete fallback rejection, complete translation acceptance, blank and unknown output rejection.
- Updated voice translation history and single-turn auto-read to use the shared completeness policy.
- Commits:
  - `16f068e013f874761a04eb9a594bc4f0afaaeb31` — add complete-result policy; exact-SHA run #124 / `52107072225` was in progress at last check.
  - `d008901851e7672d7e418806f581315bc9c54a07` — add regression tests; exact-SHA run #125 / `52107082779` was in progress at last check.
  - `dc8a699717902d4b5335845c6a0d21ce20a30d31` — apply policy to voice history and auto-read; exact-SHA run not yet visible at last check.
- The exact-SHA run for `dcc4ff3e...` is still pending/in progress. Do not mark uncompleted CI as successful.
- No APK generated; no physical-device validation performed.
- Next: poll all outstanding exact-SHA Actions runs (including `4b0bcec...`, `d330b1b...`, `dcc4ff3...`, `16f068e...`, `d008901...`, and `dc8a699...`); inspect and repair any failures. Continue the voice phase with callback lifecycle, TTS readiness and translation-history behavior. Do not start text/photo phase until voice completion has test and device evidence.

## Current execution continuation: stale recognition callback guard
- Exact-SHA CI results updated:
  - `4b0bcec6df75b4d2f82f98319f6ada7db6212c03` — run #120 / `52106867483`: **success**.
  - `d330b1b346637ead8e7e4df0f09de9d31df21995` — run #122 / `52106897985`: **success**.
  - `dcc4ff3e8a6334565b5dd4df689e67ff57f2cd31` — run #123 / `52106929981`: **success**.
- Still in progress at last check:
  - `16f068e013f874761a04eb9a594bc4f0afaaeb31` — run #124 / `52107072225`.
  - `d008901851e7672d7e418806f581315bc9c54a07` — run #125 / `52107082779`.
  - `dc8a699717902d4b5335845c6a0d21ce20a30d31` — run #126 / `52107102531`.
  - `8a98aab606b6b121b243b94f2786d8f34760a8d4` — run #127 / `52107144363`.
- Found another callback race in the voice screen: after Stop or screen disposal, a late SpeechRecognizer callback could still update UI or start a translation because only delayed restarts were generation-guarded.
- Added `isCurrentVoiceCallback(callbackGeneration, sessionGeneration)` and regression tests.
- The screen now records the generation associated with each recognition session and ignores stale ready/begin/end/error/results/partial-results callbacks. Stop/new session/disposal invalidate the generation.
- Commits:
  - `8431736c475bc2fd0c3887d6fe77efe2cbfc604d` — add callback-generation policy; exact-SHA run #128 / `52107171503` in progress at last check.
  - `0949410ff83f96cdd4788997d9317864869d290e` — add stale-callback regression test; exact-SHA run #129 / `52107181055` in progress at last check.
  - `86d0e1c8f350168f3699ee88a689c82acb74a0c9` — guard all recognition callback entry points; exact-SHA run #130 / `52107192462` queued at last check.
- Earlier TTS/voice history and test changes remain subject to their own exact-SHA CI runs. No APK generated; no physical-device validation performed.
- Next: poll exact-SHA CI for runs #124–#130; fix any failed unit-test/compile jobs. Then continue auditing TTS lifecycle and translator cleanup/callback ordering before considering the voice phase complete.

## Current execution: CI follow-up and TTS initialization feedback
- Checked outstanding exact-SHA Actions:
  - `16f068e013f874761a04eb9a594bc4f0afaaeb31` — run #124 / `52107072225`: **success**.
  - `d008901851e7672d7e418806f581315bc9c54a07` — run #125 / `52107082779`: **success**.
  - `dc8a699717902d4b5335845c6a0d21ce20a30d31` — run #126 / `52107102531`: **success**.
  - `8a98aab606b6b121b243b94f2786d8f34760a8d4` — run #127 / `52107144363`: **success**.
  - `8431736c475bc2fd0c3887d6fe77efe2cbfc604d` — run #128 / `52107171503`: **success**.
- Still in progress at last check:
  - `0949410ff83f96cdd4788997d9317864869d290e` — run #129 / `52107181055`.
  - `86d0e1c8f350168f3699ee88a689c82acb74a0c9` — run #130 / `52107192462`.
  - `cc6576ec10e041ff76ee5bdda5ea443351e2550b` — run #131 / `52107228499`.
- TTS initialization audit found the UI only set a boolean readiness flag and did not tell users when Android TTS initialization failed.
- Added `isTtsInitializationSuccessful` and unit coverage for success/error results.
- TTS initialization failure now displays a clear message that translation text remains available for viewing/copying.
- Commits:
  - `b8684249e6fbc9a5d66a762c2892553e669ffe8e` — add initialization policy; exact-SHA run #132 / `52107379185` in progress at last check.
  - `686e27b5711832b8d8f5c1e2b775c21a2092e36d` — add unit test; exact-SHA run #133 / `52107389125` queued/in progress at last check.
  - `d64c135ddd3cffe60b9a5d63ccea16029bcd83d2` — surface initialization failure in UI; exact-SHA run #134 / `52107398761` queued at last check.
- Important follow-up review note: the current recognition listener reads Compose state variables when callbacks arrive. Although generation checks exist, the callback generation is not yet captured immutably per recognizer session; a future callback-lifecycle refactor must ensure old callbacks cannot observe a newly updated generation. Do not claim the stale-callback protection is fully proven until this is corrected and tested.
- No APK generated; no physical-device validation performed.
- Next: poll exact-SHA runs #129–#134; investigate any failures. Refactor recognizer listener ownership so each session's listener captures an immutable generation, add a deterministic regression test, then re-check stop/restart and disposal. Keep voice as the active phase.

## Current execution: immutable recognition listener and translation callback guards
- CI follow-up:
  - `b8684249e6fbc9a5d66a762c2892553e669ffe8e` — run #132 / `52107379185`: **success**.
  - `686e27b5711832b8d8f5c1e2b775c21a2092e36d` — run #133 / `52107389125`: **success**.
  - `d64c135ddd3cffe60b9a5d63ccea16029bcd83d2` — run #134 / `52107398761`: **success**.
- Recognition listener lifecycle refactor:
  - Added `GenerationGuardedRecognitionListener`, which captures an immutable session generation when installed and rejects callbacks when the active generation changes.
  - The screen now retains the delegate and installs a fresh generation-bound wrapper immediately before each new recognition session starts. Continuous-listening restarts stay within the same session; Stop, new sessions and disposal invalidate the captured generation.
  - Added deterministic policy tests for old-session callback rejection and disposal invalidation.
  - Commits: `034ad03f31e5350fd35f291f93ea934e17642936` (guarded listener), `b3940ddad77ebf8918235e7553a8181616d0ad44` (per-session installation), `214326dd412c6433d0c4d93151e9b14579751ed9` (regression tests).
- Translation callback ordering:
  - Extracted `isCurrentTranslationRequest`, applied it to ML Kit translation completion, and added tests that older requests cannot replace newer results.
  - Commits: `05b01a28a11727e7b04ac074bcf5d18e193d6c1b` (policy), `7815490f4f5c01a8da62c0f2cffc95c49817fe27` (screen guard), `8a1411a9cf8a3f8221b34ff68fade5382ae37349` (tests).
- Exact-SHA CI at last check:
  - `034ad03f...` — run #135 / `52107599186`: in progress.
  - `b3940dda...` — run #136 / `52107617412`: in progress.
  - `214326dd...` — run #137 / `52107637307`: in progress.
  - `05b01a28...` — run #138 / `52107656468`: in progress.
  - `7815490f...` — run #139 / `52107667437`: queued.
  - `8a1411a9...` — exact-SHA run not yet visible.
- Prior callback/TTS runs #129–#134 are now completed successfully. No CI failure found in this check.
- No APK generated; no physical-device validation performed.
- Next: poll exact-SHA runs #135–#140; inspect any failed job logs. Then audit recognizer teardown/recreation and translation request invalidation under stop/dispose, and continue TTS completion/error handling. Voice phase remains active.

## Current execution: CI completion and TTS playback request handling
- Rechecked previous exact-SHA CI:
  - `034ad03f31e5350fd35f291f93ea934e17642936` — run #135 / `52107599186`: **success**.
  - `b3940ddad77ebf8918235e7553a8181616d0ad44` — run #136 / `52107617412`: **success**.
  - `214326dd412c6433d0c4d93151e9b14579751ed9` — run #137 / `52107637307`: **success**.
  - `05b01a28a11727e7b04ac074bcf5d18e193d6c1b` — run #138 / `52107656468`: **success**.
  - `7815490f4f5c01a8da62c0f2cffc95c49817fe27` — run #139 / `52107667437`: **success**.
  - `8a1411a9cf8a3f8221b34ff68fade5382ae37349` — run #140 / `52107676735`: **success**.
  - `ee177bb5a14122c08efe7f22baa2057b023d27ca` — run #141 / `52107699042`: **success**.
- Inspected job results: no failed steps were reported for runs #135–#141.
- TTS playback audit found that locale availability was checked, but the return value from `TextToSpeech.speak` was ignored in all three playback paths.
- Added `isTtsSpeakAccepted` and unit tests for SUCCESS vs ERROR.
- Applied speak-request acceptance checks to single-turn auto-read, current-result replay and conversation replay. When the engine rejects a playback request, the UI now says that text remains available.
- Commits:
  - `62c1666a30758791307a5cb5016bee68df63f626` — TTS speak acceptance policy; exact-SHA run #142 / `52107942591` in progress.
  - `35b4f3502b77d85a6c297f8fe683778ed5668a8e` — TTS speak acceptance test; exact-SHA run #143 / `52107953174` in progress.
  - `75ebb3d92edc2c29cdbf8b1a66682517ba94ebf6` — apply playback failure feedback to all three paths; exact-SHA run #144 / `52107974238` queued/in progress.
- No APK generated; no physical-device validation performed.
- Next: poll exact-SHA runs #142–#144 and inspect any failed job logs. Continue auditing TTS completion callbacks and recognizer teardown/recreation. Voice remains the active phase; do not move to text/photo translation yet.

## Current execution: TTS CI follow-up and initialization lifecycle guard
- Exact-SHA CI recheck:
  - `62c1666a30758791307a5cb5016bee68df63f626` — run #142 / `52107942591`: in progress; job active, no failed step reported.
  - `35b4f3502b77d85a6c297f8fe683778ed5668a8e` — run #143 / `52107953174`: in progress; job active, no failed step reported.
  - `75ebb3d92edc2c29cdbf8b1a66682517ba94ebf6` — run #144 / `52107974238`: in progress; job active, no failed step reported.
  - `abbebc331d2d6ff89edd39ff4c2f5f41f72ac47f` — progress doc commit run / `52107997529`: in progress; job active, no failed step reported.
  - `a5f72f2e1222685bf0f6060c8d9a5ed7ec06f5f3` — run / `52108125022`: in progress; job active, no failed step reported.
  - `08c43ec3737ac2c7ab7b6e57a6a7e3fb603b9668` — run / `52108145283`: queued.
- TTS lifecycle audit found that the asynchronous TextToSpeech initialization callback could update Compose state after its DisposableEffect had shut down the engine. Added an active-lifecycle guard and invalidate it before stop/shutdown; scoped the guard to the current Context so a recreated engine gets a fresh guard.
- Commits:
  - `a5f72f2e1222685bf0f6060c8d9a5ed7ec06f5f3` — ignore late TTS initialization callbacks after disposal.
  - `08c43ec3737ac2c7ab7b6e57a6a7e3fb603b9668` — scope initialization guard to Context.
- No CI failures confirmed at this checkpoint; all listed runs are still queued/in progress, so no new commit can yet be called CI-verified.
- No APK generated; no physical-device validation performed.
- Next: poll runs #142–#146 and inspect logs if any fail. Continue voice lifecycle audit, especially TTS utterance completion/error callbacks and recognizer cleanup. Do not advance to text/photo translation until voice acceptance criteria have test evidence.

## Current execution: previous CI closure and TTS utterance callbacks
- Exact-SHA CI final results:
  - `62c1666a30758791307a5cb5016bee68df63f626` — run #142 / `52107942591`: **success**.
  - `35b4f3502b77d85a6c297f8fe683778ed5668a8e` — run #143 / `52107953174`: **success**.
  - `75ebb3d92edc2c29cdbf8b1a66682517ba94ebf6` — run #144 / `52107974238`: **success**.
  - `abbebc331d2d6ff89edd39ff4c2f5f41f72ac47f` — run / `52107997529`: **success**.
  - `a5f72f2e1222685bf0f6060c8d9a5ed7ec06f5f3` — run / `52108125022`: **success**.
  - `08c43ec3737ac2c7ab7b6e57a6a7e3fb603b9668` — run / `52108145283`: **success**.
  - `9a6577e19cff19b23cdaa55de8f9d887a563d90f` — run / `52108171040`: **success**.
- All seven corresponding jobs completed successfully; no failed steps.
- TTS callback audit: added an utterance progress listener. Completion of the single-turn auto-read now updates status; asynchronous playback errors show a clear message while keeping translated text available. Callback UI updates are marshalled to the main thread and guarded against callbacks after TTS disposal. TTS readiness is reset when the engine is disposed.
- Commit: `5b717aea2d99996993bcd2792ca3e09dabaa6dd6` — TTS utterance completion/error handling. Exact-SHA workflow run was not yet visible at the time of this update; do not mark it verified.
- No APK generated; no physical-device validation performed.
- Next: confirm workflow status for `5b717aea2d99996993bcd2792ca3e09dabaa6dd6`; continue reviewing TTS utterance IDs and recognition cancellation/restart behavior. Voice remains active phase.

## Current execution: TTS callback ordering and stop behavior
- Exact-SHA CI follow-up:
  - `5b717aea2d99996993bcd2792ca3e09dabaa6dd6` — run / `52108624422`: **success**.
  - `f97108c55e1141007c2ad9adb73adca64fb60c6d` — run / `52108646644`: in progress; job active, no failed steps.
  - `80712f6b5de1c083cd72e94289ab703c8143a350` — run / `52108813133`: in progress; job active, no failed steps.
  - `f5cf4fda387589f987121217ca2bbfdf0b3e3fdd` — run / `52108821210`: in progress; job active, no failed steps.
  - `4100b92ba59d59abc81238fb9489c3804e4bed1e` — run / `52108829028`: in progress; job active, no failed steps.
  - `2177a3a9f79ce959e18c15d7773a0a9f88dd0637` — run / `52108866976`: queued.
  - `8a4e6a0420102ad5a6182d6ccb5c7edb9be752eb` — run / `52108883701`: queued.
- Added `isCurrentTtsUtterance` to reject callbacks from superseded utterances and added regression tests for current, stale, null callback ID and stopped/cleared active ID.
- Bound TTS start/done/error callbacks to the active utterance ID so older playback callbacks cannot overwrite the status of a newer utterance.
- Stop now stops active TTS playback and clears the active utterance ID. Failed speak requests also clear the active ID to avoid stale callback ownership.
- Added user feedback when a TTS utterance actually begins playing.
- Commits:
  - `80712f6b5de1c083cd72e94289ab703c8143a350` — active utterance callback guard.
  - `f5cf4fda387589f987121217ca2bbfdf0b3e3fdd` — screen callback ownership.
  - `4100b92ba59d59abc81238fb9489c3804e4bed1e` — regression tests.
  - `2177a3a9f79ce959e18c15d7773a0a9f88dd0637` — Stop cancels active TTS and clears stale ID.
  - `8a4e6a0420102ad5a6182d6ccb5c7edb9be752eb` — playback-start feedback.
- No new CI failures confirmed at checkpoint. New runs are queued/in progress and are not yet verified.
- No APK generated; no physical-device validation performed.
- Next: poll exact-SHA CI above; inspect failed job logs if any. Continue checking recognizer cancellation/restart race and TTS callback behavior under rapid replay and Stop.

## Current execution: permission-result race and unique TTS request IDs
- Exact-SHA CI closure from prior work:
  - `80712f6b5de1c083cd72e94289ab703c8143a350` — run / `52108813133`: **success**.
  - `f5cf4fda387589f987121217ca2bbfdf0b3e3fdd` — run / `52108821210`: **success**.
  - `4100b92ba59d59abc81238fb9489c3804e4bed1e` — run / `52108829028`: **success**.
  - `2177a3a9f79ce959e18c15d7773a0a9f88dd0637` — run / `52108866976`: **success**.
  - `8a4e6a0420102ad5a6182d6ccb5c7edb9be752eb` — run / `52108883701`: **success**.
  - `14bd4c35b171a706753d136f29bd3449306066cf` — run / `52108918006`: in progress at last poll; no failed step reported.
- Found and fixed a real permission race: if microphone permission dialog was open and user pressed Stop, a later permission grant could previously restart listening. Permission callbacks are now bound to the voice-session generation; stale grant/deny results are ignored. Added regression test for permission result after Stop.
- Found and fixed TTS utterance identity weakness: fixed IDs could be reused for repeated replay of the same row, allowing an old callback to match a newer utterance. Added monotonically sequenced IDs for auto-read, replay and conversation-row playback; added unit tests for uniqueness.
- Also clear active utterance ownership when speak is rejected or target language is unavailable, and stop old playback before reporting unsupported language in replay paths.
- Commits:
  - `83624ebb64c256c9bfacba028079c0ad24293954` — reject stale microphone permission results; run / `52109070539` in progress.
  - `1696ffc778000c5f59457a384e0d29d0d52a72d7` — permission-race regression test; run / `52109076890` in progress.
  - `3dbac6efeaa7044405c77a94f1f15e188e425dfe` — unique TTS utterance ID helper; run / `52109117803` in progress.
  - `01a8500ce06f88d81857b0baa9bece3f99440bcc` — use unique IDs across playback entry points; run / `52109124414` queued.
  - `2566ad38001b1324655dfa0184a3c33324b039b6` — unique-ID regression tests; run / `52109131775` queued.
- No CI failures observed at last poll; listed runs are still queued/in progress, so not yet verified.
- No APK generated; no physical-device validation performed.
- Next: poll runs `52108918006` and `52109070539`–`52109131775`; inspect logs on any failure. Continue review of recognizer permission/stop lifecycle and TTS rapid replay behavior. Voice remains active phase.

## Current execution: TTS playback readiness and stale playback cleanup
- Rechecked the previous run's outstanding exact-SHA Actions:
  - `14bd4c35b171a706753d136f29bd3449306066cf` — run `52108918006`: **success**.
  - `83624ebb64c256c9bfacba028079c0ad24293954` — run `52109070539`: **success**.
  - `1696ffc778000c5f59457a384e0d29d0d52a72d7` — run `52109076890`: **success**.
  - `3dbac6efeaa7044405c77a94f1f15e188e425dfe` — run `52109117803`: in progress at last poll; unit-test step completed successfully.
  - `01a8500ce06f88d81857b0baa9bece3f99440bcc` — run `52109124414`: in progress at last poll; all test steps completed successfully.
  - `2566ad38001b1324655dfa0184a3c33324b039b6` — run `52109131775`: in progress at last poll; unit tests were still running.
  - `7a3ecd8a8800a268328c0e0a38bd32bd0d7941f5` — run `52109165698`: **success**.
- Audited all three TTS playback entry points. Added a shared policy requiring both a ready TTS engine and an available target locale. When locale playback is unavailable, all paths now stop stale playback, clear the active utterance ID and show a visible fallback message.
- Added regression coverage for uninitialized engines and missing/unsupported locale data.
- Commits:
  - `413ae26bf48eb59bd8dadd1ef8ddf233f502c83f` — centralize TTS playback readiness; run `52109412368` in progress.
  - `4c25bf9dcc6e6a97587a7dc0ffce91f4ba02f6e1` — test TTS playback readiness; run `52109425805` in progress.
  - `78fb75a7ebd9438b8490162909a5955635c92231` — clear stale playback when locale is unavailable; run `52109450878` in progress.
- No confirmed CI failures in this execution. Do not mark the three latest commits verified until their own exact-SHA runs complete successfully.
- No APK generated; no physical-device validation performed.
- Next: poll the three exact-SHA runs above and close out the previous TTS-ID runs; then continue the voice lifecycle audit, especially translation task cleanup and conversation replay behavior. Voice remains the active phase.

## Current execution: deterministic voice translation fallback
- Continued the voice-phase audit after TTS cleanup. The online translation callback previously used a nullable check only, so a blank online result could replace a useful offline phrase with empty UI text; the offline phrase lookup was also evaluated twice for one result.
- Added a single resolution object that trims/validates the online result, falls back to the offline phrase once when the online result is null or blank, and carries source attribution plus conversation-history eligibility.
- Updated the voice screen to use that resolution consistently for displayed text, source status, Google/ML Kit attribution and history insertion.
- Added regression tests for null/blank online results, trimming valid online text, and preventing incomplete offline phrases from entering history.
- Commits:
  - `c0a0044f37f56d5f018582995087ce2d6f135b4e` — centralize voice translation fallback resolution; run `52109527228` in progress.
  - `fc7ff985940fc309350ebb5998277fad2e4dc5b8` — test translation fallback resolution; run `52109539533` in progress.
  - `8accfe56dfc93e9ff408c7cc8126e5e70e89b0ed` — apply resolution to voice screen; exact-SHA run not yet visible at last poll.
- TTS readiness commits remain queued/in progress at last poll:
  - `413ae26bf48eb59bd8dadd1ef8ddf233f502c83f` — run `52109412368`.
  - `4c25bf9dcc6e6a97587a7dc0ffce91f4ba02f6e1` — run `52109425805`.
  - `78fb75a7ebd9438b8490162909a5955635c92231` — run `52109450878`.
- Previous TTS-ID commits `3dbac6e...`, `01a8500...`, and `2566ad3...` have now completed their unit-test steps successfully; final job cleanup was still in progress at last poll.
- No failed CI steps were observed at this checkpoint. No new commit is marked CI-verified until its exact-SHA workflow completes.
- No APK generated; no physical-device validation performed.
- Next: poll all exact-SHA runs listed above; then continue voice state-machine and translator lifecycle review. Do not advance to text or photo translation until voice acceptance criteria are complete and evidenced.

## Current execution: ML Kit translation task completion and cleanup hardening
- Previous exact-SHA CI recheck:
  - `413ae26bf48eb59bd8dadd1ef8ddf233f502c83f` — run `52109412368`: **success**.
  - `4c25bf9dcc6e6a97587a7dc0ffce91f4ba02f6e1` — run `52109425805`: **success**.
  - `78fb75a7ebd9438b8490162909a5955635c92231` — run `52109450878`: **success**.
  - `c0a0044f37f56d5f018582995087ce2d6f135b4e` — run `52109527228`: **success**.
  - `fc7ff985940fc309350ebb5998277fad2e4dc5b8` — run `52109539533`: **success**.
  - `8accfe56dfc93e9ff408c7cc8126e5e70e89b0ed` — run `52109549767`: in progress at last poll; unit tests still running.
  - `17941dac8da0f2b7fd8d3524436dcacd3bb7bfff` — run `52109585475`: **success**.
- Source audit found that ML Kit download/translate task setup could throw synchronously after the Translator was created, bypassing close and callback. Success/failure listener paths duplicated close/callback logic, with no one-shot terminal guard.
- Added `TranslationCompletionGate` backed by an atomic compare-and-set; translation and offline-model preparation now converge on one terminal completion path. Synchronous failures during model download or translate setup are converted into the normal failure callback. Translator cleanup failure does not suppress the terminal callback; model-ready persistence failure is surfaced as a failure.
- Added a regression test confirming only one terminal translation completion is accepted.
- Commits:
  - `3f1987b5ae8d2d11aca5c2876e682bc9d44fe772` — exception-safe ML Kit translation task completion; run `52109892748`: **success**.
  - `fe2516695b50abb80d73fab3d9bc59a3353255f1` — one-shot completion gate regression test; run `52109906298`: **success**.
  - `f183ffa41f76d34b41b746af455f2bd6c533d789` — harden translator close and model-ready persistence failure handling; run `52109929449`: **success**.
  - `fd3ebfca8879c10dbe5ddd7242aac8e0417763f3` — independently observed concurrent commit hardening offline-model preparation completion/cleanup; run `52109979264` in progress. Its changes were reviewed and preserved; no overlapping write was attempted.
- No failed CI steps were observed at the last poll. Exact-SHA jobs remain in progress, so the above new commits are not yet marked CI-verified.
- No APK generated; no physical-device validation performed.
- Current phase remains live voice. Next: poll the exact-SHA runs above and the outstanding `8accfe56...` run; continue voice callback/state-machine review. Do not move to text or photo translation before voice acceptance criteria are fully evidenced.

## Current execution: duplicate recognition terminal callback protection
- Continued the voice state-machine audit. A SpeechRecognizer listen cycle could theoretically deliver more than one terminal callback (for example, duplicate onError/onResults delivery); the delegate previously processed each callback as a new event, which could create duplicate translation requests or schedule multiple automatic restarts.
- Added a per-listen `RecognitionCompletionGate` using an atomic one-shot flag. Both terminal callbacks now claim the same gate; the gate is reset immediately before every new `startListening` and when a new user session begins. This preserves continuous-listening recovery while rejecting duplicate terminal events from the prior cycle.
- Added unit coverage for duplicate rejection and reset on the next listen cycle.
- Commits:
  - `78c3843422cde2fddc6c274162e6d66cc4f2b18f` — recognition completion gate; run `52110067266` in progress.
  - `368534f34112117fba74eeb978a74891842ec1c4` — regression test; run `52110078836` in progress.
  - `5040db22955154800697db4cc52647fcf7f071a9` — apply gate to all three automatic restart paths and new sessions; exact-SHA run not yet visible at last poll.
- Prior translator lifecycle commits `3f1987b...`, `fe25166...`, `f183ffa...`, plus independently observed `fd3ebfc...`, are still in progress at last poll; no failed steps observed.
- The previous `8accfe56...` workflow is still running in the GitHub queue at last poll; it had passed course/project validation and was waiting on unit tests.
- No APK generated; no physical-device validation performed.
- Next: poll all exact-SHA runs and inspect logs if a failure appears. Continue the live-voice acceptance review and only proceed to text translation once voice behavior has full test and CI evidence.

## Current execution: incomplete voice-result replay guard
- Rechecked PR #3 and confirmed the writable branch HEAD before editing. PR #3 remains open, draft, and unmerged.
- The current-result “再听一次” button previously allowed playback of any nonblank translation, including the bracketed untranslated tokens retained for visible offline-reference feedback.
- Updated the replay control to require the existing `isUsableVoiceTranslation` policy. Incomplete offline references remain visible and copyable, but cannot be replayed as if they were complete translations.
- Commit: `3f4bbe5aac5dc6ae44a4583f2e1c5beff3b873b8` — prevent replay of incomplete voice translations. Exact-SHA Actions run #183 / `52110815031` was queued at the latest check; do not mark this commit verified until that exact-SHA run succeeds.
- No APK generated; no physical-device validation performed.
- Next: inspect exact-SHA run #183 and repair any failure from its job log. Continue voice acceptance review, including recognizer teardown/recreation and real bilingual recognition behavior. Do not advance to text/photo translation until voice behavior has sufficient test and device evidence.

## Follow-up execution: verify replay guard and refresh handoff
- Rechecked PR #3 immediately before this update: head remains `c81096a8b1cc9f9e3cc1bac611e6e55da08f1788` on `feature/next-stage-foundation`; PR remains open, draft, and unmerged.
- Closed the previously pending exact-SHA validation for the incomplete-result replay guard:
  - `3f4bbe5aac5dc6ae44a4583f2e1c5beff3b873b8` — Actions run #183 / ID `52110815031`: **success**. Android job passed course-data validation, project/feature-contract validation, and unit tests.
  - `c81096a8b1cc9f9e3cc1bac611e6e55da08f1788` — Actions run #184 / ID `52110834953`: **success**. Android job passed the same validation and unit-test steps. This commit only refreshed the durable progress record.
- Re-reviewed the live voice screen after the replay fix. The active code still has a single SpeechRecognizer instance and a generation-guarded listener wrapper; the next high-value audit is to verify recognizer teardown/recreation and permission-result ownership under repeated start/stop, then review translation task invalidation and conversation replay.
- The replay guard is now CI-verified; this does not establish end-to-end voice completion. No APK was generated and no physical-device test was performed.
- Next: inspect the recognizer/session lifecycle and its existing pure-policy tests; implement only a reproducible gap with focused regression coverage. Keep the voice phase active.

## Follow-up execution: voice translation action-state consistency
- Verified the previous progress-record commit `f0fe10453d571ec17a3597edd42c5d80ad51fef1` has Actions run #185 / `52111794159` in progress at this checkpoint; not yet verified.
- Reviewed the live voice result UI and found two inconsistent action states: the Copy control could be enabled while translation was still pending and its text was blank; conversation-row replay was enabled solely by TTS initialization rather than the same completeness rule used for current-result replay.
- Added pure eligibility policies:
  - `canCopyVoiceTranslation`: copy requires completed, nonblank translated text.
  - `canReplayVoiceTranslation`: replay requires initialized TTS and a complete usable translation.
- Applied the policies to current-result copy, current-result replay, and conversation-row replay. This keeps partial/untranslated fallback text visible while preventing misleading copy/replay actions.
- Added regression tests for pending/blank copy states, ready TTS, blank results, and bracketed untranslated tokens.
- Commits and exact-SHA Actions:
  - `4df4e83c5926bebdbaa81d952da00a9bd1a4407e` — add action eligibility policies; run #186 / `52111915306`: in progress at last check.
  - `c754d74c949abcc0740ca0d1cbef19cd4286ad40` — test action eligibility policies; run #187 / `52111928158`: queued at last check.
  - `8a4a68d425fdf9efa7aaccc32d3a9af9b0aaf9f9` — apply eligibility policies in the voice screen; exact-SHA run not yet visible at last check.
- The source/test/screen changes are committed; none of these three commits is marked CI-verified until its own exact-SHA run succeeds. No APK generated and no physical-device validation performed.
- Next: poll runs #185–#188; inspect logs for any failed run and repair the root cause. Then continue the voice lifecycle audit, focusing on recognizer recreation and translation cancellation under rapid navigation/permission changes.

## Current execution: failed recognizer-start callback closure
- Rechecked PR #3 and the live branch. PR #3 remains open, draft, and unmerged; writable branch remains `feature/next-stage-foundation`.
- Continued the recognizer lifecycle audit. Each automatic restart resets the per-listen terminal callback gate before calling Android `startListening`. If that call throws, a late terminal callback from the failed attempt could otherwise claim the freshly reset gate and be processed as if a new listen cycle had started.
- Added an explicit `close()` operation to `RecognitionCompletionGate`; all four `startListening` exception paths now close the gate so late callbacks from a failed start are ignored. A subsequent successful user-initiated or automatic listen resets the gate as before.
- Added a regression test proving a closed cycle rejects a terminal callback and that reset opens the next cycle.
- Commits:
  - `97e942dafbeb304e3cd1e51fcb7a91ea273448ac` — close the recognition gate after a failed start; exact-SHA Actions run #190 / `52112065172` was in progress at last check.
  - `59da47aa6cba1fd8ae0bb49094329b7eaa834ee4` — apply closure to all recognizer-start failure paths; exact-SHA run not yet visible at last check.
  - `887987e09e5b1aa65c627112537967f964b798ae` — test failed-start callback closure; exact-SHA run not yet visible at last check.
- Earlier action-state commits remain pending: `f0fe10453d571ec17a3597edd42c5d80ad51fef1` run #185 / `52111794159`; `4df4e83c5926bebdbaa81d952da00a9bd1a4407e` run #186 / `52111915306`; `c754d74c949abcc0740ca0d1cbef19cd4286ad40` run #187 / `52111928158`; `8a4a68d425fdf9efa7aaccc32d3a9af9b0aaf9f9` run #188 / `52111935388`; progress commit `0bd7681e707390db1aa4efba08c97af795067520` run #189 / `52111948552`. All were in progress at last poll, with course-data and project-contract validation successful and unit tests running. Do not mark them verified until their exact-SHA workflows complete successfully.
- No CI failure was observed at the latest poll. No APK generated; no physical-device validation performed.
- Next: poll runs #185–#190 and locate exact-SHA runs for the two later commits; inspect logs and repair any failures. Continue voice lifecycle review, particularly permission-dialog ownership, recognizer recovery after service failure, and translation invalidation. Do not advance to text/photo translation until voice acceptance criteria are evidenced.

## CI checkpoint update
- Exact-SHA validation completed successfully for `f0fe10453d571ec17a3597edd42c5d80ad51fef1` — Actions run #185 / `52111794159`; course-data validation, project/feature-contract validation, and unit tests all passed.
- Runs #186 / `52111915306`, #187 / `52111928158`, #188 / `52111935388`, #189 / `52111948552`, #190 / `52112065172`, #191 / `52112075813`, and #192 / `52112085223` remained in progress at the latest poll. #187 had completed unit tests successfully and was in post-job cleanup; the others were still executing unit tests or earlier setup. No failure observed. The exact-SHA run for the latest progress commit was not yet visible.
- Do not infer CI success for later commits from the successful #185 run. Continue polling each exact SHA independently.

## CI verification follow-up
- Exact-SHA Actions now completed successfully:
  - `4df4e83c5926bebdbaa81d952da00a9bd1a4407e` — run #186 / `52111915306`: **success**.
  - `c754d74c949abcc0740ca0d1cbef19cd4286ad40` — run #187 / `52111928158`: **success**.
  - `8a4a68d425fdf9efa7aaccc32d3a9af9b0aaf9f9` — run #188 / `52111935388`: **success**.
  - `0bd7681e707390db1aa4efba08c97af795067520` — run #189 / `52111948552`: **success**.
- Still running at the latest poll: `97e942dafbeb304e3cd1e51fcb7a91ea273448ac` run #190 / `52112065172`; `59da47aa6cba1fd8ae0bb49094329b7eaa834ee4` run #191 / `52112075813`; `887987e09e5b1aa65c627112537967f964b798ae` run #192 / `52112085223`; `e06a1a3813fb706969ebbeebbaba8e1801270302` run #193 / `52112098805`; and `33e0ccbe052cd82f4a09ca49dd0e8558bd5788c2` run #194 / `52112119765`. Each had passed course-data and project/feature-contract checks; unit tests were still running. No failure observed.
- The new failed-start callback-closure commits are not yet CI-verified. Continue exact-SHA polling; do not infer success from adjacent commits.
- Next: inspect permission-request generation and repeated start/stop ownership, then review recognizer creation failure recovery and ensure UI controls cannot enter an unusable session. No APK or physical-device validation performed.

## Current execution: microphone permission request ownership and recovery
- Rechecked PR #3 and the writable branch before each source/test write. PR #3 remains open, draft, and unmerged; all writes stayed on `feature/next-stage-foundation`.
- Confirmed the previous failed-recognizer-start callback closure CI results:
  - `97e942dafbeb304e3cd1e51fcb7a91ea273448ac` — run #190 / `52112065172`: **success**.
  - `59da47aa6cba1fd8ae0bb49094329b7eaa834ee4` — run #191 / `52112075813`: **success**.
  - `887987e09e5b1aa65c627112537967f964b798ae` — run #192 / `52112085223`: **success**.
  - `e06a1a3813fb706969ebbeebbaba8e1801270302` — run #193 / `52112098805`: **success**.
  - `33e0ccbe052cd82f4a09ca49dd0e8558bd5788c2` — run #194 / `52112119765`: **success**.
  - `a476740d2262dc4f800c6a380052df21efcea25b` — run #195 / `52112200171`: **success**.
- Work package 1 — Permission-result ownership:
  - Found that microphone permission results were compared against the voice-session generation, so two permission launches within one voice session could share the same generation. A delayed result from an older launch could therefore be accepted as the latest permission decision.
  - Added a separate monotonically increasing permission-request generation. Every permission launch gets a unique generation; Stop and screen disposal invalidate pending permission results.
  - Commit: `2e441c109fc368fad85266d35f2f3ed3c92ad432` — run #196 / `52112669510`, in progress at last check.
- Work package 2 — Permission-generation regression coverage:
  - Added tests proving a newer permission request invalidates the older result and Stop invalidates the pending request.
  - Commit: `e36d59dab777e98a682dea25638e3c42854c3621` — run #197 / `52112682196`, in progress at last check.
- Work package 3 — Pending-permission UI state:
  - Added a shared start-eligibility policy and test coverage. Voice start controls are now disabled while the microphone permission prompt is pending, preventing repeated launches and conflicting pending input settings.
  - Commit: `b311f05d9080a0a72bad204a8f714ed955409610` — run #198 / `52112695809`, in progress at last check.
  - Commit: `6c3371c6fa658618358302ff3a69570094b5cc23` — run #199 / `52112700987`, in progress at last check.
  - Applied the pending state to all three voice-start controls and cleared it on permission completion or Stop.
  - Commit: `b3ca943483234dc458c3451bea15dd923e2360e2` — exact-SHA Actions run not yet visible at last check.
- Work package 4 — Permission-launch exception recovery:
  - Wrapped the permission launcher call. If Android cannot launch the permission request, the pending state is cleared, continuous listening is disabled, the request generation is invalidated, and a retryable status is shown instead of leaving the voice UI locked.
  - Commit: `dc020a744460689a9629473a6df96ff7c1a12ea3` — exact-SHA Actions run not yet visible at last check.
- At the last CI poll, runs #196–#199 were in progress; each had a single Android job running. No failed run was observed. Do not mark these commits verified until their own exact-SHA runs complete successfully.
- No APK generated; no physical-device validation performed.
- Next: poll exact-SHA CI for commits `2e441c1...`, `e36d59d...`, `b311f05...`, `6c3371c...`, `b3ca943...`, and `dc020a7...`. Inspect any failed job logs and repair the root cause. Continue the voice lifecycle audit, then review recognizer creation/recovery and TTS/translation cancellation. Do not advance to text/photo translation until voice acceptance criteria have complete source, test, CI and device evidence.

## Continued execution: permission prompt cancellation
- Continued the voice permission lifecycle audit rather than stopping after the previous four work packages.
- Found the Stop control was disabled while Android's microphone permission prompt was pending. The permission request generation was invalidated by Stop, but the UI did not expose Stop in that state.
- Enabled Stop while permission is pending. Pressing it clears the pending UI state and increments the permission generation, so a later permission result is ignored and cannot start listening unexpectedly.
- Commit: `b894d80e8328fa621961bea1cbdbcc8ad0eb26bf` — exact-SHA Actions run not yet visible at last check.
- Exact-SHA runs #196–#201 for the preceding permission lifecycle commits were still in progress at the latest poll; each had an Android job running and no failure was reported. Do not mark any of them successful until their own runs complete.
- No APK generated; no physical-device validation performed.
- Next: continue checking exact-SHA Actions for runs #196–#202; inspect failed job logs if any appear. Then continue the voice-state audit for permission denial, recognizer creation failure, TTS readiness, and translation cancellation. Keep the live voice phase active.

## CI checkpoint: permission lifecycle batch
- Rechecked the exact commit-associated Actions runs. Runs #196–#203 are all still `in_progress`; each currently reports its Android job as `in_progress`. No failure conclusion or failed job log is available at this checkpoint.
- Exact-SHA mapping:
  - #196 / `52112669510` — `2e441c109fc368fad85266d35f2f3ed3c92ad432`
  - #197 / `52112682196` — `e36d59dab777e98a682dea25638e3c42854c3621`
  - #198 / `52112695809` — `b311f05d9080a0a72bad204a8f714ed955409610`
  - #199 / `52112700987` — `6c3371c6fa658618358302ff3a69570094b5cc23`
  - #200 / `52112716807` — `b3ca943483234dc458c3451bea15dd923e2360e2`
  - #201 / `52112738662` — `dc020a744460689a9629473a6df96ff7c1a12ea3`
  - #202 / `52112766161` — `a5a802876ac014530abb4fb6c56c4155ba50dbda`
  - #203 / `52112790493` — `b894d80e8328fa621961bea1cbdbcc8ad0eb26bf`
- Current branch head at this checkpoint: `a8c521927f2a39d8a009b7eeaaea208994877441`. Its exact-SHA workflow was not yet visible when checked. This progress checkpoint itself also requires its own exact-SHA CI run.
- The source review confirms separate permission request generations, stale-result rejection, disabled duplicate-start controls while permission is pending, recovery if the permission launcher throws, and an enabled Stop action while permission is pending. The corresponding regression tests are present in the voice recovery test suite.
- No APK generated; no physical-device validation performed.
- Next: poll #196–#203 and the exact-SHA run for this checkpoint. Repair any actual CI failure from its job log; then continue the voice lifecycle audit with recognizer service creation/recovery and translation/TTS cancellation.

## Current execution: per-listen-cycle callback isolation
- Confirmed the microphone permission lifecycle CI results:
  - `2e441c109fc368fad85266d35f2f3ed3c92ad432` — run #196 / `52112669510`: **success**.
  - `e36d59dab777e98a682dea25638e3c42854c3621` — run #197 / `52112682196`: **success**.
  - `b311f05d9080a0a72bad204a8f714ed955409610` — run #198 / `52112695809`: **success**.
  - `6c3371c6fa658618358302ff3a69570094b5cc23` — run #199 / `52112700987`: **success**.
  - `b3ca943483234dc458c3451bea15dd923e2360e2` — run #200 / `52112716807`: **success**.
  - `dc020a744460689a9629473a6df96ff7c1a12ea3` — run #201 / `52112738662`: **success**.
- Runs #202 / `52112766161`, #203 / `52112790493`, #204 / `52112810885`, and #205 / `52112844661` remained in progress at the latest check. No failures were reported. The newest CI run was still running its Android job/unit tests.
- Further audit found a deeper race not covered by the previous session-generation guard: repeated listen cycles inside one continuous session reused the same listener generation. A late terminal callback from the previous cycle could arrive after the completion gate was reset for the next cycle.
- Added a distinct recognition-cycle generation. Each automatic restart now increments it and installs a newly generation-guarded listener before calling `startListening`. Session Stop and screen disposal invalidate the active cycle as well.
- Added a regression test proving a callback captured by the prior listen cycle is rejected after the next cycle starts.
- Commits:
  - `90564d46405a373044322b713b837456eb6e86be` — separate recognition-cycle generation; run #206 / `52112973217`, in progress at last check.
  - `15b73495efca8f9911569c0b7ac448d9826fc22f` — bind automatic restarts to fresh guarded listeners; run #207 / `52112985661`, queued at last check.
  - `5562d2dca9ce9c89f17d657a53d32ca432364139` — regression test for stale prior-cycle terminal callbacks; exact-SHA run not yet visible at last check.
- No APK generated; no physical-device validation performed.
- Next: poll #202–#207 and the exact-SHA run for the latest test commit. Inspect any failure logs and repair root causes. Continue auditing recognizer service recovery, TTS readiness, and cancellation/teardown behavior. Voice phase remains active; do not advance to text/photo translation until voice acceptance evidence is complete.

## Follow-up: stop invalidates each recognition cycle
- Continued the per-listen callback isolation review and found Stop also needed to increment the new recognition-cycle generation. Without that increment, an already-installed listener wrapper could remain current until a later cycle began, even though Stop had cancelled the recognizer.
- Stop now invalidates both the voice session and active recognition-cycle generation before cancelling the recognizer. Added a focused regression test for cycle invalidation after Stop.
- Commits:
  - `9eb664e596549b5b75a25e5cea1423295819de3c` — invalidate active recognition cycle on Stop; run #210 / `52113040762`, in progress at last check.
  - `c9dbbc17182010c71469b7eaf7ac80865aa2e0cc` — regression test for Stop invalidation; exact-SHA run not yet visible at last check.
- Exact-SHA CI state at this checkpoint:
  - #202 / `52112766161` for `a5a802876ac014530abb4fb6c56c4155ba50dbda`: **success**.
  - #203 / `52112790493` for `b894d80e8328fa621961bea1cbdbcc8ad0eb26bf`: in progress.
  - #204 / `52112810885` for `a8c521927f2a39d8a009b7eeaaea208994877441`: in progress.
  - #205 / `52112844661` for `01448321dc2e9e481b3e8c28a1fc52bca619aff4`: in progress.
  - #206 / `52112973217` for `90564d46405a373044322b713b837456eb6e86be`: in progress.
  - #207 / `52112985661` for `15b73495efca8f9911569c0b7ac448d9826fc22f`: in progress.
  - #208 / `52112995418` for `5562d2dca9ce9c89f17d657a53d32ca432364139`: in progress.
  - #209 / `52113022270` for `4185ffee4db5869202ea12d076646f424f1673ec`: queued.
  - #210 / `52113040762` for `9eb664e596549b5b75a25e5cea1423295819de3c`: in progress.
- No failed CI run observed. Do not mark any of these pending commits verified until the exact SHA workflow succeeds.
- No APK generated; no physical-device validation performed.
- Next: poll runs #203–#210 and the exact-SHA run for the newest regression test. Continue voice lifecycle review with recognizer creation/recovery and translation/TTS teardown; keep the voice phase active.

## Current execution: recognizer creation and restart availability
- Re-audited recognition service initialization and found two related failure-path issues.
- Work package — on-device recognizer creation fallback:
  - If Android advertises on-device recognition but creation of that service throws, the screen now attempts the standard system recognizer rather than immediately leaving the recognizer unavailable.
  - Commit: `88a8a3d5afe470eec02476f35e7cd093c8a5597f` — run #213 / `52113240020`, in progress at last check.
- Work package — reject null recognizer during automatic recovery:
  - Found that `recognizerState.value === recognizer` is true when both are null. That could allow a delayed automatic-restart branch to treat an unavailable service as current, then set `isListening` despite no recognizer having started.
  - All three automatic restart paths now require a non-null recognizer and identity with the active state instance.
  - Commit: `c7ee9954faa98ea7a58ded9a710120f63892902a` — exact-SHA workflow not yet visible at last check.
  - Existing `delayedRestartRequiresSameActiveSessionAndLiveRecognizer` regression test covers the unavailable-recognizer false case; no assertion was weakened.
- CI updates:
  - #203 / `52112790493` — `b894d80e8328fa621961bea1cbdbcc8ad0eb26bf`: **success**.
  - #204 / `52112810885` — `a8c521927f2a39d8a009b7eeaaea208994877441`: **success**.
  - #205 / `52112844661` — `01448321dc2e9e481b3e8c28a1fc52bca619aff4`: **success**.
  - #206 / `52112973217` — `90564d46405a373044322b713b837456eb6e86be`: **success**.
  - #207 / `52112985661` — `15b73495efca8f9911569c0b7ac448d9826fc22f`: **success**.
  - #210 / `52113040762` — `9eb664e596549b5b75a25e5cea1423295819de3c`: **success**.
  - #208 / `52112995418`, #209 / `52113022270`, #211 / `52113050619`, #212 / `52113078704`, and #213 / `52113240020` were still in progress at the latest poll. No failures observed.
- No APK generated; no physical-device validation performed.
- Next: poll #208, #209, #211–#213 and the exact-SHA workflow for `c7ee9954...`; inspect failure logs if any. Continue auditing cancellation, delayed callbacks and TTS failure handling before considering the voice phase complete.

## End-of-execution checkpoint
- This execution completed four substantive voice work packages: (1) per-listen-cycle callback generation isolation, (2) Stop invalidation of the active listen cycle, (3) fallback to the standard recognizer if on-device recognizer creation throws, and (4) require a non-null current recognizer before any delayed automatic restart.
- Commits created in this execution: `90564d46405a373044322b713b837456eb6e86be`, `15b73495efca8f9911569c0b7ac448d9826fc22f`, `5562d2dca9ce9c89f17d657a53d32ca432364139`, `4185ffee4db5869202ea12d076646f424f1673ec`, `9eb664e596549b5b75a25e5cea1423295819de3c`, `c9dbbc17182010c71469b7eaf7ac80865aa2e0cc`, `fd2031a0a9f86e9b9c773a4be96af721c8e6b87c`, `88a8a3d5afe470eec02476f35e7cd093c8a5597f`, `c7ee9954faa98ea7a58ded9a710120f63892902a`, `e82e65fed9a3edec970eb76ec549dff7b4433082`.
- Exact-SHA CI confirmed successful during this execution: #203 (`b894d80...`), #204 (`a8c5219...`), #205 (`0144832...`), #206 (`90564d4...`), #207 (`15b7349...`), #210 (`9eb664e...`), and #208 (`5562d2d...`).
- Still pending at the last poll: #209 (`4185ffe...`), #211 (`c9dbbc1...`), #212 (`fd2031a...`), #213 (`88a8a3d...`) were in progress; #214 (`c7ee995...`) was queued. The progress commit `e82e65f...` had no run visible yet. No failure conclusion was observed. Pending is not success.
- No APK generated; no physical-device validation performed.
- Current branch HEAD: `e82e65fed9a3edec970eb76ec549dff7b4433082`; PR #3 remains open, draft, and unmerged.
- Next execution first action: poll #209 and #211–#214 plus the exact-SHA run for `e82e65f...`; inspect any failed Android job logs and fix the root cause. Then continue auditing TTS initialization/playback failure and lifecycle cancellation, followed by broader voice acceptance tests. Do not move to text/photo translation until voice source, tests, CI and device evidence meet the acceptance criteria.

## Current execution: failed-start isolation, Stop resilience and TTS regressions
- Rechecked the latest voice implementation and continued the lifecycle audit.
- Work package — failed recognition starts now invalidate the listener generation as well as closing the completion gate. This prevents late partial callbacks from a failed startListening attempt from updating the next UI state.
  - Commit: `a48907644921b605ac8b13130bed20cb13a262c3` — run #217 / `52113472590`, in progress at last check.
- Work package — added focused regression tests for failed-start callback invalidation, stale TTS utterance callbacks, and successful/failed TTS initialization results.
  - Commit: `acb5cb90d9f018c05ebb394a3dcad58d6e05306c` — run #218 / `52113482814`, in progress at last check.
- Work package — moved recognition-listener installation into the guarded start try/catch. A platform exception while installing the listener is now handled as a failed start rather than escaping the UI callback.
  - Commit: `a1477e5754c911942e34e781bfc8d84fba2040ae` — run #219 / `52113499068`, in progress at last check.
- Work package — made Stop update UI/session cancellation state before calling platform cancel/stop, and guarded platform calls so a recognizer/TTS exception does not leave the screen appearing active.
  - Commit: `a89b1abc82337673f0cf56eaab8626b1359a6aeb` — run #220 / `52113516599`, in progress at last check.
- Work package — recognizer disposal now attempts destroy() even if cancel() throws.
  - Commit: `57ce5d445ad6ee9ba5e9a4d9c6ce46ce85967476` — exact-SHA CI run not yet visible at last check.
- CI failure investigation:
  - Run #209 / `52113022270` for commit `4185ffee4db5869202ea12d076646f424f1673ec` failed at the Android unit-test step because Maven Central returned HTTP 429 Too Many Requests while Gradle fetched `com.google.code.findbugs:jsr305:3.0.2`. This is a dependency-repository rate-limit failure, not an observed test assertion or compile failure.
  - Requested rerun of the failed job; retry result must be polled before deciding whether any repository configuration change is warranted.
  - #213 / `52113240020` for `88a8a3d5afe470eec02476f35e7cd093c8a5597f`: success.
  - #214 / `52113254246` for `c7ee9954faa98ea7a58ded9a710120f63892902a`: success.
  - #216 / `52113308441` for `ee084079163bedc8cecc161531bb7ffd42f09325`, #217, #218, #219, and #220 were in progress at last check.
- No APK generated; no physical-device validation performed.
- Next: poll the rerun of #209 and #216–#220, then continue auditing cancellation and speech-service teardown. Keep voice as the active phase; do not advance to text/photo translation yet.

## Current execution: stage acceptance checkpoint and CI reconciliation
- Reused the existing automation; no new automation or schedule was created.
- Reconciled outstanding exact-SHA CI runs from the prior execution:
  - #209 / `52113022270` for `4185ffee4db5869202ea12d076646f424f1673ec`: rerun completed **success** after the earlier Maven Central HTTP 429 rate-limit failure.
  - #217 / `52113472590` for `a48907644921b605ac8b13130bed20cb13a262c3`: **success**.
  - #218 / `52113482814` for `acb5cb90d9f018c05ebb394a3dcad58d6e05306c`: **success**.
  - #219 / `52113499068` for `a1477e5754c911942e34e781bfc8d84fba2040ae`: **success**.
  - #220 / `52113516599` for `a89b1abc82337673f0cf56eaab8626b1359a6aeb`: **success**.
  - #221 / `52113525594` for `57ce5d445ad6ee9ba5e9a4d9c6ce46ce85967476`: **success**.
  - #222 / `52113589050` for `414b66638b73bd0f4b80a7662b9aa130f4d2a595`: **success**.
  - #223 / `52113599389` for `93b24cdfb2d9adcb67395f4c08fd6c9990d61edd`: **success**.
- The recent recognition and lifecycle changes now have successful exact-SHA CI evidence; the transient Maven Central 429 was resolved by rerunning the failed job, with no dependency configuration workaround needed.
- Stage acceptance policy (avoid indefinite edge-case polishing):
  - Source-level core checks: automatic language direction, continuous listening/restart, stop/session invalidation, stale callback isolation, translation request isolation, TTS readiness/locale and playback guards, conversation history/copy/replay are implemented with targeted tests.
  - CI: the recent commits listed above have successful exact-SHA workflow results.
  - Remaining release gate: install and exercise the app on a real Android phone for Chinese/English turns, continuous listen/restart, Stop, TTS, permission denial and network/service failure. This environment has not performed physical-device validation, and no APK has been built in this execution.
  - Therefore the voice phase is **source/CI-ready for device acceptance, but not yet fully accepted for transition**. Do not claim real-device readiness or advance to text/photo translation until the device acceptance gate is satisfied. Avoid inventing further edge-case work unless a concrete defect is reproduced or evidenced.
- Current branch HEAD remains `93b24cdfb2d9adcb67395f4c08fd6c9990d61edd`; PR #3 remains open, draft and unmerged.
- Next action: inspect build configuration and CI artifact capabilities, then prepare a controlled Debug APK build for device acceptance. Build Release only at final delivery. If the repository/CI cannot produce a retrievable APK, document the exact limitation and provide the next practical verification step.
- Work completed in this execution: CI reconciliation and stage acceptance criteria review; no source-code behavior change was made because no new reproducible defect was established.

## Current execution: Debug APK delivery path
- Confirmed the voice-stage recent code and regression commits have successful exact-SHA CI results (#209 rerun and #216–#223). No new reproducible source defect was established, so the work shifted from edge-case polishing to a concrete device-acceptance deliverable.
- Updated `.github/workflows/android-validation.yml` to run `assembleDebug` after unit tests and upload the generated Debug APK as a 14-day GitHub Actions artifact on `feature/**` branch pushes. This gives the next device-acceptance step a retrievable install package without building Release on every commit.
  - Commit: `1599d5e4bc293dec034669f119af526a8713ba22` — run #225 / `52114213633`, queued at last check. Do not call the APK build or workflow change verified until this exact-SHA run completes successfully and the artifact is present.
- Voice-stage acceptance decision: code and CI evidence are in place; actual phone acceptance remains outstanding. Do not continue indefinite micro-fixes absent a reproduced issue. The next practical gate is to obtain the Debug APK artifact, install it on a physical Android phone, and verify the short acceptance checklist (Chinese/English speech, continuous restart, Stop, playback, permission denial, and basic network/service failure handling).
- No APK artifact has yet been produced or downloaded by this execution; no physical-device test has been performed.
- Current branch HEAD: `1599d5e4bc293dec034669f119af526a8713ba22`; PR #3 remains open, draft and unmerged.
- Next action: poll exact-SHA run #225; if successful, confirm and retrieve its Debug APK artifact. If the build fails, inspect the job log and fix only the actual build blocker. Once the APK is available, request the user's phone-side install/test evidence before transitioning to text translation.

## Current execution: text/photo translation stage opened
- User explicitly deferred APK installation until the main feature set is implemented. Do not require phone installation between feature stages. Final Debug/Release builds and physical-device acceptance are deferred until text translation, photo translation, cross-module consistency and app integration are complete.
- CI reconciliation: commit `7c0bb56e68e83f9f845839139932cf2969b85c51` completed run #226 / `52114237945` with success; unit tests, Debug APK build and artifact upload all succeeded. Artifact `EnglishLearningApp-debug-7c0bb56e68e83f9f845839139932cf2969b85c51` exists (41,373,504 bytes), but user has explicitly asked not to install it now.
- New work packages:
  1. Added `TranslationEngineTest.kt` covering English normalization, Chinese phrase normalization, unknown Chinese handling, partial English fallback markers, blank input and online-result fallback. Commit `877a8fcdca254f8ac281d8a33322c29acfe27f8b`; exact-SHA run #227 / `52114979303` was in progress at last check.
  2. Fixed photo translation stale-result behavior: starting a new OCR request and unreadable image paths now clear prior recognized/translated text and invalidate older OCR/translation callbacks, preventing a previous photo's text from remaining translatable after the new image cannot be read. Commit `546a6b7a1f3cc77d783826440c8bc103f1f15fde`; exact-SHA run #228 / `52114994291` was in progress at last check.
  3. Removed per-push Debug APK build/upload from the validation workflow so feature iterations no longer package APKs; unit tests and project validations remain. APKs are deferred to final integration/delivery as requested. Commit `e0b6d88b38a91ca310f9b218ea5bcad680479706`; exact-SHA run was not yet visible at last check.
- Current active stage: text translation and photo translation; next inspect translation request cancellation, failure fallback, OCR image switching and shared copy/TTS behavior; then add targeted tests for any concrete defects found.
- Do not claim the three new commits have passed CI until each exact-SHA run completes successfully. Poll #227 and #228, then confirm the run for `e0b6d88b38a91ca310f9b218ea5bcad680479706`.
- Current branch HEAD at checkpoint: `e0b6d88b38a91ca310f9b218ea5bcad680479706`; PR #3 remains open, draft and unmerged.
- No APK was requested for installation; no physical-device testing was performed in this execution.

## Follow-up execution: bidirectional offline translation and UI consistency
- Confirmed exact-SHA CI:
  - `877a8fcdca254f8ac281d8a33322c29acfe27f8b`: run #227 / `52114979303` completed successfully; validation, unit tests and Debug APK build/upload all passed.
  - `e0b6d88b38a91ca310f9b218ea5bcad680479706`: run #229 / `52115009213` completed successfully; validation and unit tests passed with APK packaging removed from this workflow.
  - `f016433c1bcf40f66c497ea86c09636fa68711bf`: run #230 / `52115033497` completed successfully; validation and unit tests passed.
  - `546a6b7a1f3cc77d783826440c8bc103f1f15fde`: run #228 / `52114994291` had passed validation and unit tests; APK packaging was still running at last poll. It predates the workflow change and still includes APK steps.
- New concrete defect found: model-preparation UI previously downloaded only English→Chinese while setting a single global `model_ready` flag. It could therefore claim offline translation was ready for both directions after only one direction's model was present.
- Fixed model preparation to download both ML Kit language-pair models sequentially and only mark the full offline setup ready after both succeed. Individual successful translations now persist readiness for their own direction, and the UI reports full readiness only when both are present.
  - `b950a858ceb7e46ba31e2f04446f482d9b08a404`: run #231 / `52115313413`, in progress at last poll.
  - `80d78a35419fc4f81b354e6804f7ebb82a6349e6`: run #234 / `52115377147`, in progress at last poll.
  - `228864c3c6e3008845452454a01d550038d1dfad`: run #236 / `52115404243`, queued at last poll.
- Aligned text and photo translation primary action labels to “开始翻译” rather than implying a separate online Google Translate app; attribution still identifies Google ML Kit/Translate support where applicable.
  - `d97e1d60264a05dea61d7c540df8974559a320b1`: run #232 / `52115323519`, queued at last poll.
  - `c00baa822c7d3436c2a042c7d56285b2e92b0527`: workflow dispatch was not yet visible at last poll.
  - `51d928ca209123903c3b3f73421c26f8d3696129`: run #235 / `52115393050`, in progress at last poll.
- Added a pure readiness rule and regression test verifying that both language directions are required before showing full offline readiness. Commit `6a74160395db912e1972bb1ab50b593ce2b6afc4`; exact-SHA run not yet visible at last poll.
- Earlier progress entries that say “do not advance until phone acceptance” are superseded by the user's explicit instruction to defer APK installation and physical-device acceptance until the main text/photo and integration work is complete.
- Current branch HEAD at checkpoint: `6a74160395db912e1972bb1ab50b593ce2b6afc4`; PR #3 remains open, draft and unmerged.
- APK installation and physical-device acceptance remain deferred. The next work is to inspect voice/text/photo shared translation behavior, TTS and copy consistency, camera/gallery error recovery, then poll every exact-SHA CI run and address any failures.

## Follow-up execution: translation playback eligibility and CI reconciliation
- Reconciled previous exact-SHA CI:
  - `b950a858ceb7e46ba31e2f04446f482d9b08a404`: run #231 / `52115313413` succeeded.
  - `d97e1d60264a05dea61d7c540df8974559a320b1`: run #232 / `52115323519` succeeded.
  - `c00baa822c7d3436c2a042c7d56285b2e92b0527`: run #233 / `52115336791` succeeded.
  - `80d78a35419fc4f81b354e6804f7ebb82a6349e6`: run #234 / `52115377147` succeeded.
  - `51d928ca209123903c3b3f73421c26f8d3696129`: run #235 / `52115393050` succeeded.
  - `228864c3c6e3008845452454a01d550038d1dfad`: run #236 / `52115404243` succeeded.
  - `6a74160395db912e1972bb1ab50b593ce2b6afc4`: run #237 / `52115414237` passed validation and unit tests; workflow cleanup was still in progress at last poll.
  - `7eebe8520af04cae3cf7da6953f363edcd2c3fd5`: run #238 / `52115439222` passed validation steps; unit tests were in progress at last poll.
- Source review found a cross-module consistency issue: voice translation already rejects incomplete fallback text (including bracketed untranslated English words) for playback, but text and photo translation enabled TTS for any output that did not start with “暂未”. A mixed fallback such as “你好 [spaceship]” could therefore be read aloud as if it were a complete translation.
- Text and photo translation now use the same `isUsableVoiceTranslation` guard as voice translation before enabling speech playback. Added regression coverage for complete Chinese/English translations, blank results, “暂未收录” and bracketed untranslated tokens.
  - `e600e37011c84d53dcca593ba6fa247fb14e299a`: run #239 / `52115660418`, in progress at last poll.
  - `6651571dea0c2df24b4afe7e99abce6dcfabc5bc`: run #240 / `52115663981`, in progress at last poll.
  - `17c615e3222cee7e45b0e597596fa54bdc4ab8ea`: exact-SHA workflow run not yet visible at last poll.
- No APK build/install or physical-device acceptance was performed; these remain deferred until the main feature set and integration are complete.
- Current branch HEAD at checkpoint: `17c615e3222cee7e45b0e597596fa54bdc4ab8ea`; PR #3 remains open, draft and unmerged.
- Next action: poll exact-SHA runs #237–#240 and the new test commit; then review TTS initialization/error feedback and voice/text/photo translation lifecycle consistency for concrete remaining defects.


## Current execution: OCR failure recovery and translation TTS consistency
- Reconciled the prior commits against exact-SHA GitHub Actions:
  - `e600e37011c84d53dcca593ba6fa247fb14e299a` — run #239 / `52115660418`: **success**.
  - `6651571dea0c2df24b4afe7e99abce6dcfabc5bc` — run #240 / `52115663981`: **success**.
  - `17c615e3222cee7e45b0e597596fa54bdc4ab8ea` — run #241 / `52115673334`: **success**.
  - `f87586057554b1aba6b1038a13003691ef50da1b` — run #242 / `52115698603`: **success**.
- Work package 1: photo OCR now catches synchronous exceptions thrown by either ML Kit recognizer invocation. If the Chinese recognizer throws after Latin OCR succeeds, the screen preserves the Latin result and exits the loading state instead of remaining stuck. Commit `b1f7b1e8c454965eae362e422fce8868130c4288`; run #243 / `52116223698` was in progress at last check.
- Work package 2: text translation now reports TTS initialization failure clearly while keeping translation text available. Commit `41f7c610036b4a55a31a890e4b97be7f4afc08ca`; run #244 / `52116254070` was in progress at last check.
- Work package 3: photo translation now uses the shared TTS initialization success policy and reports initialization failure clearly. Commit `353d6cb72351b629d421bd8320c6ea429f81ec64`; run #245 / `52116272466` was in progress at last check.
- Work package 4: failed/unreadable gallery and camera images now clear the previous preview as well as stale OCR/translation text, avoiding a misleading old image beside the error state. Commit `5f547678fcfa1e68d1d6f51eb9282cecd572fd64`; exact-SHA Actions run was not visible at last check.
- Current HEAD before this progress update: `5f547678fcfa1e68d1d6f51eb9282cecd572fd64`; PR #3 remains open, draft and unmerged.
- No APK built or installed; physical-device validation remains deferred by user request.
- Next: poll exact-SHA runs #243–#245 and locate the run for `5f547678...`; inspect any failures and repair from logs. Continue the concrete text/photo integration audit, then update this record with the progress-document commit and its exact-SHA CI state.


## CI checkpoint after OCR/TTS integration changes
- Exact-SHA Actions status at this checkpoint:
  - `b1f7b1e8c454965eae362e422fce8868130c4288` — run #243 / `52116223698`: **in progress**, Android job at unit tests; project/course validation steps passed.
  - `41f7c610036b4a55a31a890e4b97be7f4afc08ca` — run #244 / `52116254070`: **in progress**, Android job at unit tests; project/course validation steps passed.
  - `353d6cb72351b629d421bd8320c6ea429f81ec64` — run #245 / `52116272466`: **in progress**, Android job at unit tests; project/course validation steps passed.
  - `5f547678fcfa1e68d1d6f51eb9282cecd572fd64` — run #246 / `52116285806`: **in progress**, Android job at unit tests; project/course validation steps passed.
  - Progress-record commit `1fdec3706c52549bd2f8b4bf7c912298662034cc`: no exact-SHA run visible at this checkpoint.
- No failures were observed in the four active runs, but none had completed; do not mark them successful until the exact runs complete.
- Current HEAD before this checkpoint update: `1fdec3706c52549bd2f8b4bf7c912298662034cc`. PR #3 remains open, draft and unmerged.
- Next run first action: poll runs #243–#246 and locate the workflow for `1fdec370...`; read Android job logs for any failure. Then continue text/photo integration review only where a concrete issue is supported by code or CI evidence.


## Current execution: lifecycle-safe translation and OCR callbacks
- Reconciled the previous OCR/TTS commits against exact-SHA Actions:
  - `b1f7b1e8c454965eae362e422fce8868130c4288` — run #243 / `52116223698`: **success**.
  - `41f7c610036b4a55a31a890e4b97be7f4afc08ca` — run #244 / `52116254070`: **success**.
  - `353d6cb72351b629d421bd8320c6ea429f81ec64` — run #245 / `52116272466`: **success**.
  - `5f547678fcfa1e68d1d6f51eb9282cecd572fd64` — run #246 / `52116285806`: **success**.
  - `1fdec3706c52549bd2f8b4bf7c912298662034cc` — run #247 / `52116316440`: **success**.
  - `9b4914e5e232a6b9bc22fca10b6f2c9b40e387dd` — run #248 / `52116356914`: **success**.
- Source audit found a real lifecycle gap: request counters prevented older results overwriting newer input, but asynchronous OCR, translation, model-preparation and TTS initialization callbacks could still mutate Compose state after the user left a screen and its services were disposed.
- Added `TranslationRequestTracker`, which tracks request generations and a closed/disposed state. Text translation now rejects late translation, model-preparation and TTS initialization callbacks. Photo translation now rejects late OCR, translation and TTS callbacks and closes both request trackers when the screen is disposed.
- Added a regression test covering superseded requests, explicit invalidation and callbacks after disposal.
- Commits and exact-SHA Actions:
  - `59778e920d1ec27a51aea642f06fa00456e4ee88` — tracker implementation; run #249 / `52116621566`: **in progress** at last check.
  - `35d2b3eb68f6d076ee7628c8c0b11b36fa221225` — text screen lifecycle integration; run #250 / `52116625501`: **in progress** at last check.
  - `9d1e114f6cec16ebbb86dc022c752ffb44205c97` — photo screen lifecycle integration; run #251 / `52116629994`: **in progress** at last check.
  - `c17653aec1dba752831005f782d2cab4f8bcd538` — tracker regression test; exact-SHA workflow run not yet visible at last check.
- No APK was built or installed; physical-device acceptance remains deferred until text/photo and cross-module integration are complete.
- PR #3 remains open, draft and unmerged. Only `feature/next-stage-foundation` was modified.
- Next: poll exact-SHA CI #249–#251 and locate the test-commit workflow; fix any compile/test failures from logs. Continue checking OCR and translation lifecycle/error paths, then perform cross-module regression review.


## Follow-up lifecycle review and CI checkpoint
- The text-screen lifecycle review found one additional late-callback path: offline model preparation could still update loading/readiness state after navigation away. Added an active-screen guard to the model-preparation callback and removed a redundant request-generation increment before starting a new translation.
- Commit `158a297f83792bccbc8e3c65698bcfa7248fc9dc`: exact-SHA workflow was not visible at last check; query again before treating it as unverified.
- Exact-SHA CI for lifecycle work remains:
  - `59778e920d1ec27a51aea642f06fa00456e4ee88` — run #249 / `52116621566`: **in progress**, course/project validations passed, unit tests running.
  - `35d2b3eb68f6d076ee7628c8c0b11b36fa221225` — run #250 / `52116625501`: **in progress**, course/project validations passed, unit tests running.
  - `9d1e114f6cec16ebbb86dc022c752ffb44205c97` — run #251 / `52116629994`: **in progress**, course/project validations passed, unit tests running.
  - `c17653aec1dba752831005f782d2cab4f8bcd538` — run #252 / `52116633747`: **in progress**, course/project validations passed, unit tests running.
  - `9189962843fdad4db2e9effc46e272fc4ca9454f` — run #253 / `52116684223`: **in progress**, course/project validations passed, unit tests running.
- No failures observed at this checkpoint. Do not report these runs as successful until completed.
- Current HEAD before this checkpoint: `158a297f83792bccbc8e3c65698bcfa7248fc9dc`. PR #3 remains open, draft and unmerged.
- Next: verify the new text model-preparation callback guard's exact-SHA CI, poll #249–#253, repair any failures from logs, and continue the cross-module translation regression review.


## Final checkpoint for this execution
- Follow-up text-screen callback guard commit `158a297f83792bccbc8e3c65698bcfa7248fc9dc` is associated with run #254 / `52116720669`: **in progress**; course data and project/feature contract validations passed, unit tests running.
- Progress checkpoint commit `422b33f6bb1ec92ab0617472356cdd52bf4130d2`: exact-SHA workflow was not visible at the time of this check.
- Runs #249–#253 remain in progress at the last poll; no failures observed and no success claims made.
- Current HEAD: `422b33f6bb1ec92ab0617472356cdd52bf4130d2`; PR #3 remains open, draft and unmerged.
- Next execution must first reconcile exact-SHA runs #249–#254 and discover the run for this progress commit, then continue text/photo integration and cross-module regression.


## Follow-up execution: lifecycle CI reconciliation and integration audit
- Rechecked PR #3 and branch HEAD before this update: PR remains open, draft, and unmerged; writable branch remains `feature/next-stage-foundation`; HEAD at review start was `35d50e171035ac7372cfb457f9e4d3644e051705`.
- Reconciled all previously pending exact-SHA Actions runs:
  - `59778e920d1ec27a51aea642f06fa00456e4ee88` — run #249 / `52116621566`: **success**; course validation, project/feature contracts, and unit tests passed.
  - `35d2b3eb68f6d076ee7628c8c0b11b36fa221225` — run #250 / `52116625501`: **success**; all validation and unit-test steps passed.
  - `9d1e114f6cec16ebbb86dc022c752ffb44205c97` — run #251 / `52116629994`: **success**; all validation and unit-test steps passed.
  - `c17653aec1dba752831005f782d2cab4f8bcd538` — run #252 / `52116633747`: **success**; all validation and unit-test steps passed.
  - `9189962843fdad4db2e9effc46e272fc4ca9454f` — run #253 / `52116684223`: **success**; all validation and unit-test steps passed.
  - `158a297f83792bccbc8e3c65698bcfa7248fc9dc` — run #254 / `52116720669`: **success**; all validation and unit-test steps passed.
  - `422b33f6bb1ec92ab0617472356cdd52bf4130d2` — run #255 / `52116757056`: **success**; all validation and unit-test steps passed.
  - `35d50e171035ac7372cfb457f9e4d3644e051705` — run #256 / `52116803528`: **success**; all validation and unit-test steps passed.
- Inspected the corresponding Android job records for all eight runs; each job and its course-data validation, project/feature-contract validation, and unit-test steps completed successfully. No failure logs required repair.
- Continued source review across text translation, photo translation, shared translation engine, navigation, and translation regression tests. Confirmed that text/photo translation callbacks are guarded by request generation and screen disposal; photo OCR clears stale content on new/unreadable image requests and preserves the Latin OCR result when the Chinese pass fails; offline-ready UI requires both language-pair models; incomplete offline fallback results are not offered for TTS playback.
- No additional source change was made during this audit because no further concrete defect was established. This avoids speculative or cosmetic commits.
- No APK was built or installed; physical-device acceptance remains deferred until text/photo integration and full-app regression are complete.
- Next execution: perform a broader cross-module interaction audit (navigation/re-entry, repeated image selection, OCR-to-edit-to-translate flow, stale result clearing, copy/TTS consistency and error recovery), add focused tests only for reproducible gaps, then proceed toward full-app regression. Do not start final APK packaging until the integration gate is met.


## Current execution: translation output and speech feedback hardening
- Reconfirmed writable branch `feature/next-stage-foundation`; PR #3 remains open, draft, and unmerged. No main-branch writes or PR merge were made.
- Latest implementation work:
  - `cf1b1605e36add1ee7d2ca8bcda3741e7e2cbc91`: text translation now checks the Android TTS `speak` return value and shows feedback when the engine rejects playback.
  - `555409b600e7a0b7bf211c1d340f72123a4c1b0b`: photo translation applies the same rejected-playback feedback.
  - `af95c2dfbb8758b9077a96cdfbf40b4c8bd20c7f`: added a regression test that the shared translation completion gate accepts only the first terminal callback.
  - `d4890bb6cc6bbe831e47deef41bdf5828ec6f723`: added `normalizeOnlineTranslationResult`, trimming valid ML Kit output and rejecting null/blank output.
  - `a65b4e2c35783db9b385d7531d39bb4ff6f2248c`: added tests for trimmed, null and blank online translation results.
  - `3d49c1de833ef629b04b0e453a9bca31cd0854d9`: text translation now falls back to the local phrase dictionary when ML Kit returns blank output and clears the Google-powered label for that fallback.
  - `e323a4eab04fe0ca88ac2cff3219e0ee6fca8530`: photo translation applies the same blank-result fallback and source-label correction.
- Exact-SHA Actions checkpoints at this update:
  - `cf1b1605e36add1ee7d2ca8bcda3741e7e2cbc91` — run #258 / ID `52117779932`: in progress; course-data and project/feature-contract validation passed, unit tests running.
  - `555409b600e7a0b7bf211c1d340f72123a4c1b0b` — run #259 / ID `52117787270`: in progress; validations passed, unit tests running.
  - `af95c2dfbb8758b9077a96cdfbf40b4c8bd20c7f` — run #260 / ID `52117802346`: in progress; Gradle setup underway.
  - `d4890bb6cc6bbe831e47deef41bdf5828ec6f723` — run #261 / ID `52117817640`: in progress; Android SDK setup underway.
  - `a65b4e2c35783db9b385d7531d39bb4ff6f2248c` — run #262 / ID `52117822921`: in progress; Android SDK setup underway.
  - Exact-SHA runs for `3d49c1de833ef629b04b0e453a9bca31cd0854d9` and `e323a4eab04fe0ca88ac2cff3219e0ee6fca8530` were not yet visible at the latest query; re-query before claiming verification.
- Current HEAD before this progress checkpoint: `e323a4eab04fe0ca88ac2cff3219e0ee6fca8530`.
- No APK built or installed; no physical-device validation performed.
- Next: reconcile exact-SHA runs #258–#264, inspect any failed job logs and repair root causes. Continue cross-module integration review only where a reproducible defect is established; then prepare final integration/packaging gate. PR #3 must remain open and unmerged without explicit user approval.


## Current execution continuation: photo preview memory bound and expanded CI queue
- Added bounded image-preview decoding for camera/gallery input:
  - `5f4fe53c39944edf25ee1eedc9fa9c5592d00fca`: replaced fixed 2x image sampling with a bounds-first decoder that chooses a power-of-two sample size until both dimensions are at most 1600 px. This reduces peak preview bitmap memory for high-resolution phone photos while retaining full resolution for smaller images.
  - `160f82aad2bd8df406b2346cc5f434e8fa3b2be3`: added unit tests for small images, large images, invalid dimensions and non-positive maximum dimensions.
- Current exact-SHA CI:
  - `cf1b1605e36add1ee7d2ca8bcda3741e7e2cbc91` — run #258 / ID `52117779932`: in progress; unit tests running after all setup and static validation steps passed.
  - `555409b600e7a0b7bf211c1d340f72123a4c1b0b` — run #259 / ID `52117787270`: in progress; unit tests running after all setup and static validation steps passed.
  - `af95c2dfbb8758b9077a96cdfbf40b4c8bd20c7f` — run #260 / ID `52117802346`: in progress; unit tests running after setup and static validation passed.
  - `d4890bb6cc6bbe831e47deef41bdf5828ec6f723` — run #261 / ID `52117817640`: in progress; unit tests running after setup and static validation passed.
  - `a65b4e2c35783db9b385d7531d39bb4ff6f2248c` — run #262 / ID `52117822921`: in progress; unit tests running after setup and static validation passed.
  - `3d49c1de833ef629b04b0e453a9bca31cd0854d9` — run #263 / ID `52117833874`: in progress; unit tests running after setup and static validation passed.
  - `e323a4eab04fe0ca88ac2cff3219e0ee6fca8530` — run #264 / ID `52117837430`: in progress; setup and static validation passed, unit tests pending/running.
  - `8656fbfa26c21f1c816a1f677a20bad1167fc0fd` — run #265 / ID `52117865338`: in progress; setup and static validation passed, unit tests pending/running.
  - `5f4fe53c39944edf25ee1eedc9fa9c5592d00fca` — run #266 / ID `52117893461`: queued.
  - Exact-SHA runs for `160f82aad2bd8df406b2346cc5f434e8fa3b2be3` were not visible at this checkpoint; query again.
- Current HEAD before this progress update: `160f82aad2bd8df406b2346cc5f434e8fa3b2be3`.
- No APK built or installed; no physical-device validation performed.
- Next: poll exact-SHA runs #258–#267; inspect any failed job logs, fix root causes, and re-check the latest branch HEAD and PR #3. Continue only with concrete cross-module defects; do not merge PR #3.

## Current execution: real-time voice lifecycle hardening (2026-12-27)
- Stage order correction: the active priority is **A. real-time voice interaction**. Text/photo translation improvements remain completed work, but they do not prove that the voice stage is complete. Do not advance to final integration/package acceptance until the voice source, tests and exact-SHA CI evidence satisfy its gate.
- Reconciled the previous text/photo and shared translation work: exact-SHA push runs #258–#268 all completed **successfully**, including their Android jobs and the course-data, project/feature-contract and unit-test steps:
  - `cf1b1605e36add1ee7d2ca8bcda3741e7e2cbc91` #258 / `52117779932`
  - `555409b600e7a0b7bf211c1d340f72123a4c1b0b` #259 / `52117787270`
  - `af95c2dfbb8758b9077a96cdfbf40b4c8bd20c7f` #260 / `52117802346`
  - `d4890bb6cc6bbe831e47deef41bdf5828ec6f723` #261 / `52117817640`
  - `a65b4e2c35783db9b385d7531d39bb4ff6f2248c` #262 / `52117822921`
  - `3d49c1de833ef629b04b0e453a9bca31cd0854d9` #263 / `52117833874`
  - `e323a4eab04fe0ca88ac2cff3219e0ee6fca8530` #264 / `52117837430`
  - `8656fbfa26c21f1c816a1f677a20bad1167fc0fd` #265 / `52117865338`
  - `5f4fe53c39944edf25ee1eedc9fa9c5592d00fca` #266 / `52117893461`
  - `160f82aad2bd8df406b2346cc5f434e8fa3b2be3` #267 / `52117906935`
  - `1d605090873e21823add045372c41c1ffa5d602c` #268 / `52117935399`
- Voice work packages completed in this execution:
  1. `04408b2e952fdd923615eb33409a4a5b62fea576`: clear stale partial recognition text when SpeechRecognizer reports an error.
  2. `0b1580e0bf5ca569c05812e1133160b3a94fbd94`: clear the previous turn's visible source/translation/source attribution before each of the three guarded continuous-listening restart paths, so the previous translation is not presented as the current turn.
  3. `efd7632c14e33020a3a06a95e7b7d9f8b343ae5f`: reset continuous-listening state when recognizer/listener startup is unavailable and remove the button's unconditional “continuous listening enabled” status override.
  4. `a741857fbfc50f858d9e78efbbc752a45c5ffe7c`: centralize recognizer/listener readiness failure messages in a pure helper.
  5. `44c339e8cdc5f43745e4448219b7072280e85994`: add unit coverage for missing recognizer, unready listener and the ready case.
  6. `b2849b5eed2ccfce06f88613056e9c1c604c79b0`: stop any previous TTS utterance before opening the microphone, preventing the app's own spoken translation from being picked up as new input.
- Exact-SHA Actions state at this checkpoint:
  - `04408b2e952fdd923615eb33409a4a5b62fea576` — run #269 / `52118848217`: in progress; project/course validation passed, unit tests running.
  - `0b1580e0bf5ca569c05812e1133160b3a94fbd94` — run #270 / `52118858966`: in progress; Android SDK setup underway.
  - `efd7632c14e33020a3a06a95e7b7d9f8b343ae5f` — run #271 / `52118874443`: in progress; validation underway.
  - `a741857fbfc50f858d9e78efbbc752a45c5ffe7c` — run #272 / `52118883324`: in progress; Gradle setup underway.
  - `44c339e8cdc5f43745e4448219b7072280e85994` — run #273 / `52118891779`: in progress; Android SDK setup underway.
  - `b2849b5eed2ccfce06f88613056e9c1c604c79b0` — run #274 / `52118910386`: queued.
  - No failures were observed at the checkpoint. Do not claim these six commits are CI-verified until each exact-SHA run completes successfully.
- Source-level follow-up still required: review recognition-session transitions under rapid stop/restart and translation callbacks; check the permission-result path, TTS utterance cancellation and continuous-listening re-entry; add regression tests for any reproducible defect. Then perform voice-focused end-to-end acceptance where possible.
- No APK was built or installed; no physical-device validation was performed.
- Branch at checkpoint: `feature/next-stage-foundation`, HEAD `b2849b5eed2ccfce06f88613056e9c1c604c79b0`. PR #3 remains open, draft and unmerged. No main-branch writes or PR merge.
- Next execution first action: poll exact-SHA runs #269–#274 and inspect Android job logs if any fail; then continue the voice lifecycle audit. Do not move to final packaging until the voice-stage gate is met.

## Voice-stage continuation: Android bilingual speech switching
- Source audit confirmed that text-based direction detection alone does not request the speech recognizer to switch its recognition language. Android's platform language detection/switch extras are available from API 34, and implementations may ignore them; older versions cannot be assumed to support automatic switching. See Android RecognizerIntent API reference: `EXTRA_ENABLE_LANGUAGE_SWITCH` and `EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES` are API 34 features.
- Added a guarded Android 14+ language-switch request for automatic mode, constraining recognition to `en-US` and `zh-CN` and using balanced switching. Older Android versions retain the existing recognizer behavior and the UI now explicitly explains that automatic switching depends on OS version and recognition-service support; manual direction selection remains the fallback.
- Commits:
  - `7b6a2d09e58741ad8825e3ba71ade937c3170d4d`: request Android 14+ bilingual language switching and clarify legacy-device behavior.
  - `cfc0412c08c04f07385567758b77572a97d63663`: isolate API-level gating in a pure helper.
  - `816b1db5a0ae8c743a330f323d1de260fd68ba91`: add regression tests for API 33/34/35 and manual mode.
- CI checkpoint (all exact-SHA runs were present, but still in progress/queued at last poll):
  - #269 `52118848217` — `04408b2e952fdd923615eb33409a4a5b62fea576`: in progress; unit tests running.
  - #270 `52118858966` — `0b1580e0bf5ca569c05812e1133160b3a94fbd94`: in progress; unit tests running.
  - #271 `52118874443` — `efd7632c14e33020a3a06a95e7b7d9f8b343ae5f`: in progress; unit tests running.
  - #272 `52118883324` — `a741857fbfc50f858d9e78efbbc752a45c5ffe7c`: in progress; unit tests running.
  - #273 `52118891779` — `44c339e8cdc5f43745e4448219b7072280e85994`: in progress; unit tests running.
  - #274 `52118910386` — `b2849b5eed2ccfce06f88613056e9c1c604c79b0`: in progress; unit tests running.
  - #275 `52118957219` — `f5ad515379d3179feeeceda9c5b37179c215a304`: in progress; unit tests running.
  - #276 `52119023013` — `7b6a2d09e58741ad8825e3ba71ade937c3170d4d`: in progress; setup/validation underway.
  - #277 `52119031807` — `cfc0412c08c04f07385567758b77572a97d63663`: in progress; job started.
  - #278 `52119040401` — `816b1db5a0ae8c743a330f323d1de260fd68ba91`: queued.
- Android reference: `https://developer.android.com/reference/android/speech/RecognizerIntent`; API 34 is the minimum for platform language switching. This is not evidence that a specific OEM recognition service supports the feature.
- Current voice-stage remaining work: poll all exact-SHA CI above; review session transitions and permission/cancel/re-entry paths; then perform device-level speech recognition tests on the supported Huawei/system recognition service. Do not claim automatic switching on API <34 without device-specific proof.
- No APK built or installed; no physical-device validation performed. The app is not yet ready for delivery.

## CI failure diagnosis and correction (2026-12-27)
- Exact-SHA CI for voice startup-readiness changes exposed two sequential integration issues:
  - Run #271 / `52118874443`, SHA `efd7632c14e33020a3a06a95e7b7d9f8b343ae5f`: source referenced `voiceRecognitionStartFailureMessage` before that helper had landed in the next commit, and Kotlin therefore also inferred the status expression incorrectly.
  - Runs #272 / `52118883324` and #273 / `52118891779`: helper was present, but Kotlin did not smart-cast the recognizer and listener to non-null based on a helper-returned message; compile errors occurred at the recognizer setup/start calls.
- Corrected on the latest branch without rewriting history:
  - `f80c3de6b263653610fbfff4dd29705ad0a2598a`: after the helper reports no startup failure, bind explicit non-null local recognizer/listener references with `checkNotNull` and use those for listener installation and startListening.
- Runs #269 / `52118848217` (SHA `04408b2e952fdd923615eb33409a4a5b62fea576`) and #270 / `52118858966` (SHA `0b1580e0bf5ca569c05812e1133160b3a94fbd94`) completed **successfully**.
- The following exact-SHA runs were still active at this checkpoint and must be polled before claiming verification: #274 `52118910386`, #275 `52118957219`, #276 `52119023013`, #277 `52119031807`, #278 `52119040401`, #279 `52119076989`, #280 `52119131168`.
- The progress-document checkpoint from the previous update is `d53f2b41297b413ae36a20b421ca38c99c09fa8c`; its exact-SHA Actions run #275 is still in progress at this checkpoint.
- Do not hide or relabel the failed intermediate runs. The corrected current head must pass its own exact-SHA CI before the fix is called verified.

## Follow-up: all intermediate compile failures and latest correction (2026-12-27)
- Additional exact-SHA CI reconciliation:
  - #274 / `52118910386`, SHA `b2849b5eed2ccfce06f88613056e9c1c604c79b0`: **failure**; same nullable recognizer/listener compile errors.
  - #275 / `52118957219`, SHA `f5ad515379d3179feeeceda9c5b37179c215a304`: **failure**; same nullable recognizer/listener compile errors.
  - #276 / `52119023013`, SHA `7b6a2d09e58741ad8825e3ba71ade937c3170d4d`: **failure**; also referenced the API-gating helper before that helper commit had landed.
  - #278 / `52119040401`, SHA `816b1db5a0ae8c743a330f323d1de260fd68ba91`: **failure**; same nullable recognizer/listener compile errors.
  - #277 / `52119031807`, SHA `cfc0412c08c04f07385567758b77572a97d63663`: still in progress at the last poll.
  - #279 / `52119076989`, SHA `d53f2b41297b413ae36a20b421ca38c99c09fa8c`: still in progress at the last poll.
- Latest source correction is `f80c3de6b263653610fbfff4dd29705ad0a2598a`; exact-SHA run #280 / `52119131168` was in progress, with course and project validation already passed and unit tests running. This is the first commit in this sequence that explicitly binds the validated recognizer and listener to non-null local references.
- The immediately following progress-document commit `57a7a5347188136b4e86456c7ec7502274d41047` has run #281 / `52119181338`, in progress at the last poll.
- The next execution must poll #277, #279, #280 and #281; if #280 fails, read its diagnostics and fix the remaining root cause. Do not mark the startup-readiness or Android language-switch changes verified until a corrected exact-SHA run succeeds.

## Verified voice startup correction and TTS exception handling (2026-12-27)
- The compile correction is now verified:
  - `f80c3de6b263653610fbfff4dd29705ad0a2598a` — run #280 / `52119131168`: **completed success**. Android job, course-data validation, project/feature-contract validation and unit tests all succeeded.
  - `57a7a5347188136b4e86456c7ec7502274d41047` — run #281 / `52119181338`: **completed success** with the same validation and unit-test steps.
- Exact-SHA failure history remains explicit:
  - #271 SHA `efd7632c14e33020a3a06a95e7b7d9f8b343ae5f`: missing helper landed in the following commit.
  - #272–#275 SHAs `a741857fbfc50f858d9e78efbbc752a45c5ffe7c`, `44c339e8cdc5f43745e4448219b7072280e85994`, `b2849b5eed2ccfce06f88613056e9c1c604c79b0`, `f5ad515379d3179feeeceda9c5b37179c215a304`: nullable recognizer/listener compile errors.
  - #276 SHA `7b6a2d09e58741ad8825e3ba71ade937c3170d4d`: API-gating helper was not yet present in that commit, plus nullable references.
  - #277–#279 SHAs `cfc0412c08c04f07385567758b77572a97d63663`, `816b1db5a0ae8c743a330f323d1de260fd68ba91`, `d53f2b41297b413ae36a20b421ca38c99c09fa8c`: nullable recognizer/listener compile errors.
  - The root cause was fixed on SHA `f80c3de6b263653610fbfff4dd29705ad0a2598a`, and its exact-SHA CI passed as noted above. No failed run is being relabeled as successful.
- Additional voice work now submitted:
  - `f5ff17bad6ca0aed2036c82f95e93bad8fcac94b`: wrap all TTS language-selection and speak requests so a service exception is converted into the same explicit failure path as a rejected TTS result; protect shutdown/stop cleanup from exceptions.
  - `c3e294ba8a4fae2838d30287ad8e9ee7a129420a`: add the shared `runTtsSafely` helper.
  - `8f9bf231cfc275d3f1d226c8cf9d491fded26f1a`: test successful TTS calls and exception fallback.
  - `efa384b21d85f33c45329064708f6b8278495f8f`: cover the remaining conversation-row replay language/stop calls with the same exception-safe handling.
- Exact-SHA Actions at this checkpoint:
  - #282 / `52119300466` — `b9232e7c3b03cfb7eeda5a3a6ceb36b3ff620c15`: in progress.
  - #283 / `52119366855` — `f5ff17bad6ca0aed2036c82f95e93bad8fcac94b`: in progress.
  - #284 / `52119382239` — `c3e294ba8a4fae2838d30287ad8e9ee7a129420a`: in progress.
  - #285 / `52119395572` — `8f9bf231cfc275d3f1d226c8cf9d491fded26f1a`: in progress.
  - #286 / `52119429597` — `efa384b21d85f33c45329064708f6b8278495f8f`: in progress.
- The current branch HEAD before this progress update is `efa384b21d85f33c45329064708f6b8278495f8f`. No APK has been built or installed; no device acceptance has been performed.
- Next: poll exact-SHA runs #282–#286; inspect any failed logs and repair. Continue the voice lifecycle audit, especially continuous listening, language switching on supported OEM recognizers, permission denial/retry and TTS failure paths. Keep PR #3 open and unmerged.

## Latest CI reconciliation: TTS safety work (2026-12-27)
- Run #282 / `52119300466`, exact SHA `b9232e7c3b03cfb7eeda5a3a6ceb36b3ff620c15`: **completed success**; Android job, course validation, project/feature-contract validation and unit tests all passed.
- Runs still active at the last poll:
  - #283 / `52119366855` — `f5ff17bad6ca0aed2036c82f95e93bad8fcac94b`
  - #284 / `52119382239` — `c3e294ba8a4fae2838d30287ad8e9ee7a129420a`
  - #285 / `52119395572` — `8f9bf231cfc275d3f1d226c8cf9d491fded26f1a`
  - #286 / `52119429597` — `efa384b21d85f33c45329064708f6b8278495f8f`
  - All four had passed course and project/feature-contract validation; unit-test steps were still running/pending at the last poll.
  - Progress record HEAD `2c1462b93dfac7f8cfdd8651fb622cd898ba6ac8` has run #287 / `52119493890`, still in progress at the last poll.
- Next run must poll #283–#287 and verify the exact current branch HEAD CI. The TTS exception-safe changes are not yet CI-verified at this checkpoint.

## Final checkpoint: TTS safe-call integration (2026-12-27)
- Run #283 / `52119366855`, SHA `f5ff17bad6ca0aed2036c82f95e93bad8fcac94b`, completed **failure** because the UI referenced `runTtsSafely` before the helper was committed. This is a sequential-commit dependency issue, not a test failure.
- The helper landed in the next commit:
  - `c3e294ba8a4fae2838d30287ad8e9ee7a129420a`: add `runTtsSafely` to translate TTS service exceptions into explicit error results.
  - `8f9bf231cfc275d3f1d226c8cf9d491fded26f1a`: add tests for successful TTS invocation and exception fallback.
  - `efa384b21d85f33c45329064708f6b8278495f8f`: cover conversation-row replay language selection and stop with exception-safe handling.
- At this checkpoint the following exact-SHA runs had been discovered; none had completed yet:
  - #284 / `52119382239` — `c3e294ba8a4fae2838d30287ad8e9ee7a129420a`: in progress.
  - #285 / `52119395572` — `8f9bf231cfc275d3f1d226c8cf9d491fded26f1a`: in progress.
  - #286 / `52119429597` — `efa384b21d85f33c45329064708f6b8278495f8f`: in progress.
  - #287 / `52119493890` — progress commit `2c1462b93dfac7f8cfdd8651fb622cd898ba6ac8`: in progress.
  - #288 / `52119577828` — progress commit `c0ded9eba2b6a0b1023a01aef4b1df08a517b385`: queued.
- Runs #280 and #281 remain confirmed **success**; run #282 confirmed **success**. The TTS safe-call commits are not yet CI-verified.
- Next execution must poll #284–#288, inspect any failed job logs, then verify the exact latest branch SHA. Continue the voice-stage lifecycle audit only where code evidence supports a concrete defect. Do not build or claim an APK yet.

## Voice lifecycle continuation: terminal callback fencing and bounded recovery (2026-12-27)
- Reconciled the previous TTS work by exact SHA. Runs #284–#289 all completed **successfully**:
  - #284 / `52119382239` — `c3e294ba8a4fae2838d30287ad8e9ee7a129420a`
  - #285 / `52119395572` — `8f9bf231cfc275d3f1d226c8cf9d491fded26f1a`
  - #286 / `52119429597` — `efa384b21d85f33c45329064708f6b8278495f8f`
  - #287 / `52119493890` — `2c1462b93dfac7f8cfdd8651fb622cd898ba6ac8`
  - #288 / `52119577828` — `c0ded9eba2b6a0b1023a01aef4b1df08a517b385`
  - #289 / `52119627837` — `644ac64e62fd47da02297c4a4042b1d601cca530`
  - Each Android job passed course validation, project/feature-contract validation and unit tests. Run #283 remains a real failure caused by helper-order dependency and is not counted as passed; subsequent helper and test commits above passed.
- Source audit found that nonterminal recognition callbacks (ready/begin/end/partial) were only fenced by session generation. A delayed partial callback arriving after the terminal result could repopulate the live partial-text panel while translation was underway. Added `RecognitionCompletionGate.isCompleted()` and reject nonterminal callbacks after the current cycle has completed:
  - `f8f39052911eac1d62315d1639f86f50be9db96b`: expose terminal state from the atomic recognition gate.
  - `f6980be0e07b7842d58dc20f893c0aa8b5003140`: ignore late ready/begin/end/partial callbacks after completion.
  - `1f1c415cebc183028046e68a9e296faa4f0cb3d5`: add regression coverage for completed/reset gate state.
- Source audit also found that `ERROR_RECOGNIZER_BUSY` was treated as an automatically recoverable error without a retry limit, which could repeatedly restart while another client owns the recognition service. Automatic recovery is now limited to no-match and speech-timeout outcomes; busy is left as a visible manual-retry condition:
  - `63d0aa2f38bf35a6ac60812a3f8ecaf5c2be07ef`: remove busy from continuous auto-resume eligibility and document why.
  - `871581d4890c2fcff2942924de5a31b42187e768`: add/adjust regression test so busy cannot trigger an unbounded restart loop.
- Exact-SHA CI for the new callback/retry work:
  - #290 / `52120366737` — `f8f39052911eac1d62315d1639f86f50be9db96b`: in progress at checkpoint; course and project validation passed, unit tests running.
  - #291 / `52120377801` — `f6980be0e07b7842d58dc20f893c0aa8b5003140`: in progress; course and project validation passed, unit tests running.
  - #292 / `52120387008` — `1f1c415cebc183028046e68a9e296faa4f0cb3d5`: in progress; course and project validation passed, unit tests running.
  - #293 / `52120414544` — `63d0aa2f38bf35a6ac60812a3f8ecaf5c2be07ef`: in progress; course and project validation passed, unit tests running.
  - #294 / `52120425180` — `871581d4890c2fcff2942924de5a31b42187e768`: in progress; course and project validation passed, unit tests running.
- Manifest audit confirms Android package-visibility queries are present for both `android.speech.RecognitionService` and `android.intent.action.TTS_SERVICE`; no manifest change needed.
- Current branch HEAD before this progress update: `871581d4890c2fcff2942924de5a31b42187e768`. PR #3 remains open/draft/unmerged; base `main`; no main writes. No APK built/installed; no device-level acceptance.
- Next: poll #290–#294 exact-SHA runs and inspect logs for failures. Continue only with reproducible voice-lifecycle issues; then voice-stage acceptance and device testing are still required before moving to text/photo integration or APK packaging.


## Phase transition checkpoint — voice source baseline accepted; text/photo integration active (2026-12-27)

- Rechecked branch `feature/next-stage-foundation`: HEAD `2903dee0626c42fce6f9380ef79721386b7009e6`. PR #3 remains open, draft, and unmerged; base is `main`. No main-branch writes and no merge.
- Voice source-level gate: the callback-completion fence, immutable generation-bound listener, stale translation callback protection, stop/restart invalidation, TTS exception handling, recognizer readiness handling, and bounded retry policy have targeted regression coverage. No major source-level blocker was found in this audit. This is not physical-device acceptance; OEM recognition-service behavior, microphone permissions, real continuous listening, and TTS playback still need device validation later.
- Exact-SHA Actions reconciliation for the latest voice work:
  - #290 / `52120366737`, SHA `f8f39052911eac1d62315d1639f86f50be9db96b`: **success**; Android job, course validation, project/feature-contract validation, and unit tests passed.
  - #291 / `52120377801`, SHA `f6980be0e07b7842d58dc20f893c0aa8b5003140`: **success**; all Android validation and unit-test steps passed.
  - #292 / `52120387008`, SHA `1f1c415cebc183028046e68a9e296faa4f0cb3d5`: **success**; all Android validation and unit-test steps passed.
  - #293 / `52120414544`, SHA `63d0aa2f38bf35a6ac60812a3f8ecaf5c2be07ef`: **failure** in unit tests only. The existing test still expected recognizer-busy to be transient; the implementation intentionally removed unbounded busy retries.
  - #294 / `52120425180`, SHA `871581d4890c2fcff2942924de5a31b42187e768`: **success**; regression test was updated to assert busy does not trigger automatic retry, and all Android validation/unit-test steps passed.
  - #295 / `52120517538`, SHA `2903dee0626c42fce6f9380ef79721386b7009e6`: **success**; latest progress-doc commit validated.
- Phase decision: proceed to **text translation → photo translation → cross-module consistency/full-app regression**. Do not spend more time on speculative voice refactoring unless a reproducible defect appears. Physical-device acceptance remains a later integration gate, not a claimed pass.
- APK: none built or installed yet.
- Next concrete work: audit text translation request/model-download/TTS lifecycle and stale callbacks; then audit photo OCR/translation request invalidation, recognizer cleanup, and failure recovery. Add focused tests only for reproducible gaps, and keep each commit's CI tied to its exact SHA.


## Text/photo translation integration continuation (2026-12-27)

- Reconfirmed the phase transition: voice source-level baseline is accepted; current active phase is text translation → photo translation → cross-module regression. Real-device voice acceptance remains a later integration gate.
- Latest branch before this progress update: `d044e92b930e25bbfff834de8f76333d86eaa14f`. PR #3 remains open, draft, and unmerged, with base `main`. No main writes or merge.
- Work packages completed in this execution:
  1. **TTS service exception safety across translation screens.** Reused the existing `runTtsSafely` policy for text and photo translation `setLanguage` and `speak` calls; guarded both screens' TTS stop/shutdown cleanup with `runCatching`. Added success and exception-fallback unit tests.
     - `7cc74fa4d3c05e92fdd765c6305839605dd16b88` — safe TTS invocation tests.
     - `7d42d2ae077f959d0f54e953e0f990088ed76d80` — text translation TTS protection.
     - `36cfa8563cfbb44ff7740f1a68ea6d235d4dc75c` — photo translation TTS protection.
  2. **Bilingual OCR recovery.** Added a pure fallback resolver with regression tests; when Latin OCR fails synchronously or asynchronously, photo translation now attempts Chinese OCR instead of immediately failing. Existing Latin-success/Chinese-failure behavior continues to retain the Latin result.
     - `75254168c309f4aafb1b9856feee23937b7c9b8b` — fallback resolver.
     - `1b23346aa711d0d18d2058c35e601555426b2a2e` — fallback selection tests.
     - `eef46056dbbb845474d53fe25ca64b58f4beac8a` — invoke Chinese OCR fallback after Latin OCR failure.
  3. **Protect user-edited OCR text.** Editing recognized text now invalidates the in-flight recognition generation and clears the recognizing state, preventing a late OCR callback from overwriting what the user typed. Added a regression test for invalidated OCR requests.
     - `dc440dd125eeb022c9f0836ccd13b05ec3a4fa4b` — invalidate recognition when the user edits OCR text.
     - `d044e92b930e25bbfff834de8f76333d86eaa14f` — regression test for manual OCR edit invalidation.
- Exact-SHA Actions state at the latest poll:
  - #297 / `52121676419`, SHA `7cc74fa4d3c05e92fdd765c6305839605dd16b88`: **in progress**; course and project/feature-contract validation passed, unit tests running.
  - #298 / `52121694237`, SHA `7d42d2ae077f959d0f54e953e0f990088ed76d80`: **in progress**; course and project/feature-contract validation passed, unit tests running.
  - #299 / `52121705411`, SHA `36cfa8563cfbb44ff7740f1a68ea6d235d4dc75c`: **in progress**; course and project/feature-contract validation passed, unit tests running.
  - #300 / `52121726894`, SHA `75254168c309f4aafb1b9856feee23937b7c9b8b`: **in progress**; course and project/feature-contract validation passed, unit tests running.
  - #301 / `52121737028`, SHA `1b23346aa711d0d18d2058c35e601555426b2a2e`: **in progress**; course and project/feature-contract validation passed, unit tests running.
  - #302 / `52121752653`, SHA `eef46056dbbb845474d53fe25ca64b58f4beac8a`: **in progress**; course and project/feature-contract validation passed, unit tests running.
  - #303 / `52121782734`, SHA `dc440dd125eeb022c9f0836ccd13b05ec3a4fa4b`: **in progress**; Android SDK setup underway at last check.
  - #304 / `52121792651`, SHA `d044e92b930e25bbfff834de8f76333d86eaa14f`: **in progress**; job setup underway at last check.
- Earlier phase-transition progress commit `e421a4f406e468c342916fc880a5913321ea1953` — run #296 / `52121102582`: **success**; Android job, course validation, project/feature-contract validation and unit tests passed.
- Do not mark #297–#304 as passed until each exact-SHA run completes. Inspect any failed Android job logs and repair the root cause.
- APK: none built or installed. No physical-device acceptance performed.
- Next: poll exact-SHA runs #297–#304. Continue the photo OCR/translation lifecycle audit (especially cancellation, repeated image selection, OCR completion after manual edits, and bitmap/resource cleanup), then continue text/photo consistency and full-app regression. Build APKs only when the integration gate is met.


## Camera capture and translation speech lifecycle hardening (2026-12-27)

- Exact-SHA CI reconciliation from the previous checkpoint:
  - #297 / `52121676419`, SHA `7cc74fa4d3c05e92fdd765c6305839605dd16b88`: **success**.
  - #298 / `52121694237`, SHA `7d42d2ae077f959d0f54e953e0f990088ed76d80`: **success**.
  - #299 / `52121705411`, SHA `36cfa8563cfbb44ff7740f1a68ea6d235d4dc75c`: **success**.
  - #300 / `52121726894`, SHA `75254168c309f4aafb1b9856feee23937b7c9b8b`: **success**.
  - #301 / `52121737028`, SHA `1b23346aa711d0d18d2058c35e601555426b2a2e`: **success**.
  - #302 / `52121752653`, SHA `eef46056dbbb845474d53fe25ca64b58f4beac8a`: **success**.
  - #303 / `52121782734`, SHA `dc440dd125eeb022c9f0836ccd13b05ec3a4fa4b`: **success**.
  - #304 / `52121792651`, SHA `d044e92b930e25bbfff834de8f76333d86eaa14f`: **success**.
  - #305 / `52121844977`, SHA `d9ad2fd63b70f9d1e861dfdd3377277e60c12bf5`: **success**.
- New source audit found a stale-callback window during camera capture: the previous photo's OCR/translation request remained current while the camera app was open. A delayed callback could update the screen while a new capture was pending.
- Added `invalidatePhotoTranslationWork` to invalidate both OCR and translation generations together, and invoke it as soon as a new camera capture starts. This fences all prior photo callbacks before handing control to the external camera app.
  - `338e4cb4cfc05581516d7f35749ccc426044fa4e` — shared invalidation helper.
  - `e6e90a5634897f761ba5e4969eee1f5e4cb69800` — invalidate stale OCR/translation when camera capture begins.
  - `32bace8c9b4ab9de9c9ce0a7472f5fb27edab075` — regression test asserts both pending request generations are invalidated.
- Translation speech could continue reading an old result after the user edited/cleared its source text. Both text and photo translation now stop TTS safely when source content changes; photo translation also stops speech when a new camera capture starts.
  - `8baafec45b56da9ecb3797dd6c1a0ee4ba9b50f6` — stop stale TTS when text translation input is edited or cleared.
  - `cedb4c65b5ff67708a1d534622d662680556df30` — stop stale TTS when photo OCR text is edited or camera capture begins.
- Exact-SHA Actions at this checkpoint:
  - #306 / `52122476809`, SHA `338e4cb4cfc05581516d7f35749ccc426044fa4e`: **in progress**.
  - #307 / `52122486784`, SHA `e6e90a5634897f761ba5e4969eee1f5e4cb69800`: **in progress**.
  - #308 / `52122496596`, SHA `32bace8c9b4ab9de9c9ce0a7472f5fb27edab075`: **in progress**.
  - #309 / `52122531587`, SHA `8baafec45b56da9ecb3797dd6c1a0ee4ba9b50f6`: queued at last check.
  - The exact-SHA run for `cedb4c65b5ff67708a1d534622d662680556df30` had not yet appeared in the run listing at the last check; query again before recording its run number/state.
- Next: poll #306–#310 to terminal state; read failure logs and fix any root cause. Continue the cross-module regression audit, particularly input edits during TTS playback, cancellation/re-entry and stale model-download callbacks.
- PR #3 remains open/draft/unmerged; branch remains `feature/next-stage-foundation`. No main writes. No APK built or installed; no physical-device acceptance performed.


## Follow-up: stop stale speech before replacement translations (2026-12-27)

- Extended the TTS lifecycle correction: starting a new text or photo translation now stops any speech still playing from the previous result before beginning the replacement request.
  - `80624b8e105d50a5776eb1df675722dc8a1c50c7` — text translation stops prior speech before a new translation.
  - `08f2cd7307db5449a81c1f23ad91cec9e38d262b` — photo translation stops prior speech before a new translation.
- The same shared exception-safe TTS wrapper is used, so a speech service exception cannot prevent the new translation request from starting.
- Exact-SHA CI at this checkpoint:
  - #306 / `52122476809`, SHA `338e4cb4cfc05581516d7f35749ccc426044fa4e`: **success**; Android validation and unit tests passed.
  - #307 / `52122486784`, SHA `e6e90a5634897f761ba5e4969eee1f5e4cb69800`: **success**; Android validation and unit tests passed.
  - #308 / `52122496596`, SHA `32bace8c9b4ab9de9c9ce0a7472f5fb27edab075`: **in progress**.
  - #309 / `52122531587`, SHA `8baafec45b56da9ecb3797dd6c1a0ee4ba9b50f6`: **in progress**.
  - #310 / `52122541365`, SHA `cedb4c65b5ff67708a1d534622d662680556df30`: **in progress**.
  - #312 / `52122608070`, SHA `80624b8e105d50a5776eb1df675722dc8a1c50c7`: **in progress**.
  - #313 / `52122617756`, SHA `08f2cd7307db5449a81c1f23ad91cec9e38d262b`: **in progress**.
- Next: poll #306–#313, including the progress-document commit and the current HEAD, until terminal. Repair any failure from its job logs. Continue cross-module regression and verify the final branch HEAD against its own CI.
- PR #3 remains open and unmerged; no main-branch writes. No APK built or installed; no physical-device acceptance performed.


## Final CI poll for camera/TTS changes (2026-12-27)

- #306 / `52122476809`, SHA `338e4cb4cfc05581516d7f35749ccc426044fa4e`: **success**.
- #307 / `52122486784`, SHA `e6e90a5634897f761ba5e4969eee1f5e4cb69800`: **success**.
- #308 / `52122496596`, SHA `32bace8c9b4ab9de9c9ce0a7472f5fb27edab075`: **success**.
- Still active at this poll:
  - #309 / `52122531587`, SHA `8baafec45b56da9ecb3797dd6c1a0ee4ba9b50f6`.
  - #310 / `52122541365`, SHA `cedb4c65b5ff67708a1d534622d662680556df30`.
  - #312 / `52122608070`, SHA `80624b8e105d50a5776eb1df675722dc8a1c50c7`.
  - #313 / `52122617756`, SHA `08f2cd7307db5449a81c1f23ad91cec9e38d262b` (latest code commit).
- For #309–#313, course-data and project/feature-contract validation steps had passed; unit-test steps were still running. No failures were observed at this poll. These runs must be checked again before the changes are called verified.
- Latest code commit is `08f2cd7307db5449a81c1f23ad91cec9e38d262b`; latest branch HEAD after this documentation checkpoint will be recorded by the resulting docs commit. No APK or device acceptance is claimed.


## TTS initialization callback status-race guard (2026-12-27)

- Found another asynchronous UI race: the TextToSpeech initialization callback can arrive after OCR/translation has already started or completed, then overwrite the screen's newer operation/result status with an initialization warning.
- Both translation screens now show the TTS initialization warning only while their original idle prompt is still present. A late TTS callback therefore cannot replace an OCR, translation, or user-action status.
  - `be764fe4d1bbf8922cd53ca3d1713d2c8fae4fa6` — text translation idle-status guard.
  - `7ed02c86cab699a02758122913e51c31d688d0d9` — photo translation idle-status guard.
- Exact-SHA CI reconciliation:
  - #306 / `52122476809`, SHA `338e4cb4cfc05581516d7f35749ccc426044fa4e`: **success**.
  - #307 / `52122486784`, SHA `e6e90a5634897f761ba5e4969eee1f5e4cb69800`: **success**.
  - #308 / `52122496596`, SHA `32bace8c9b4ab9de9c9ce0a7472f5fb27edab075`: **success**.
  - #309 / `52122531587`, SHA `8baafec45b56da9ecb3797dd6c1a0ee4ba9b50f6`: **success**.
  - #310 / `52122541365`, SHA `cedb4c65b5ff67708a1d534622d662680556df30`: **in progress**.
  - #312 / `52122608070`, SHA `80624b8e105d50a5776eb1df675722dc8a1c50c7`: **in progress**.
  - #313 / `52122617756`, SHA `08f2cd7307db5449a81c1f23ad91cec9e38d262b`: **in progress**.
  - #317 / `52122774798`, SHA `be764fe4d1bbf8922cd53ca3d1713d2c8fae4fa6`: **in progress**.
  - Exact-SHA run for `7ed02c86cab699a02758122913e51c31d688d0d9` had not yet appeared at this checkpoint; query again.
- Next: poll #310, #312, #313, #317 and the latest photo-screen SHA; repair any failure. Continue consistency and full-app regression.
- No APK built/installed and no physical-device acceptance performed.


## Voice-first continuation checkpoint (2026-12-27)

- Followed the active development automation's explicit phase order: real-time voice interaction remains the mainline until its source/test evidence and physical-device acceptance are complete. Existing text/photo translation commits are preserved; the phase header above has been corrected so the handoff does not incorrectly skip voice acceptance.
- Exact-SHA CI reconciliation for the previous text/photo lifecycle changes and their progress records:
  - #306 / `52122476809`, SHA `338e4cb4cfc05581516d7f35749ccc426044fa4e`: **success**.
  - #307 / `52122486784`, SHA `e6e90a5634897f761ba5e4969eee1f5e4cb69800`: **success**.
  - #308 / `52122496596`, SHA `32bace8c9b4ab9de9c9ce0a7472f5fb27edab075`: **success**.
  - #309 / `52122531587`, SHA `8baafec45b56da9ecb3797dd6c1a0ee4ba9b50f6`: **success**.
  - #310 / `52122541365`, SHA `cedb4c65b5ff67708a1d534622d662680556df30`: **success**.
  - #312 / `52122608070`, SHA `80624b8e105d50a5776eb1df675722dc8a1c50c7`: **success**.
  - #313 / `52122617756`, SHA `08f2cd7307db5449a81c1f23ad91cec9e38d262b`: **success**.
  - #317 / `52122774798`, SHA `be764fe4d1bbf8922cd53ca3d1713d2c8fae4fa6`: **success**.
  - #318 / `52122785040`, SHA `7ed02c86cab699a02758122913e51c31d688d0d9`: **success**.
  - #319 / `52122811619`, SHA `56eb9721f44d0ddbd4826e11c701611498050f83`: **success**.
- Voice audit found a late TTS initialization failure callback could overwrite a newer listening/translation/stopped status. Added a pure status guard, applied it to the voice screen, and added regression coverage:
  - `1514d9c208ace9c8fb23671867f8ce34839e418c` — `shouldShowTtsInitializationFailure` policy.
  - `c5c306922bf9358cfb88cec5530082c5259658f3` — guard the voice screen's TTS init callback.
  - `a26d74d9f6cd664ea269c89a604a1a5686009edd` — test idle vs newer voice-session statuses.
- Voice recognizer creation now checks `SpeechRecognizer.isRecognitionAvailable(context)` before creating the platform recognizer, rather than assuming the service exists:
  - `774297c9bf975d9402146fba9d84ffb94053707b` — explicit service-availability gate; existing start-failure policy test covers the no-recognizer path.
- New exact-SHA CI:
  - #320 / `52123686458`, SHA `1514d9c208ace9c8fb23671867f8ce34839e418c`: **in progress**.
  - #321 / `52123698948`, SHA `c5c306922bf9358cfb88cec5530082c5259658f3`: **in progress**.
  - #322 / `52123711779`, SHA `a26d74d9f6cd664ea269c89a604a1a5686009edd`: **in progress**.
  - #323 / `52123729412`, SHA `774297c9bf975d9402146fba9d84ffb94053707b`: queued at last check.
- Next: poll #320–#323 to terminal states; inspect any failed job logs. Continue voice-only source audit for any concrete defect, then device acceptance remains a required gate. Preserve all existing translation work and do not start review features.
- PR #3 remains open/draft/unmerged. No main writes. No APK built/installed and no physical-device acceptance performed.


## Voice interaction continuation: replay feedback and lifecycle safety (2026-12-27)

- Added four further voice-focused work packages after the TTS initialization and recognizer-availability audit:
  1. **Prevent playback from feeding back into active recognition.** Manual replay of the current result and conversation rows is now disabled while live or continuous recognition is active. The UI explains that replay becomes available after listening stops.
     - `e8d881742e22889fc111c4e77b80dfb44e02ae50` — extend replay policy with recognition-active guard.
     - `597fb3df329fa6c4fb4300e497c081341c64a4c1` — apply guard to both replay buttons and update explanatory text.
     - `0a080b605e8c4cbc1ac8e6b148638283a8757cf9` — regression test for replay gating during active recognition.
  2. **Keep cleared conversation history cleared.** A translation that was still pending when the user tapped “清空记录” could previously append itself to the now-cleared history. Each translation now captures a history generation; clearing increments it, so older pending callbacks cannot repopulate the list.
     - `08a4bf9f91fff8788b2c0e71b8f55405d76771ce` — history-generation policy.
     - `06c9ad8933f3a0bc6d68b6e7892ca5192c1071c8` — guard conversation append and invalidate pending turns on clear.
     - `a867cd881db3e6018b0afcd3215652fd0ea76273` — regression test for clear-vs-pending-translation race.
  3. **Stop voice capture when the app enters background.** An ON_STOP lifecycle observer now disables continuous listening, invalidates active recognition and translation generations, closes the recognition cycle, clears active partial state, and safely cancels recognition/stops TTS. The app does not claim background listening support.
     - `f8162fca8024b699221bc1d933f0745d5f7397c6` — lifecycle stop handling.
  4. **Earlier voice fixes in this execution:** guarded late TTS initialization status and checked platform recognition-service availability before creating a recognizer.
     - `1514d9c208ace9c8fb23671867f8ce34839e418c` — TTS initialization status policy.
     - `c5c306922bf9358cfb88cec5530082c5259658f3` — apply late TTS status guard to voice UI.
     - `a26d74d9f6cd664ea269c89a604a1a5686009edd` — status-race regression test.
     - `774297c9bf975d9402146fba9d84ffb94053707b` — check `SpeechRecognizer.isRecognitionAvailable` before creating a recognizer.
- Exact-SHA CI reconciliation:
  - #319 / `52122811619`, SHA `56eb9721f44d0ddbd4826e11c701611498050f83`: **success**.
  - #320 / `52123686458`, SHA `1514d9c208ace9c8fb23671867f8ce34839e418c`: **in progress**.
  - #321 / `52123698948`, SHA `c5c306922bf9358cfb88cec5530082c5259658f3`: **in progress**.
  - #322 / `52123711779`, SHA `a26d74d9f6cd664ea269c89a604a1a5686009edd`: **in progress**.
  - #323 / `52123729412`, SHA `774297c9bf975d9402146fba9d84ffb94053707b`: **success**.
  - #325 / `52123793173`, SHA `e8d881742e22889fc111c4e77b80dfb44e02ae50`: **in progress**.
  - #326 / `52123805022`, SHA `597fb3df329fa6c4fb4300e497c081341c64a4c1`: **in progress**.
  - #327 / `52123816857`, SHA `0a080b605e8c4cbc1ac8e6b148638283a8757cf9`: **in progress**.
  - #328 / `52123843239`, SHA `08a4bf9f91fff8788b2c0e71b8f55405d76771ce`: **in progress**.
  - #329 / `52123855503`, SHA `06c9ad8933f3a0bc6d68b6e7892ca5192c1071c8`: **in progress**.
  - #330 / `52123866451`, SHA `a867cd881db3e6018b0afcd3215652fd0ea76273`: **in progress**.
  - #331 / `52123913076`, SHA `f8162fca8024b699221bc1d933f0745d5f7397c6`: **queued** at last check.
  - Course-data and project/feature-contract validation passed for #320–#330 where the Android job had started; unit tests were still running except #323, whose Android job and unit tests passed. #331 had not started.
- Next: poll #320–#331 to terminal state, including this progress record's eventual commit SHA. Repair any failing test/build from job logs. Continue voice-only lifecycle audit; physical-device acceptance remains outstanding.
- PR #3 remains open/draft/unmerged. No main writes. No APK built or installed; no physical-device acceptance performed.


## Voice lifecycle follow-up: progress callback registration safety (2026-12-27)

- Wrapped `TextToSpeech.setOnUtteranceProgressListener` in the existing exception-safe TTS call helper. A vendor TTS service exception during callback registration can no longer crash voice-screen composition; speech playback remains governed by the existing readiness/language/speak acceptance checks.
  - `6ef476b708a62033d90059886903f96232323d69` — guard TTS progress-listener registration.
- Exact-SHA CI updates:
  - #320 / `52123686458`, SHA `1514d9c208ace9c8fb23671867f8ce34839e418c`: **success**.
  - #321 / `52123698948`, SHA `c5c306922bf9358cfb88cec5530082c5259658f3`: **success**.
  - #322 / `52123711779`, SHA `a26d74d9f6cd664ea269c89a604a1a5686009edd`: **success**.
  - #323 / `52123729412`, SHA `774297c9bf975d9402146fba9d84ffb94053707b`: **success**.
  - #325 / `52123793173`, SHA `e8d881742e22889fc111c4e77b80dfb44e02ae50`: **success**.
  - #326 / `52123805022`, SHA `597fb3df329fa6c4fb4300e497c081341c64a4c1`: **success**.
  - #327 / `52123816857`, SHA `0a080b605e8c4cbc1ac8e6b148638283a8757cf9`: **success**.
  - #328 / `52123843239`, SHA `08a4bf9f91fff8788b2c0e71b8f55405d76771ce`: **success**.
  - #329 / `52123855503`, SHA `06c9ad8933f3a0bc6d68b6e7892ca5192c1071c8`: **in progress**.
  - #330 / `52123866451`, SHA `a867cd881db3e6018b0afcd3215652fd0ea76273`: **in progress**.
  - #331 / `52123913076`, SHA `f8162fca8024b699221bc1d933f0745d5f7397c6`: **in progress**.
  - #332 / `52123971588`, SHA `86f4a446bf00f68ea0fb314c8f64cba3111f6f11`: **in progress**.
  - #333 / `52124037916`, SHA `6ef476b708a62033d90059886903f96232323d69`: **queued** at last check.
- The new background-stop work and the most recent listener-registration guard are not yet CI-verified. Continue polling #329–#333; inspect logs and repair any failure. The physical-device voice acceptance gate remains open.
- PR #3 remains open/draft/unmerged. No main writes. No APK built/installed and no physical-device acceptance performed.


## Voice background-state refinement (2026-12-27)

- Refined the app-background lifecycle handling so the “已停止语音聆听” notice is only shown when a voice operation was actually active or a permission request was pending. Backgrounding the app while the voice screen is idle no longer produces a misleading stop message.
  - `df7ca109273428144ef6e2d069b22a577aa40378` — add the pure `hadActiveVoiceWork` policy.
  - `2bbd81aa5ac00bda43b80da63afe3bbb58e4abe8` — conditionally show the background-stop status.
  - `4cfd5cade08a5c0fb76c6a9257411d9771cbfa7e` — test idle, listening, translating, continuous-listening and permission-pending cases.
- Exact-SHA CI reconciliation:
  - #329 / `52123855503`, SHA `06c9ad8933f3a0bc6d68b6e7892ca5192c1071c8`: **success**.
  - #330 / `52123866451`, SHA `a867cd881db3e6018b0afcd3215652fd0ea76273`: **success**.
  - #331 / `52123913076`, SHA `f8162fca8024b699221bc1d933f0745d5f7397c6`: **in progress**.
  - #332 / `52123971588`, SHA `86f4a446bf00f68ea0fb314c8f64cba3111f6f11`: **in progress**.
  - #333 / `52124037916`, SHA `6ef476b708a62033d90059886903f96232323d69`: **in progress**.
  - #334 / `52124089188`, SHA `d183eefb6959f0b1cc666d5a5f10c83445c80fd5`: **in progress**.
  - #335 / `52124119730`, SHA `df7ca109273428144ef6e2d069b22a577aa40378`: **in progress**.
  - #336 / `52124130995`, SHA `2bbd81aa5ac00bda43b80da63afe3bbb58e4abe8`: **in progress**.
  - The exact-SHA run for `4cfd5cade08a5c0fb76c6a9257411d9771cbfa7e` had not yet appeared at the last check; query again.
- #320–#328 are now confirmed **success** (see the preceding checkpoint); #323's service-availability gate and #320–#322 TTS status race are verified. #325–#328 replay gating and conversation-clear fencing are also verified.
- Next: poll #331–#337 to terminal states and inspect any failures. Continue the voice acceptance audit; real device validation is still required before declaring the voice module fully accepted.
- PR #3 remains open/draft/unmerged. No main writes. No APK built or installed; no physical-device acceptance performed.


## Voice background TTS-state completion (2026-12-27)

- Extended the background-transition active-work policy to include active TTS playback. If the app is backgrounded while a user-initiated replay is speaking, the existing ON_STOP handler now correctly reports that voice activity was stopped after calling TTS stop.
  - `842c7e84dfc55445358e8f04eee31b8a803911e3` — include active TTS in `hadActiveVoiceWork`.
  - `a6a38503a3821a63000ccbfa7c3a644a1d6aeff8` — pass the current utterance state from the voice screen.
  - `bc9ab3ad4175c2b7065cf00afb55ab1cc14a7f80` — regression test for active TTS playback.
- CI reconciliation:
  - #331 / `52123913076`, SHA `f8162fca8024b699221bc1d933f0745d5f7397c6`: **success**.
  - #332 / `52123971588`, SHA `86f4a446bf00f68ea0fb314c8f64cba3111f6f11`: **success**.
  - #333 / `52124037916`, SHA `6ef476b708a62033d90059886903f96232323d69`: **in progress**.
  - #334 / `52124089188`, SHA `d183eefb6959f0b1cc666d5a5f10c83445c80fd5`: **in progress**.
  - #335 / `52124119730`, SHA `df7ca109273428144ef6e2d069b22a577aa40378`: **in progress**.
  - #336 / `52124130995`, SHA `2bbd81aa5ac00bda43b80da63afe3bbb58e4abe8`: **in progress**.
  - #337 / `52124141664`, SHA `4cfd5cade08a5c0fb76c6a9257411d9771cbfa7e`: **in progress**.
  - #338 / `52124175756`, SHA `da923582564247d7fb38f8b6dc52b3dcd1e222cd`: **in progress**.
  - #339 / `52124228614`, SHA `842c7e84dfc55445358e8f04eee31b8a803911e3`: **in progress**.
  - #340 / `52124240005`, SHA `a6a38503a3821a63000ccbfa7c3a644a1d6aeff8`: queued at last check.
  - Exact-SHA run for `bc9ab3ad4175c2b7065cf00afb55ab1cc14a7f80` had not yet appeared at last check; query again.
- No CI failures observed so far in this group. The unit-test steps for #333–#339 were still running at the last job poll; do not mark them passed until terminal.
- Next: poll #333–#341 and inspect any failed job logs. Continue voice-first; device acceptance remains outstanding.
- PR #3 remains open/draft/unmerged. No main writes. No APK built or installed; no physical-device acceptance performed.


## Latest CI reconciliation before handoff (2026-12-27)

- Newly completed exact-SHA runs:
  - #331 / `52123913076`, SHA `f8162fca8024b699221bc1d933f0745d5f7397c6`: **success**.
  - #332 / `52123971588`, SHA `86f4a446bf00f68ea0fb314c8f64cba3111f6f11`: **success**.
  - #333 / `52124037916`, SHA `6ef476b708a62033d90059886903f96232323d69`: **success**.
  - #335 / `52124119730`, SHA `df7ca109273428144ef6e2d069b22a577aa40378`: **success**.
- Still running at the last poll:
  - #334 / `52124089188`, SHA `d183eefb6959f0b1cc666d5a5f10c83445c80fd5`.
  - #336 / `52124130995`, SHA `2bbd81aa5ac00bda43b80da63afe3bbb58e4abe8`.
  - #337 / `52124141664`, SHA `4cfd5cade08a5c0fb76c6a9257411d9771cbfa7e`.
  - #338 / `52124175756`, SHA `da923582564247d7fb38f8b6dc52b3dcd1e222cd`.
  - #339 / `52124228614`, SHA `842c7e84dfc55445358e8f04eee31b8a803911e3`.
  - #340 / `52124240005`, SHA `a6a38503a3821a63000ccbfa7c3a644a1d6aeff8`.
  - #341 / `52124251250`, SHA `bc9ab3ad4175c2b7065cf00afb55ab1cc14a7f80`.
  - #342 / `52124308543`, SHA `82048c96089f5a923ccb49fbc4b0ba1a173c1d5e`.
- #320–#333 and #335 are confirmed successful in this execution. #334 and #336–#342 remain in progress; no failures have been observed. Poll these exact runs and the next progress-document SHA before declaring the batch complete.
- Latest source changes in this execution are #339–#341 (background active-work policy and test); latest progress record is #342. PR #3 remains open/draft/unmerged. No main writes, no APK, and no physical-device acceptance.


## Development cadence update and transition to text translation (2026-12-27)

- Adopted the user's revised development cadence: group related work into meaningful packages, reduce one-line/one-commit fragmentation, avoid repeated polling of terminal CI runs, and do not keep auditing a module indefinitely when no major defect is found.
- Voice source and automated-test phase: **completed for the current development gate**. The latest source review found no new major blocker in the voice path; the existing lifecycle, recognition, TTS, callback-generation, replay, history-clear and background-stop protections are covered by tests and exact-SHA CI evidence. Physical-device voice acceptance remains explicitly **pending** and is moved to the final device-validation checklist; it does not block starting text translation. If a real device test later exposes a major defect, return to voice and fix it.
- CI reconciliation for the previous voice batch:
  - #334 / run `52124089188`, SHA `d183eefb6959f0b1cc666d5a5f10c83445c80fd5`: **success**.
  - #336 / run `52124130995`, SHA `2bbd81aa5ac00bda43b80da63afe3bbb58e4abe8`: **success**.
  - #337 / run `52124141664`, SHA `4cfd5cade08a5c0fb76c6a9257411d9771cbfa7e`: **failure caused by Maven Central HTTP 429 rate limiting** while downloading `com.google.code.findbugs:jsr305:3.0.2`; course-data and project-contract checks passed. This is an external dependency-repository throttling failure, not evidence of a Kotlin source/test defect. Later exact-SHA runs passed; no broad rerun is warranted.
  - #338 / run `52124175756`, SHA `da923582564247d7fb38f8b6dc52b3dcd1e222cd`: **success**.
  - #339 / run `52124228614`, SHA `842c7e84dfc55445358e8f04eee31b8a803911e3`: **success**.
  - #340 / run `52124240005`, SHA `a6a38503a3821a63000ccbfa7c3a644a1d6aeff8`: **success**.
  - #341 / run `52124251250`, SHA `bc9ab3ad4175c2b7065cf00afb55ab1cc14a7f80`: **success**.
  - #342 / run `52124308543`, SHA `82048c96089f5a923ccb49fbc4b0ba1a173c1d5e`: **success**.
  - #343 / run `52124372147`, SHA `d150e669404bff8df6132684ec43042b882baceb`: **success**.
  - Earlier voice batch #320–#333 and #335 were already confirmed successful in the preceding checkpoints.
- **Active development phase: text translation.** The next pass will focus on the text translation screen and its translation-engine integration, including input/edit/clear behavior, model preparation and download feedback, translation fallback, result copy and TTS. Only concrete user-impacting defects or important missing tests should generate changes. If text translation meets its phase criteria, proceed to photo translation without reopening completed voice source audits.
- Acceptance boundaries: source/test phase is complete enough to proceed; CI evidence is recorded; no APK has been built, no APK has been installed, and no physical-device acceptance has been performed.
- PR #3 remains open/draft/unmerged; branch remains `feature/next-stage-foundation`; no main-branch writes.


## Text translation phase completion and photo translation handoff (2026-12-27)

- Text translation source/test gate: **complete**. Reviewed `feature/next-stage-foundation` at head `63573513f4123193df932a2c01362d152fa3bf7d`, including `TextTranslationScreen.kt`, `TranslationEngine.kt`, `TranslationEngineTest.kt`, the route wiring in `MainActivity.kt`, and the current Android validation workflow.
- Text flow evidence: editable input invalidates stale requests and clears stale output; explicit clear stops TTS and invalidates pending work; on-device translation uses the correct Chinese/English direction; blank/failed model results fall back to the clearly-labelled local phrase dictionary; model download feedback distinguishes the two-direction offline-ready state; copy and TTS paths are present with failure feedback. Existing focused engine tests cover completion callback gating, result normalization, both model directions, offline phrase fallback, unknown/partial translations, stale request invalidation and OCR fallback.
- No major text-translation source defect was found in this bounded review. No speculative refactor or extra one-line commit was created.
- The latest full branch candidate `63573513f4123193df932a2c01362d152fa3bf7d` has Android branch validation run #344 / `52125830451`: **success**. This run covers the current tree, including the preceding translation implementation and tests.
- Photo translation consistency review: camera/gallery selection, bounded preview decoding, bilingual OCR with secondary-recognizer fallback, editable recognized text, stale OCR/translation request fencing, shared on-device translation/fallback, copy and TTS are implemented. Existing tests cover preview bounds, invalid dimensions, OCR fallback selection, and invalidation of pending OCR/translation when a new capture starts. No major source-level blocker was identified in this first-pass review.
- **Active phase: photo translation integration and regression.** Next work should focus on meaningful photo-specific gaps (camera/gallery cancellation and decode failures, OCR callback completion/failure behavior, edit-versus-pending callback races), then cross-module text/photo/voice consistency and final app regression. Do not reopen completed text or voice audits without a reproducible defect.
- Acceptance boundary: text translation source/test phase complete and latest branch CI passed; photo translation remains under integration review. No APK build, install or physical-device acceptance is claimed. Voice physical-device acceptance remains on the final device checklist.
- PR #3 remains open, draft and unmerged; all writes remain on `feature/next-stage-foundation`.


## APK delivery pipeline gap and correction (2026-12-27)

- Found a material delivery gap during final-pipeline review: `.github/workflows/android-validation.yml` previously ran course/project validation and `testDebugUnitTest`, but did not build APKs or upload build artifacts even though PR #3's stated acceptance requires Debug and Release builds plus artifact delivery.
- Added one grouped CI work package in commit `b31d2d1b12fffa8dbf808c218802eecce560bb8d`: after unit tests, the workflow now runs `assembleDebug assembleRelease` and uploads both APK output directories using `actions/upload-artifact@v4` as `EnglishLearningApp-APKs` (14-day retention; missing APKs fail the job).
- The workflow change is committed to `feature/next-stage-foundation` only. The exact-SHA workflow run for `b31d2d1b12fffa8dbf808c218802eecce560bb8d` was not yet visible through the Actions run lookup at this checkpoint; therefore Debug/Release build and artifact upload are **pending verification**, not claimed successful. Do not repeatedly poll this SHA; check once on the next run and inspect the job/artifacts if available.
- Text translation is accepted for the source/test gate; photo translation integration is the active phase. Latest earlier full-tree candidate `63573513f4123193df932a2c01362d152fa3bf7d` had validation run #344 / `52125830451` **success**. The workflow build step is a new capability and requires its own exact-SHA evidence.
- PR #3 remains open, draft and unmerged. No APK has yet been built, installed or device-accepted in this execution.


## 2026-12-28 controlled development test: persistent primary navigation
- User-reported defect: entering “我的” removed the Home and microphone navigation controls, leaving no in-app path back to Home or the live voice translator.
- Confirmed on `feature/next-stage-foundation` at parent SHA `264e77a4b6bd790f7e16bee12aabed9349099474`: the bottom navigation row existed only inside `HomePage`; `MyPage` and other destinations were rendered without a shared navigation host.
- Change: moved the three-item primary navigation to the single-activity app shell so it remains visible across destinations. Home and My retain icon + label; the center remains microphone-only and opens live voice translation. Active tab styling follows Home, Voice, or Profile.
- Added pure route-mapping/selection regression tests. No five-item navigation and no unrelated screen redesign.
- Device-level visual/interaction acceptance remains pending; source and CI evidence do not substitute for testing on the user's phone.


## 2026-12-28 navigation CI follow-up
- The persistent three-item navigation fix is already present in commit `56382329f4078909e046b7424f7968a73d991caa`: the app shell renders `PrimaryNavigationBar` after the destination content, outside the route-specific `when`, so My/Profile does not own or hide the global bar.
- Exact-SHA CI run #348 for `56382329f4078909e046b7424f7968a73d991caa` failed at the static project-contract check because `MainActivity.kt` exceeded the validator's 180-line limit; unit tests and APK builds were skipped. Run #349 for `8a662f8d742b03bf517e84856dd8cb136e8bfaf4` failed for the same reason. This is a structural validation failure, not a navigation behavior test failure.
- Follow-up: move the unchanged three-item navigation composables into `app/src/main/java/com/example/englishlearning/app/navigation/PrimaryNavigationBar.kt`, keeping the app-shell placement and behavior unchanged. Re-run exact-SHA CI after this refactor.
- Physical-device acceptance remains pending; source structure and CI do not prove the navigation has been exercised on the user's phone.


## 2026-12-28 continuous-development run: navigation compile fix
- Resumed from branch head `a291c2fedf615b45324c4a8f5e1f345f08d3299e`; PR #3 remains open/draft/unmerged.
- Exact-SHA CI run #350 (`52303972716`) for that SHA completed with failure. Course-data and project-contract validation passed; Kotlin unit-test compilation failed because `PrimaryNavigationBar.kt` used `Modifier.size` without importing `androidx.compose.foundation.layout.size`. Debug/Release APK build and artifact upload were skipped. This is a source compilation defect, not an external dependency failure.
- Fixed the missing Compose layout import in `app/src/main/java/com/example/englishlearning/app/navigation/PrimaryNavigationBar.kt`.
  - Commit: `1327906dac87f0aaf831296155d65dc4c43ffb46`.
- The new commit's exact-SHA CI result must be checked before treating this fix as verified. No APK build/install or physical-device acceptance is claimed in this checkpoint.


## 2026-12-28 continuous-development follow-up: navigation CI reconciliation
- Rechecked the exact-SHA CI for the Compose navigation import fix:
  - Run #351 / ID `52306902353`, exact SHA `1327906dac87f0aaf831296155d65dc4c43ffb46`: **success**. Course-data validation, project-contract validation, unit tests, Debug/Release APK builds, and artifact upload all completed successfully.
  - Current branch/PR head `72de9d3a7a59cb6224e8c836879c2c4d760187ef`: run #352 / ID `52306914229`: **success**, with the same validation, test, build, and artifact-upload steps successful.
- The missing Compose `size` import is therefore CI-verified at the exact fix SHA; the branch head including the progress record is also CI-verified.
- PR #3 remains open and draft, not merged. No main-branch write or force push was performed.
- CI has generated Debug and Release APK build artifacts as part of its validation workflow; these are CI artifacts only, not a user-delivered or device-installed release. No physical-device acceptance is claimed.
- Photo translation remains the active source/integration phase. The bounded review of `PhotoTranslationScreen.kt` confirmed existing bilingual OCR fallback, editable OCR text, request invalidation, bounded preview decoding, translation fallback, copy and TTS paths. No new independently reproducible photo defect was established in this pass; do not create a speculative change just to increase the work-package count.
- Next: continue with a focused photo-flow review only where a concrete user-impacting gap can be established (especially picker cancellation, camera cancellation/cache cleanup, and OCR/translation callback ordering). Then run the full cross-module regression and final device acceptance checklist. Keep source-level CI success distinct from physical-device acceptance.

## 2026-12-28 photo capture cancellation cleanup

- Focused review of `PhotoTranslationScreen.kt` found a concrete cache-lifecycle gap: when the external camera activity returned `success=false`, the pending `content://` URI was left in Compose state and its temporary file under `cacheDir/images` was not deleted. A camera-launch exception could also leave the newly created file behind.
- Added a pending `File` reference alongside the URI. On cancellation/failure, the screen now clears both pending references and deletes the temporary camera file; if launching the camera throws, it deletes the file and clears the pending state. Successful capture keeps the file available for the existing OCR pipeline.
- Added `CancelledCameraPhotoCleanupTest` covering cancelled capture deletion, successful capture preservation, and a missing-file safe path.
- Commits:
  - `1bd4d2e5e5a0c4d5f00bd2dfb14a7b8aafde408a` — clean up cancelled camera capture files.
  - `86aaed7f250d9f82a26922b97724b84a16c27910` — add cleanup regression tests.
  - `e6d3a5df72902b50df3ebddbc97f872c0ee69451` — also clean up when camera launch itself fails.
- Exact-SHA CI at this checkpoint:
  - `e3ff152c7aa76adb0ceeb98335964d8dc27fac90` — run #353 / `52308127523`: **in progress**.
  - `1bd4d2e5e5a0c4d5f00bd2dfb14a7b8aafde408a` — run #354 / `52308674199`: **in progress**.
  - `86aaed7f250d9f82a26922b97724b84a16c27910` — run #355 / `52308687979`: **in progress**.
  - `e6d3a5df72902b50df3ebddbc97f872c0ee69451` — run #356 / `52308711624`: **queued**.
- No CI success is claimed for these pending runs. No APK was manually delivered or installed, and no physical-device acceptance was performed.
- PR #3 remains open/draft/unmerged. All writes in this work stayed on `feature/next-stage-foundation`; no main-branch writes or force push.
- Next: reconcile #353–#356 to terminal states, inspect Android job logs for any failure, then continue only if another reproducible photo-flow or cross-module issue is found. Do not make speculative changes to picker cancellation, which currently leaves the prior screen content intact.


## 2026-12-28 UI direction confirmation and photo CI reconciliation

- Re-read the live branch and PR #3 before continuing. PR #3 remains open, draft and unmerged; the writable branch remains `feature/next-stage-foundation`. Current PR head at this checkpoint: `ec7f74464e43e506454c0dbafc72230205ac1e26`.
- Reconciled the photo-capture cleanup CI batch:
  - #353 / run `52308127523`, SHA `e3ff152c7aa76adb0ceeb98335964d8dc27fac90`: **success**.
  - #354 / run `52308674199`, SHA `1bd4d2e5e5a0c4d5f00bd2dfb14a7b8aafde408a`: **success** (camera cancellation cleanup).
  - #355 / run `52308687979`, SHA `86aaed7f250d9f82a26922b97724b84a16c27910`: **failure due to Maven Central HTTP 429 rate limiting** while resolving `com.google.code.findbugs:jsr305:3.0.2`; course-data and project-contract checks passed. This is an external dependency throttling failure, not evidence of a source/test defect. Do not rewrite source or repeatedly rerun solely for this infrastructure error.
  - #356 / run `52308711624`, SHA `e6d3a5df72902b50df3ebddbc97f872c0ee69451`: unit tests passed; Debug/Release build was still in progress at last check.
  - #357 / run `52308739991`, SHA `ec7f74464e43e506454c0dbafc72230205ac1e26`: unit tests passed; Debug/Release build was still in progress at last check.
- Per the user's confirmed product direction, inspected the actual current voice and photo screen source. The voice screen still uses a vertically stacked page with separate language-direction buttons, a basic source card and a pale-blue result card; the conversation history uses simple rectangular bubbles. The photo screen still uses a vertically stacked capture/gallery row, preview image, editable OCR field, full-width translate button and a basic result card. These implementations contain the core interactions but **do not yet establish the requested Google Translate-like conversation UI**.
- New explicit UI acceptance work package (not yet implemented): redesign both the live voice dialogue surface and the photo translation dialogue/result surface to share a restrained Google Translate-inspired interaction language while retaining this app's own branding. Target behaviors:
  - Clear source/target language header and direction-swap affordance where applicable.
  - Large, immediately understandable input/recognition area and clearly separated translation result area.
  - Prominent microphone/listening/stop affordances and visible live recognition state in voice mode; preserve continuous listening, manual stop, copy, replay, history and face-to-face conversation behavior.
  - Photo mode should foreground camera/gallery selection and image preview, then present editable recognized source text and a visually distinct translation result with copy/replay controls; preserve OCR and cancellation cleanup.
  - Keep the overall app's white, minimal visual system and persistent three-item bottom navigation. Do not copy Google logos, imply Google affiliation, or change translation-engine claims. Do not alter underlying translation behavior merely to imitate appearance.
  - Add focused UI/contract tests where practical and verify the rendered layout in a real device/emulator screenshot before calling visual acceptance complete.
- This UI redesign is a real remaining task, not a completed change. No screen UI code was modified in this checkpoint. Continue with the shared visual/interaction design and implement the voice and photo surfaces as one coherent, reviewable work package; do not reopen already-passing recognition/OCR lifecycle audits absent a reproducible defect.
- No user-delivered APK or physical-device acceptance is claimed. PR #3 remains open/draft/unmerged; no main-branch writes, force push or merge.


## 2026-12-28 voice and photo translation UI refresh

- Resumed from live PR #3 / branch head `2f96bcd5697670d89dd2c0d5b8d736bbad5d375a`. PR #3 remains open, draft and unmerged; no main-branch write, force push or merge.
- Reconciled the previous photo-capture cleanup pipeline:
  - #357 / run `52308739991`, exact SHA `ec7f74464e43e506454c0dbafc72230205ac1e26`: **success**, including course/project validation, unit tests, Debug/Release APK builds and artifact upload.
  - #356 / run `52308711624`, exact SHA `e6d3a5df72902b50df3ebddbc97f872c0ee69451`: still **in progress** at last query; unit tests passed, Debug/Release build still running. Do not call it successful until terminal.
  - #359 / run `52309725251`, exact SHA `2f96bcd5697670d89dd2c0d5b8d736bbad5d375a`: in progress at last query.
  - #355's HTTP 429 dependency throttle remains an infrastructure failure, not a source-level finding.
- Implemented the planned visual refresh without changing recognition, translation, OCR, cache cleanup, TTS or conversation state logic:
  - `app/src/main/java/com/example/englishlearning/feature/translation/voice/VoiceTranslationScreen.kt`, commit `37956678a904581125e1bd49e40015b932e241aa`: replaced the plain stacked language buttons/cards with a clear source/target language header, a large recognition/input panel, a separate translation result panel with copy/replay actions, prominent start-continuous-listening and stop controls, and a more compact conversation history. Existing manual language starts, automatic detection, continuous listening, stop, copy, replay, history clearing and face-to-face alignment remain wired to the original state/actions.
  - `app/src/main/java/com/example/englishlearning/feature/translation/photo/PhotoTranslationScreen.kt`, commit `b29e7d4a9191003269b40ed8f510baf92b1755ba`: added a matching language-direction header, prominent camera/gallery actions, image-preview surface, editable OCR source panel, translation action and distinct result surface with copy/replay. Existing OCR, request invalidation, translation fallback, camera cleanup and local-processing behavior remain wired.
- These are source-level UI changes only. No emulator/device screenshot or physical-device interaction was available in this run; visual acceptance on the user's Mate 40 remains pending.
- Exact-SHA CI for the UI commits and the final progress commit must be checked before marking the UI work package verified. Do not claim builds or tests passed based solely on code submission.
- Keep the three-item persistent bottom navigation, white/minimal design, existing product behavior and all previously confirmed constraints unchanged.


## 2026-12-28 voice/photo UI CI syntax correction

- Reconciled the exact-SHA Android validation runs for the voice/photo UI refresh:
  - #359 / run `52309725251`, SHA `2f96bcd5697670d89dd2c0d5b8d736bbad5d375a`: unit tests passed; Debug/Release APK build was still in progress at the latest check. Do not mark this run successful until terminal.
  - #360 / run `52309885315`, SHA `37956678a904581125e1bd49e40015b932e241aa`: **failure** in Kotlin compilation.
  - #361 / run `52309916891`, SHA `b29e7d4a9191003269b40ed8f510baf92b1755ba`: **failure** in the same Kotlin compilation step.
- Both failed job logs identify the same concrete source error: `VoiceTranslationScreen.kt:706:1 Syntax error: Expecting a top level declaration`. The file had one unmatched extra closing brace at EOF; this was a source syntax defect, not an external dependency failure.
- Removed only the unmatched final brace. Fix commit: `f99187623a2c0906b161cc257e3a55b69bc06a2b` on `feature/next-stage-foundation`.
- The fix commit's exact-SHA workflow run was not yet visible when recorded; CI verification remains pending. Do not infer that the UI work package passes until this exact SHA reaches a terminal successful run.
- No underlying recognition, translation, OCR, TTS or navigation behavior was changed in this syntax-only correction. PR #3 remains open/draft/unmerged; no main-branch write, force push, merge, APK delivery or physical-device acceptance.


## 2026-12-28 cross-surface translation TTS locale consistency

- Cross-module review found text, photo and voice translation each independently selected the TTS locale from their translation direction or translated output. This duplicated decision logic and risked inconsistent replay behavior when a translation result contained mixed or unexpected text.
- Added one shared `translationTargetLocale(translatedText)` helper in `feature/translation/voice/LanguageDirectionDetector.kt`: Chinese Han characters select `Locale.SIMPLIFIED_CHINESE`; otherwise the app's supported English target selects `Locale.US`.
- Updated automatic voice playback, voice replay, conversation-history replay, text translation replay and photo translation replay to use the shared helper. This changes only locale selection; existing TTS initialization, availability checks, queue behavior and failure messages remain in place.
- Added a focused unit test covering Chinese, English and punctuation/number-only text. Code commits on `feature/next-stage-foundation`: `79e36c4fc3c868bab1402f47ece9f3b2cf0e49f2`, `ebdaf4ee36b7b8f65f3d53653c53f0a3e28a7254`, `afedb86acb13607325a8b11ccd8b25259fad8805`, `ed0c617d28ca3f5fc12d98562cc404c586743b56`, `3f5aee95b90dc4c255dcceed5d9562523fe8c82a`.
- Exact-SHA CI for the shared TTS change was not yet returned at the time of this progress update; verification is pending. The earlier fix CI #363 / run `52310714541` / SHA `f99187623a2c0906b161cc257e3a55b69bc06a2b` was still in progress at last query (unit tests in progress; build not started). Do not mark either work package complete until its exact SHA CI is terminal-successful.
- Cross-module navigation source review confirms the three-item persistent navigation is rendered outside the route content container in `MainActivity`; existing route tests cover Home/Voice/Profile destinations and selected-tab mapping. No navigation code was changed. Physical-device visual/interaction acceptance remains pending.
- PR #3 remains open/draft/unmerged. No main-branch writes, force push, merge, APK delivery or physical-device acceptance are claimed.


## 2026-12-28 CI follow-up after cross-surface TTS integration

- Later exact-SHA polling clarified the earlier UI validation: #359 / run `52309725251` / SHA `2f96bcd5697670d89dd2c0d5b8d736bbad5d375a` completed **success** (unit tests and Debug/Release APK build completed). This confirms that commit's code, but the later voice/photo commits had the unmatched-brace failure described above.
- Fix run #363 / `52310714541` / SHA `f99187623a2c0906b161cc257e3a55b69bc06a2b`: course/project checks and unit tests **passed**; Debug/Release APK build was **in progress** at the last poll.
- The subsequent progress-only commit run #364 / `52310753075` / SHA `fd7471af0f7545105ef3f6dda35f947d5304b5cc`: course/project checks and unit tests **passed**; Debug/Release APK build was **in progress** at the last poll.
- Shared TTS locale integration runs #365–#369 (code SHAs `79e36c4...`, `ebdaf4e...`, `afedb86...`, `ed0c617...`, `3f5aee9...`) and #370 (progress doc SHA `254bd17...`) were **in progress** at the last poll. Their unit/build outcomes are not yet known. Do not infer success from queued/in-progress status.
- Current source HEAD at this checkpoint: `254bd17df6ded4f7f9ceb5192531b528b3ea7258`. PR #3 remains open/draft/unmerged. No APK was delivered and no physical-device acceptance is claimed.


## 2026-12-28 exact-SHA CI reconciliation and launcher-icon audit

- Rechecked exact commit SHA workflows after the shared translation TTS-locale change:
  - #363 / run `52310714541`, SHA `f99187623a2c0906b161cc257e3a55b69bc06a2b`: **success**. Course data, project contracts, unit tests, Debug/Release APK builds and artifact upload all completed successfully. This verifies the voice-screen unmatched-brace syntax correction.
  - #364 / run `52310753075`, SHA `fd7471af0f7545105ef3f6dda35f947d5304b5cc`: **success**, including unit tests, Debug/Release builds and artifact upload.
  - #365 / run `52311074216`, SHA `79e36c4fc3c868bab1402f47ece9f3b2cf0e49f2`: **success**, including unit tests, Debug/Release builds and artifact upload. This is the first shared TTS-locale integration commit's exact-SHA CI.
  - #366–#370 (SHAs `ebdaf4e...`, `afedb86...`, `ed0c617...`, `3f5aee9...`, `254bd17...`) and #371 (current HEAD `e100b9a8b7c342b76322f38674aeea935a7447f2`) remain **in progress** at this checkpoint. Their course/project checks have passed; #366–#370 are in the Debug/Release build step, and #371 has not yet completed its unit-test step. Do not infer success or failure until terminal.
- A live source-tree audit found no launcher icon resources under `app/src/main/res`, and `AndroidManifest.xml` does not declare `android:icon` or `android:roundIcon`. The confirmed Library asset `EnglishLearningApp-icon-final.png` is available and was inspected. This is a concrete remaining delivery gap: the finalized artwork is not currently wired into the Android launcher. Next icon work must preserve the exact confirmed artwork, add appropriate Android launcher resources and manifest references, then verify the built APK actually packages the icon. Do not substitute a default icon or invent a different design.
- No icon source changes were made in this checkpoint. No user-delivered APK, signature compatibility, install/upgrade, or physical-device acceptance is claimed. PR #3 remains open/draft/unmerged; all writes remain restricted to `feature/next-stage-foundation`.

## 2026-12-28 development execution guardrails and voice/API scope

- User-confirmed execution rule: do not spend an extended period repeatedly inspecting, reasoning about, or retrying one blocked area. Establish a bounded diagnostic pass: identify the exact failure, capture the relevant evidence/log, decide whether it is a source defect, external service/dependency issue, missing API/credential/permission, or device limitation, and promptly tell the user when their decision or access is required. If no actionable fix is available, record the blocker and move to another valuable independent work package. Revisit only when new evidence or required access becomes available.
- Do not treat repeated analysis, repeated CI polling, or another APK build with no source/configuration change as progress. For each work package, define the expected observable outcome before editing; after a small number of targeted attempts, stop if the outcome cannot be achieved and report the blocker. Avoid packaging an APK merely to produce an artifact when the user-visible app has not materially changed.
- Cross-conversation requirements intake is now part of project startup: search accessible recent user discussions and retrospectives about this app, extract confirmed requirements, new ideas, technical constraints and lessons learned, then compare them with current source, progress documentation and tests. Record confirmed requirements in this document/backlog; keep tentative ideas clearly marked as pending confirmation; do not silently turn casual brainstorming into implementation. Do not claim access to every historical conversation where retrieval is unavailable.
- Voice scope confirmed on 2026-12-28: the current real-time two-way voice experience cannot meet the user's target without a suitable vendor real-time speech API/service and the required access/credentials/network/backend integration. Stop repeatedly trying to force the existing device speech-recognition/TTS chain to imitate that target. Continue improving and verifying the requested Google-Translate-inspired voice conversation UI, including language direction, source/recognized text, translated result, microphone/listening/stop states, copy/replay and conversation history. Clearly label actual available behavior and limitations; never imply the full vendor-backed real-time voice pipeline is implemented.
- TTS is a separate workstream from real-time voice conversation. Preserve offline/local fallback, but the target is consistent natural neural TTS across lessons, words, example sentences, text translation, photo translation and voice translation. Before choosing or integrating a vendor, verify account eligibility/region, API product and authentication, actual endpoint/model/voice availability, mainland-China reachability and stability, pricing/free tier, quota, and safe server-side key handling. Never embed secret API keys in the APK. Do not claim a cloud neural TTS integration until a real authenticated request and representative playback are verified.
- Current branch checkpoint: `feature/next-stage-foundation` HEAD `c844b0bb60c9d78cc65b9949fd7c5dd7ae7e7506`. Exact-SHA Android validation run #372 / `52311947550` for this commit: **success**. This is CI evidence only, not Mate 40 visual/functional acceptance or user-delivered APK acceptance.
- PR #3 remains open, draft and unmerged. Keep all writes on `feature/next-stage-foundation`; do not modify `main`, force-push, or merge PR #3.
- Confirmed launcher asset is the user-provided/saved artwork showing two overlapping speech bubbles (A and 文), a small central microphone and curved exchange arrows. Earlier mistaken description that it lacked these elements was incorrect. The asset still needs to be integrated into Android resources/manifest and verified in the built APK; do not substitute a different design.

## 2026-12-28 launcher icon integration

- Integrated the confirmed saved launcher artwork into Android resources as `app/src/main/res/mipmap-nodpi/ic_launcher.png` (192×192 optimized PNG, 4,382 bytes). The source artwork was resized with aspect ratio preserved and palette-optimized; the A / 文 speech bubbles, central microphone and curved exchange arrows remain part of the supplied composition.
- Added both `android:icon` and `android:roundIcon` references to `@mipmap/ic_launcher` in `AndroidManifest.xml`. No other app navigation or feature behavior was changed.
- This source change is committed on `feature/next-stage-foundation`; verify the exact commit's Android validation workflow and inspect the generated APK resource before calling the launcher icon package-verified. A successful CI build is not Mate 40 launcher visual acceptance.
- No APK has been delivered or installed; signature continuity and upgrade installation remain unverified. PR #3 remains open/draft/unmerged; no main-branch write, force push or merge.


## 2026-12-28 follow-up: launcher resource build failure

- Rechecked PR #3 head: `aec3b6745ed9cffedca38b02dcf03973930860c6`; PR remains open/draft/unmerged. No writes to `main`.
- Exact-SHA push workflow #374 (run ID `52317135340`) completed with **failure**. The course-data/project-contract validations and `testDebugUnitTest` passed. The combined Debug/Release APK build failed at `:app:mergeReleaseResources` while AAPT2 compiled `app/src/main/res/mipmap-nodpi/ic_launcher.png`; APK artifact upload was skipped.
- The user has now explicitly supplied the authoritative original artwork `蓝色双语翻译麦克风图标.png` (1254×1254 RGB). Do not use search results, generated substitutes, or earlier recollections as the source. The current committed launcher resource has not yet been reliably decoded and visually compared with this exact upload; do not mark the icon verified.
- A first bounded inspection confirms the committed launcher PNG is 192×192 and 4,382 bytes per the preceding integration note, but AAPT2 fails on it. The current connector path does not expose a reliable binary round-trip for replacing that resource from the exact uploaded source; direct network Git access is unavailable in the current execution environment. Do not keep retrying the same transfer path.
- Next: use a supported binary upload route to encode a conventional Android-safe PNG/JPEG from the exact 1254×1254 source, replace the broken resource on this branch, and verify exact-SHA CI. Until then, icon integration is blocked and APK build is not green. No APK delivered, no signature continuity/upgrade install or Mate 40 acceptance claimed.


## 2026-12-28 text-translation attribution correction

- Corrected the text-translation result label from “Powered by Google Translate” to “Google ML Kit 设备端翻译”. The screen invokes the app's on-device ML Kit translation flow; the previous wording could incorrectly imply use of the separate Google Translate product/service.
- This is a user-visible accuracy correction only. It does not add a cloud translation API, change model behavior, alter the three-item bottom navigation, or claim a new online service integration.
- Launcher binary transfer remains blocked: the available GitHub write connector accepts text or base64 strings but has no direct file-snapshot input. No substitute artwork was committed. Continue only if a reliable exact-file byte handoff is available; otherwise move to independent source work.
- Validation required: exact-SHA CI for the source change. The launcher resource failure remains independently unresolved.


## 2026-12-28 voice-translation attribution correction

- Corrected the voice-translation resolution status text from “Powered by Google Translate · 设备端处理” to “Google ML Kit 设备端翻译”, matching the actual on-device ML Kit translator implementation. This avoids implying that the separate Google Translate product/API is connected.
- Added a unit assertion for the exact user-visible source description. The earlier text-translation screen attribution correction and this voice correction are source changes; completion remains subject to exact-SHA CI.
- The launcher binary transfer remains blocked by the lack of a supported direct local-file snapshot input to the GitHub blob writer. The original user artwork has not been replaced or altered in the repository. No substitute icon was used.


## 2026-12-28 offline travel phrase coverage

- Added two explicitly useful travel phrases to the built-in offline phrase dictionary in both English-to-Chinese and Chinese-to-English directions: asking for the nearest restroom and asking for a phone charger.
- Added a focused unit test covering all four exact direction/result pairs. Existing phrase normalization and fallback behavior are unchanged.
- This is a small offline capability addition; it does not alter navigation, translation model download policy, voice-service claims, or launcher artwork.
- Exact-SHA CI is required before marking the work package complete. The launcher icon remains blocked by the unavailable reliable binary handoff; do not replace it with another image.


## 2026-12-28 voice recovery regression coverage

- Added focused unit coverage for continuous speech-recognition recovery policy: only no-match and speech-timeout outcomes may auto-resume; recognizer-busy, network and client errors must not enter an automatic restart loop.
- Added explicit checks that manual single-shot listening never auto-resumes, even for recoverable no-match/timeout errors.
- This locks down the existing recovery policy without changing recognition behavior, UI, navigation, or provider claims. Exact-SHA CI remains required.
- CI #381 for the preceding offline phrase work was still in progress at the bounded check; no pass/fail claim is made. Launcher PNG remains blocked by the unavailable exact-source binary handoff.
