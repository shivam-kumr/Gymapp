# Changelog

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
