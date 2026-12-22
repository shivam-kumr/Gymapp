# Changelog

## v0.8.0 — "Lock screen and your own rhythm"

### New
- **Workout on the lock screen.** While a live workout runs, one notification stays up showing the exercise, "Set 2 of 4 · 12.5 kg × 10" and the rest countdown. **Done** logs the set exactly as planned (same planner and same database calls as ticking it in the live screen) and starts the rest timer by itself. During rest it shows what's next, with +30s and Skip rest. **Edit** (or tapping the notification) opens the live workout at that exercise to change weight or reps. When everything is logged it offers **Finish workout**, which clears it and posts a short summary ("6 exercises · 18 sets · 52 min"). Finishing in the app clears it too; the in-app recap is the summary there.
- **App and notification stay in step both ways.** A set ticked in the app updates the notification straight away; Done on the lock screen updates the app, and the live screen pages to the exercise the notification moved on to. A session left idle for 3 hours, or still open after midnight, closes quietly.
- **Cycle-aware training (opt-in, off by default).** Turn it on in Settings > Training. She logs a period start (Today, Yesterday or any past date) and the app estimates where she is in her cycle from her own logged history only (28 days until two starts are logged, then her median).
  - **Soft note, no rules:** on likely harder days Train and the live workout show "Go by feel today… today's targets can flex". It never says she is weaker.
  - **Targets follow how she feels:** a new one-tap **How did that feel? Easy / Right / Hard** row appears on each exercise once a set is ticked. With the feature on, Hard eases that exercise's untouched remaining sets (about 10% lighter, rounded down to 0.5 kg; bodyweight moves drop 2 reps). Anything she typed is never changed. The calendar alone never changes a target.
  - **Her own pattern:** after 2 full cycles and 6 weighted workouts, Progress shows her performance by cycle day against her usual on the same lifts (e.g. "Your numbers tend to dip slightly on days 1–3"). Until then it says plainly that there isn't enough data yet. Once her pattern is ready, the soft notes follow her data instead of general guidance.
  - **Private by design:** stored in its own on-phone database and preferences file, both excluded from Android cloud backup and device transfer. The backup file only includes period starts when "Include in backup files" is switched on. Never shown on the streak widget, notifications or perks. "Delete all cycle data" removes it and turns the feature off.

### Improved
- Rest-finished alert clears itself after two minutes, and as soon as the next set is logged from the lock screen.
- The ongoing notification is refreshed without restarting the service each second, so updates keep working while the app is in the background.
- The notification channel is now called "Live workout".

### Under the hood
- Room schema v6: `exercise_logs.effort` (TEXT, empty = not rated). `MIGRATION_5_6` keeps all history; exported `schemas/.../GymDatabase/6.json`. New `CyclePrivateDatabase` v1 (`period_starts`) with exported `1.json`.
- Domain: `SetTargetPlanner`, `LiveWorkoutPlanner`, `LogPlannedSetUseCase`, `CyclePhaseEstimator`, `CyclePatternAnalyzer`, `ObserveCycleInsightsUseCase`, `CycleRepository` and an `ExternalCycleSource` hook for Health Connect (not wired up: it needs the Health Connect client, a permissions screen and a privacy-policy activity).
- App: `LiveWorkoutCoordinator` (app-wide owner of the live session), `RestTimerService` renders either the live workout or the plain rest timer, `RestTimerController` no longer talks to the service.
- Backup schema 4: per-exercise effort; optional `cycle` section only when opted in. Older files restore as before. The older per-day cycle tags on Calendar are exported as before.
- Tests: domain +25 (phase estimation, pattern, target easing, set logging from the notification); app: v5→v6 migration with real history in every table, cycle storage, notification text, backup opt-in.
- versionCode 8, versionName 0.8.0.

## v0.7.0 — "One app, one flow"

Built as one loop (Plan → Do → Celebrate → Reflect → Learn); see `docs/EXPERIENCE_FLOW.md`.

### New
- **Live workout screen.** "Start workout" on Train opens a full-screen session: one exercise per page, looping form demo, last session's numbers as ghost values, big set rows you can **swipe right to complete**, a segmented progress bar, session clock and the shared rest-timer dock. Minimise any time; it's the same data as Train. Screen stays awake while it's open.
- **Muscle map.** Progress shows an original front and back anatomical figure (drawn for this app). Muscles shade by working sets this week; tap one for its set count, the 10–20 sets/week guide and the exercises that trained it.
- **Personal records.** Beating your heaviest weight or best estimated 1RM (Epley, reps capped at 12) for a lift triggers confetti, a soft chime (ringer on only) and a PR card. First-ever sessions never count as PRs.
- **Strength charts.** Smooth curves you can scrub with a finger, estimated 1RM line, gold PR markers, shown in kg or lbs.
- **Form demo loop.** Exercise start and finish photos cross-fade as a short loop (tap to pause) in the guide sheet and the live workout.
- **Welcome flow** for first open (three pages and a kg/lbs choice). People with existing history skip it.
- **Friendly empty states** in Progress, Library and the live workout.

### Improved
- Scratch-card reveal uses the new confetti, a pop-in and a confirm haptic.
- Exercise photos are cached in memory so the demo loop and pager don't re-decode them.
- Rest timer dock is now one shared component for Train and Live.

### Under the hood
- Domain: `StrengthMath`, `DetectPersonalRecordUseCase` (+5 tests, 29 total passing); per-muscle weekly sets and per-session PR flags in progress data (fields have defaults, no schema change).
- versionCode 7, versionName 0.7.0.

## v0.6.0 — "World-class feel" pass

### Fixed (correctness and data safety)
- **Train screen crash after a swap.** Swapping an exercise for one that was already in the day's routine created two rows with the same id, which crashed the list on every launch that day. Swaps that would duplicate a row are now ignored (existing bad data included), and the swap sheet no longer offers exercises already on screen.
- **Restore no longer wipes data by surprise.** Restoring a backup now asks for confirmation first, runs as one database transaction (all tables are replaced or none are), and reports a failure instead of crashing. Older workouts-only backups no longer erase body check-ins and perks.
- **Weights typed in lbs or with a comma are saved correctly.** The weight field keeps what you type instead of being overwritten by rounded database values (typing 100 lbs used to end up as 1.1). Per-set weights are stored with 3 decimals, numbers are formatted with a dot in every locale, and "22,5" is accepted.
- **"Today" rolls over at midnight.** If the app stays open overnight, the Train and Calendar dates, streaks, freezes, perks and the water counter now move to the new day (on resume and at midnight).
- **Streak rescue on the 1st of the month.** A missed last day of the previous month can now be covered with a streak freeze (charged to that month's allowance). Streak badges in Progress now count freeze and rest days the same way Train and Calendar do.
- **Double taps can't flip an exercise twice.** Day-log updates are serialised.
- **Editing a weight after finishing a workout** no longer re-opens the recap sheet on every keystroke.
- **Removing a progress photo** only deletes the file once the check-in is saved.

### Performance
- The ~780 KB exercise catalog is parsed once, on a background thread at launch, instead of on the main thread (and rebuilt on every log change).
- Screen state for Train, Calendar and Progress is computed off the main thread.
- The rest-timer countdown no longer recomposes the whole app every second; only the tab-bar badge updates.
- Pulsing animations (streak flame, perk dot) redraw just the animated element; the calendar's forever-pulsing ring is now static.

### Design and feel
- **Plus Jakarta Sans** (named in DESIGN.md) is bundled and used for a complete Material 3 type scale, with tabular numerals for timers, weights and counters. Previously several roles fell back to Roboto.
- **Complete colour scheme.** Every Material role is defined, so bottom sheets, dialogs, snackbars, switches and chips no longer pick up Material's default lavender tones. Surface tint is off.
- Indigo and violet accents on More and Library replaced with the app's own palette (DESIGN.md anti-slop rule).
- **Launch:** window background matches the studio canvas in light and dark (no white flash), plus an Android 12+ splash with the peach dumbbell mark.
- **App icon:** rounded dumbbell on a warm peach gradient, with an Android 13+ themed (monochrome) icon.
- **Haptics:** set and exercise check-offs use the platform's toggle haptics (with a strong fallback on older phones), via one `SculptHaptics` helper.
- Bigger set inputs and set check buttons for one-handed use between sets.
- About screen shows the real app version.

### Tests
- Added domain tests for the month-boundary streak rescue and for lbs/locale-safe set weights (24 domain tests pass).
