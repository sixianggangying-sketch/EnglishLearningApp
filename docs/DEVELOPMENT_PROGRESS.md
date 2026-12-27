# Development Progress

> Durable handoff record. Verify every entry against the live branch and GitHub Actions before acting.

## Current state
- Product: Android English learning app.
- Only writable branch: `feature/next-stage-foundation`.
- Latest code commit: `de7666c364fc013da322cf3775f2d7ebb804582e` — added a simple pending-review state transition and unit tests.
- CI: a run for this exact SHA has not yet appeared in the Actions lookup; status is **pending discovery/verification**, not passed.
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
- Added unit tests for remembered, not-yet-remembered, and blank-key transitions.

## Product constraints
- Keep the experience simple for a near-beginner.
- No complex spaced-review intervals.
- Keep one clear pending-review concept, not duplicate favorite/unfamiliar markers.
- Preserve course, OCR, text translation, and voice translation capabilities.
- Never claim real-device validation without performing it.

## Prioritized next work
1. Verify CI for `de7666c364fc013da322cf3775f2d7ebb804582e`; if it fails, read the exact failing job logs and repair.
2. Audit beginner lesson flow: entry, completion, persistence, resume, and return navigation; add focused regression tests.
3. Audit voice and translation flows for permission denial, empty recognition, cancellation, network failure, retry, and lifecycle recovery.
4. Audit pending-review add/remove behavior and remove stale orphaned entries safely.
5. Build Debug and optimized Release APK, inspect artifacts and sizes, and record exact links. Physical installation remains unverified until tested on a device.

## Handoff protocol
At each run, check branch HEAD, PR #3, recent commits, Actions, and this file. Before each write, fetch latest content and blob SHA. Commit only to the allowed branch. Do not stack dependent changes on an unverified or failed commit.

## Latest handoff
- Latest branch HEAD expected before this progress-file commit: `de7666c364fc013da322cf3775f2d7ebb804582e`.
- Next concrete action: find and verify the Actions run triggered by `de7666c364fc013da322cf3775f2d7ebb804582e`, then continue the beginner lesson-flow audit.
