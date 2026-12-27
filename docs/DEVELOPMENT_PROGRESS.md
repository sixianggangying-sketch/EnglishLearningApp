# Development Progress

> Durable handoff record. Verify every entry against the live branch and GitHub Actions before acting.

## Current state
- Product: Android English learning app.
- Only writable branch: `feature/next-stage-foundation`.
- Latest branch HEAD before this progress update: `16c682a8b56ad073c9356332bed3f34cf9f07d23` — fixed pending-review session progression so an item marked “还不熟” is skipped for the current pass but remains saved as pending.
- CI: run #104 (`52103648718`) for `de7666c364fc013da322cf3775f2d7ebb804582e` completed successfully, including project validation and unit tests. New commits `a48892547724ab5f2c1a3bce950aeff43254e853`, `8df5f3ba6a38e9504b9903558a50410fbdbd41ce`, and `16c682a8b56ad073c9356332bed3f34cf9f07d23` still require exact-SHA CI verification.
- PR #3: open, draft, not merged. Do not merge without explicit user approval.
- APK: no new APK generated in this iteration.

## Completed foundations
- Automatic Chinese/English translation direction detection.
- Continuous voice listening and recovery handling.
- Face-to-face bilingual conversation layout.
- Assessment and mistake-review foundations.
- Unified pending-review UI direction.
- Project validation aligned with the current workflow and UI contracts.
- Memory review no longer schedules 1/3/7/14/30-day intervals: items stay pending until marked remembered; remembered items leave the pending list.
- Added unit tests for remembered, not-yet-remembered, blank-key transitions, and next-item selection across a review pass.
- Fixed a review UX bug: previously, selecting “还不熟” left the same first item on screen indefinitely. The current pass now moves to the next item without removing the skipped item from persistent pending review; when all remaining items have been shown, the learner can restart the pass.

## Product constraints
- Keep the experience simple for a near-beginner.
- No complex spaced-review intervals.
- Keep one clear pending-review concept, not duplicate favorite/unfamiliar markers.
- Preserve course, OCR, text translation, and voice translation capabilities.
- Never claim real-device validation without performing it.

## Prioritized next work
1. Verify the exact CI run for `16c682a8b56ad073c9356332bed3f34cf9f07d23` and the preceding commits; repair any failure from its exact job logs.
2. Continue auditing beginner lesson flow: entry, completion, persistence, resume, and return navigation; add focused regression tests.
3. Audit voice and translation flows for permission denial, empty recognition, cancellation, network failure, retry, and lifecycle recovery.
4. Audit pending-review add/remove behavior and remove stale orphaned entries safely.
5. Build Debug and optimized Release APK, inspect artifacts and sizes, and record exact links. Physical installation remains unverified until tested on a device.

## Handoff protocol
At each run, check branch HEAD, PR #3, recent commits, Actions, and this file. Before each write, fetch latest content and blob SHA. Commit only to the allowed branch. Do not stack dependent changes on an unverified or failed commit.

## Latest handoff
- Latest branch HEAD before this progress-file commit: `16c682a8b56ad073c9356332bed3f34cf9f07d23`.
- Next concrete action: verify CI for `16c682a8b56ad073c9356332bed3f34cf9f07d23`, then continue the beginner lesson-flow audit.
