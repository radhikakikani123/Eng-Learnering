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
- Phase 4: before building the screen, add the design fonts (Space Grotesk for
  headings, Inter for body) with their licence files.
- After a phase that changes the app, install it (`./gradlew :app:installDebug`).
  Do not open the app or take screenshots: the owner checks and reports.
- Device tests remove the app when they finish, so run them before installing.
- Kotlin + Compose. `shared` is pure Kotlin. White theme, indigo #3348E0; green
  and red only for correct and wrong. Original art and sounds. No timer.
- Write tests with the code. Pin dependency versions.

## Phases
- [x] 1. Skeleton (device test and launch verified on the owner's phone)
- [x] 2. Content model and validator, one failing test per rule
- [x] 3. Day 1 JSON (30 words, 7 lessons, 78 exercises; words approved)
- [x] 4. Fonts, Multiple Choice screen and text-to-speech playing Day 1 lesson 1
      (the owner has not yet checked sound and look on the phone)
- [x] 5. Lesson runner, answer checker, Matching, Tap, Typing; all 7 lessons
      playable without their Speaking items. Phone tests passed and installed;
      the owner is checking it
- [x] 6. Speaking with "I said it" fallback. Phone tests passed and installed.
      Real recognition quality and the permission prompt are NOT yet checked by
      the owner. If it hears A1 accents badly, the design says to ship Speaking
      as self-rate only.
- [ ] 7. Room, day screen, lesson notes, review notes, resume after kill
- [ ] 8. Days 2-7 (Day 7 review only), mistake pile, Day 2 recall test
- [ ] 9. One-page test script for one real learner

The Model-answer card (writing self-check) is in the design but in no phase
above. Build it no later than the first writing skill block.

## Screens
Approved designs: the owner's "English Course App — Screens" design artifact
(https://claude.ai/artifact/94PZceEBHjEjSerEehjGhE), one file per screen.
Colours are in `ui/theme/Theme.kt`, shared parts in `ui/components/`.

## Build
    ./gradlew :shared:test :app:testDebugUnitTest :app:assembleDebug :app:lintDebug

With a phone connected (USB debugging on):

    ./gradlew :app:connectedDebugAndroidTest
    ./gradlew :app:installDebug

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Content
- One file per day: `app/src/main/assets/course/day01.json` ... (Day 1 written).
- In Matching exercises, `wordIds` are in the same order as `pairs`.
- Types and rules: `shared/src/main/kotlin/com/englearn/shared/content/`.
- `./gradlew :shared:validateContent` checks the files. Every app build runs it.

## This machine
- SDK: `/opt/homebrew/share/android-commandlinetools` (set in `local.properties`,
  which is not committed). Platform 37.0, build-tools 36.0.0.
- No emulator: API 36 needs 7.4 GB free and the disk had about 2-7 GB. One was
  installed and then removed on 2026-12-07.
- Compose BOM is 2026.09.00. 2026.12.00 needs platform 37.1 or later.
- Only lint warning: targetSdk 36 is not the newest.

## Answered by the owner (2026-12-07, applied to the docs)
1. Typing and Tap have a required written prompt and optional audio.
2. A lesson under 80% shows the score and offers "Try again" or "Continue".
   The day is never locked.
3. Mistake pile: a Multiple Choice, Typing, Matching or Tap miss returns as
   Typing; a Speaking miss returns as Speaking again.

## Lesson rules as built (phase 5)
- Typed answers ignore capitals, commas and end marks; apostrophes count
  (owner, 2026-12-07).
- The 80% score counts first tries only. A repeated miss is practice. (Owner
  confirmed, 2026-12-07.)
- A matching exercise with any wrong pair counts as missed. (Owner confirmed,
  2026-12-07.)
- "Continue" on the score card opens the next lesson.
- Speaking: match = share of the sentence's words heard in order, best of the
  recognizer's guesses, pass at 80%. A low match can be retried; it becomes a
  miss only on Continue. "I said it" counts as correct. (Chosen by Claude where
  the docs do not say.)
- Mistakes are not saved yet. Phase 7 needs, for Matching, which pairs were
  missed; `MatchBoard` only counts them.

## Open questions for the owner
None.
