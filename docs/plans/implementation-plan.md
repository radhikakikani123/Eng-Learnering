# Implementation Plan: 45-Day English Course App (Android first)

Source of truth for scope: `docs/designs/english-45-day-app.md` (approved) and `docs/designs/exercise-map-ceo-plan.md` (review days, mistake pile).
Screens: the 8-screen design canvas (day, lesson notes, 5 exercise types, review notes).
This is a plan only. No code exists yet.

## 1. Goal and non-goals

Goal: by 2026-12-28, Days 1-7 are playable on an Android phone, and one real learner completes Day 1 and passes the Day 2 recall test (at least 20 of 30).

Not in this plan: accounts, backend, payments, iOS, Days 8-45 content, spaced-repetition engine, exam scoring, AI grading.

## 2. Stack (decided)

- Kotlin, Jetpack Compose, Android first. Single Gradle build with Kotlin DSL.
- Two modules so iOS can be added later:
  - `shared` (pure Kotlin, no Android imports): course models, lesson runner, answer checker, mistake-pile selector, review-notes generator, content validation.
  - `app` (Android): Compose screens, theme, navigation, text-to-speech, speech recognition, storage.
- Content: JSON files in `app/src/main/assets/course/`, parsed with kotlinx.serialization.
- Progress storage: Room (SQLite). Reason: per-word correct and incorrect counts are queried and updated on their own, so they get real tables, not one JSON blob.
- Navigation: Navigation Compose. State: one ViewModel per screen flow, state held as immutable data classes.
- Audio: Android `TextToSpeech`; speech: Android `SpeechRecognizer`, each behind an interface in `shared` (`Speaker`, `Listener`) so iOS can supply its own.
- Tests: JUnit for `shared`; Compose UI tests for exercise screens; a validation script run in CI-style check.
- Pin dependency versions when the project is created; do not assume versions in this plan.

## 3. Content model (shared module)

```
Course  -> Day[1..45]
Day     -> day, notes (goal, grammar rule), words[], lessons[]   // review day follows from the number
                                                          // review notes are generated, so no template
Word    -> id (stable, never reused), text, meaning, example, audioText, hint_native?
Lesson  -> id, block (WARMUP | NEW | PRACTICE | SKILL | QUIZ), exercises[]
Exercise (sealed):
  MultipleChoice(prompt, options[], answerIndex, audioText?, passage?)
  Matching(pairs[])
  Tap(prompt, tiles[], correctOrder[], audioText?)
  Typing(prompt, acceptedAnswers[], audioText?)
  Speaking(targetText)
  ModelAnswerCard(prompt, modelAnswer)   // writing self-check
  Every exercise carries id and wordIds[] (may be empty) so mistakes map back to words.
```

Rules the model enforces (and the validator checks): unique IDs; MultipleChoice has exactly one correct option; Tap and Typing have a written prompt (audio is optional); Tap tiles contain the correct order; Typing has at least one accepted answer; every wordId is a word taught on that day or earlier; each content day has 30 new words and 7 lessons; Day 7 (and 14, 21, 28, 35, 42) has no new words.

## 4. Storage model (Room)

- `word_progress(wordId PK, correctCount, wrongCount, lastWrongDay)`
- `lesson_progress(lessonId PK, status, bestScore, attempts)`
- `day_progress(day PK, notesRead, currentLessonIndex, completedAt, minutesSpent)`
- `answer_log(id, exerciseId, wordId, correct, dayShown)`, used to build review notes and the mistake pile.
- Schema version number from day one; a migration test per version bump. Content edits never change word IDs.

## 5. Day state machine

```
NOT_STARTED -> NOTES -> EXERCISES(lessonIndex) -> REVIEW_NOTES -> DONE
```
- Resume rule: reopening mid-day goes to the exercise that was in progress (lesson restarts at its first unanswered exercise).
- Back button on an exercise asks to leave; progress inside the lesson is kept.
- Review notes are generated when the last lesson ends (words wrong today, rule recap, 3 examples), then stored with the day.
- Day 2 block 1 is the 30-item recall test; its results update `word_progress`.
- No timer anywhere. `minutesSpent` is measured but only displayed, never enforced.

## 6. Lesson runner rules (shared module)

- A lesson passes at 80% correct. Wrong items re-queue once at the end of the lesson.
- Under 80%: show the score and offer "Try again" or "Continue". Never lock the day.
- Answer checker: case-insensitive, trims spaces, ignores commas and end marks (apostrophes count), accepts every string in `acceptedAnswers`, treats "I am" and "I'm" as equal where listed.
- Speaking: word-level match, pass at 80%; "I said it" self-rate fallback always available.
- Mistake pile: for each wrong word, the next days include it as Typing (a Multiple Choice, Typing, Matching or Tap miss -> Typing; a Speaking miss -> Speaking again). Selector is a pure function of `word_progress`, so it is unit-tested.
- Warm-up (block 1): previous day's 30 words plus yesterday's wrong words, 12 exercises.

## 7. Milestones

| # | Target date | Deliverable | Done when |
|---|---|---|---|
| M0 | 2026-12-09 | Project skeleton: `shared` and `app` modules, theme (white, indigo accent), navigation shell, empty day screen | App launches on a real Android phone |
| M1 | 2026-12-14 | Day 1 JSON (30 words, 7 lessons, about 78 exercises) plus the Multiple Choice screen playing lesson 1 | **The assignment**: lesson 1 playable on your phone |
| M2 | 2026-12-17 | Lesson runner, answer checker, and Matching, Tap, Typing screens | Full Day 1 lessons L1-L5 playable |
| M3 | 2026-12-19 | Speaking screen with Android recognizer and self-rate fallback; quick check of recognition quality on the real phone | Speaking passes or falls back cleanly |
| M4 | 2026-12-21 | Room storage, day screen, lesson notes, review notes, quiz, resume | Day 1 playable start to finish, survives app kill |
| M5 | 2026-12-24 | Days 2-7 content (Day 7 is a review day), mistake pile, Day 2 recall test | Days 1-7 playable |
| M6 | 2026-12-28 | Test with one real learner (Day 1 in 40-120 min, 20 of 30 on recall test) | **Success line** |

Content writing is the long pole: about 78 exercises plus 1-2 pages of lesson notes per day. Rough, unverified estimate: 2-3 hours per day with AI drafting and your check, about 15-20 hours for Days 1-7. Start writing Days 2-3 in parallel with M2-M3 or M5 will slip.

## 8. Screen-by-screen build order

1. Theme and shared components (button, option card, progress bar, top bar) from the approved white-and-indigo screens.
2. Multiple Choice, then Matching, Tap, Typing, Speaking.
3. Day screen, lesson notes, review notes.
4. Polish: answer feedback animation, haptics, original sounds (after M5, not before).

## 9. Test plan

Unit tests (`shared`): answer checker cases, 80% pass rule, one-time re-queue, mistake-pile selector, review-notes generator, content validator (each rule in section 3 has a failing-fixture test), day state machine transitions including invalid ones.
Storage tests: Room DAO tests, migration test per schema version, word ID stability.
UI tests (Compose): each exercise screen for correct, wrong and empty-input states; Back button; rotation; resume after process death.
Manual on a real phone: dictation on the target device (offline voices), Speaking in a quiet and a noisy room, a full Day 1 at slow pace.
Content check: the validator runs on every content change and fails the build on any broken item.

## 10. Failure modes to cover

| Codepath | What can go wrong | Handling |
|---|---|---|
| Content parse | Malformed JSON or bad item | Validator fails the build; app shows a clear error, never a blank screen |
| Text-to-speech | No offline voice installed | Show "Install a voice" message with a link to settings; exercises that need audio fall back to showing the text |
| Speech recognizer | Unavailable or denied permission | Hide the microphone, show "I said it" only |
| Storage write | Disk full or write failure | Keep progress in memory, retry, tell the learner once |
| App killed mid-lesson | Lost position | Resume rule in section 5 |
| Wrong answer data | A correct answer is marked wrong | Typing accepts all listed variants; log answers for review |

## 11. Risks and open questions

- Content volume: the 45-day content is the real cost. Mitigation: build the validator first so content can be written fast and safely.
- Speech recognition quality for A1 accents is unverified until M3.
- Day 7 as a review day means Stage 1 teaches 180 words, not 210. Update the Stage 1 target in the design doc before writing Day 8+ content.
- First language of learners: English only for now; `hint_native` field is reserved in the content schema.
- Whether recorded audio is worth the cost after the demo.

## 12. Immediate next actions

1. Create the Android project with the two modules (M0).
2. Write the content validator and the `Exercise` sealed classes before writing Day 1 content.
3. Write Day 1 JSON (M1) and build the Multiple Choice screen.
