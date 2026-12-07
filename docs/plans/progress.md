# Progress

New chat: read this file, then the three docs it builds on
(`docs/designs/english-45-day-app.md`, `docs/designs/exercise-map-ceo-plan.md`,
`docs/plans/implementation-plan.md`).

## Owner's working rules
- Do one phase, run build and tests, commit, report in a few lines (what works,
  what is not verified), then wait for "next".
- Never say something works unless it was run.
- On any conflict between the docs, ask. (Already settled: Stage 1 teaches 180
  words, not 210.)
- Phase 3: show the 30 words before continuing.
- Kotlin + Compose. `shared` is pure Kotlin. White theme, indigo #3348E0; green
  and red only for correct and wrong. Original art and sounds. No timer.
- Write tests with the code. Pin dependency versions.

## Phases
- [x] 1. Skeleton (builds; launch NOT yet seen on a phone or emulator)
- [ ] 2. Content model and validator, one failing test per rule
- [ ] 3. Day 1 JSON (30 words, 7 lessons, about 78 exercises)
- [ ] 4. Multiple Choice screen playing Day 1 lesson 1
- [ ] 5. Lesson runner, answer checker, Matching, Tap, Typing
- [ ] 6. Speaking with "I said it" fallback
- [ ] 7. Room, day screen, lesson notes, review notes, resume after kill
- [ ] 8. Days 2-7 (Day 7 review only), mistake pile, Day 2 recall test
- [ ] 9. One-page test script for one real learner

The Model-answer card (writing self-check) is in the design but in no phase
above. Build it no later than the first writing skill block.

## Build
    ./gradlew :shared:test :app:testDebugUnitTest :app:assembleDebug :app:lintDebug

With a phone connected (USB debugging on):

    ./gradlew :app:installDebug :app:connectedDebugAndroidTest

APK: `app/build/outputs/apk/debug/app-debug.apk`

## This machine
- SDK: `/opt/homebrew/share/android-commandlinetools` (set in `local.properties`,
  which is not committed). Platform 37.0, build-tools 36.0.0.
- No emulator: API 36 needs 7.4 GB free and the disk had about 2-7 GB. One was
  installed and then removed on 2026-12-07.
- Compose BOM is 2026.09.00. 2026.12.00 needs platform 37.1 or later.
- Only lint warning: targetSdk 36 is not the newest.

## Open questions for the owner
1. Typing and Tap: the design gives Typing a `prompt`, the plan gives only
   `audioText`. (Needed for phase 2.)
2. What happens when a lesson scores under 80%? Not stated. (Phase 5.)
3. Mistake pile: the plan sends a Typing miss to Tap, but the CEO plan says
   "harder" and Tap is easier than Typing. (Phase 8.)
