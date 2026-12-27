# Changelog

## 1.4.1 — UI/UX refinements for readability, feedback & large text

### Improved
- **Responsive exercise quick actions (UI-01):** expanded exercise card action pills (`Rest`, `BW`, `Plates`, `Swap`, `Form guide`) now wrap cleanly with `FlowRow` instead of clipping or hiding behind horizontal scrolling on 360 dp phones and larger font scales.
- **Large-font & narrow-width layouts (UI-02):** Train day titles wrap cleanly instead of truncating (`Legs & P...`); Progress summary tiles match heights, retain units, and allow 2-line labels; Goals headers wrap cleanly beside `New goal`; More's profile pills and `"Keep dishé running"` actions wrap cleanly so `Not now` and `How` are never clipped at 150% font scale.
- **Temporary difficulty adjustment feedback (UI-03):** selecting **Hard** when eligible remaining sets actually ease now shows a non-blocking, auto-dismissing (~4.5s) floating pill above the bottom bar/panel (or inside the Form Guide sheet) instead of a persistent inline line. Separate from the Undo snackbar, skipped for duplicates or manual-only remaining sets, and dismissed on exercise switch or rating change.
- **Complex exercise prescription readability (UI-04):** simple exercises keep their compact single-line row beside `Sets ⌄`; longer prescriptions (tempo, supersets, rest-pause) take full width above `Sets ⌄` so rep ranges and cues never squish or truncate.
- **Targeted contrast (UI-05):** local readability nudges only where measured contrast was low — partial check-circle track (`0.35 → 0.55`), Live Workout ghost previous numbers (`0.75 → 0.90`), light-mode previous/metadata/chart labels (`#4F5A6E` / `#525D70`). Global palette tokens unchanged.
- **Onboarding bottom spacing (UI-07):** added comfortable extra scroll clearance above the pinned bottom button on the Measurements and Final summary steps.
- **Adaptive chart labels (UI-09):** Weekly volume chart dynamically thins x-axis labels to prevent overlap at narrow widths and large font scales while keeping all bars/data intact; body trend chart clamps boundary dates cleanly without overlap.

### Verified (no change required)
- **Floating bottom navigation clearance (UI-08):** verified clear access to final scrollable content across tabs on 360 dp without modifying the floating navigation bar.

## 1.4.0 — Honest recaps, accurate PRs, complete backup safety

Addresses all nine engineering findings from the independent visual & code audit:

### Fixed
- **Partial workout recap** (`TrainViewModel`, `TrainRecapAndPlateSheets`, `TrainingInsightsModels`): distinguishes logged sets, started exercises, fully completed exercises, ended sessions, and completed daily plans. Ending early shows **"Session ended"** with `Done X/Y`, `Sets`, and `Volume`, plus an honest partial-session message instead of *"Session complete"*.
- **No more false personal bests in the recap** (`TrainViewModel`): uses `DetectPersonalRecordUseCase` (all-time history; first-ever lift is never a PR). Lifts heavier than the previous session without beating the all-time best are shown separately under **"Up from last time!"**.
- **Cycle backup privacy consistency** (`WorkoutBackupCodec`): when cycle inclusion is off, session-level `cyclePhaseTag` values are excluded alongside period starts.
- **No silent partial restores** (`MoreViewModel`, `MainActivity`): checks every restore category (workouts, check-ins, custom exercises, goals, cycle, profile photo, preferences, reminders, rewards) and shows a detailed dialog whenever anything fails or encounters unrecognized values.
- **Goal export failures fail loudly** (`BackupExport`): stopped swallowing `getGoalsOnce()` errors into `emptyList()`, so automatic backups never overwrite a good file with empty goals.
- **Monthly Wrapped perk count** (`ProgressViewModel`): counts only perks unlocked in the displayed month (`unlockedDateIso`), instead of the lifetime total.
- **Reversible whole-card tick/untick** (`WorkoutModels`, `LiveWorkoutPlanner`, `ExerciseSetLogCard`, `LiveWorkoutScreen`): tracks `autoFilled` (backwards-compatible optional 5th CSV field) so unticking a whole card clears auto-filled targets cleanly while preserving manual entries, keeping `Hard` easing consistent with Undo.
- **Tour rest-timer copy** (`WelcomeScreen`): no longer claims the rest timer starts automatically by default; states it's one tap away (with optional Auto-start in More).
- **Unknown backup categories reported** (`WorkoutBackupCodec`): records explicit decode `warnings` for unrecognized day types, statuses, muscle groups, cycle tags, and skipped custom exercises instead of silently falling back.

## 1.3.1 — Gym-floor polish: End workout dialog, cursor dismissal, real weights

### Changed
- **Live Workout header button says "End workout"** (or "End" before anything is logged) instead of "Finish", so it can't be confused with finishing just the current exercise. When exercises are still left, tapping it asks *"End today's workout?"* (*Keep going* / *End workout*) before opening the recap.
- **No more stuck blinking cursor** after editing weight, reps, or notes. Keyboard **Done**, tapping empty space, ticking a set, tapping BW/Plates/Swap/Easy/Right/Hard/Add set/Remove set, or swiping between exercises all clear focus cleanly.
- **Hard eases to real gym weights** instead of awkward numbers like 29 kg or 36 kg: 5 kg steps at 50 kg+ (80 → 70, 60 → 55), 2.5 kg steps at 10–49.9 kg (40 → 35, 32.5 → 30, 20 → 17.5), and 1 kg steps under 10 kg (10 → 9, 6 → 5). "Hard twice in a row" uses the same rounding.

### Fixed
- Ticking a blank set on the Train set table now fills the planned weight just like Live Workout, and **Add set** on Train caps at 10 sets to match Live Workout.

## 1.3.0 — One way of logging, in three places

Live Workout stays the main way to log at the gym. The Train set table and card tick are the quick way to log or fix sets. The Form Guide is mostly for learning the form, and its log now opens the same set rows. All three now plan, ease and log the same numbers.

### Changed
- **Hard always eases the sets she has left**, whether or not cycle-aware training is on. It lowers untouched open sets by about 10% (rounded down to 0.5 kg), or by 2 reps on bodyweight lifts, and never changes a number she typed. Cycle-aware training now only adds the cycle notes and learns her pattern.
- **Easy / Right / Hard on Train too.** After a ticked set, the Train set table shows the same "How did that feel?" row as the live workout, with the same "Remaining sets eased to…" line.
- **Form Guide logs per set.** "Save and mark complete" with one weight for every set is gone for weight exercises. The guide now has **Log sets**, which opens the same set rows as the Train card (rating row, BW and Plates included), and **Done** keeps the note and closes. Saving from the guide no longer flattens her per-set weights. Cardio keeps its minutes and "Log cardio".
- **Ticking a whole exercise card uses the same target** as the set table and the live workout: today's weight if she already did a set, the eased weight after Hard, otherwise last time's. A fresh tick now logs real sets with that weight instead of sets with no weight. Undo puts the card back as it was. An exercise saved as a whole before (old history) keeps its old tick and its numbers.

### New
- **One Plates rule, by equipment.** Plates shows for barbell, EZ bar, Smith machine and plate-loaded machines (leg press, hack squat, V-squat, pendulum, plate-loaded hip thrust, lever or "plate loaded" machines, T-bar, landmine). It doesn't show for dumbbells, kettlebells, cables, bands, bodyweight or pin-stack machines. Before, Bodyweight Squats had Plates and Leg Press didn't, and the guide showed Plates on any weight of 20 kg or more, even a lat pulldown.
- **Plates in the live workout** too, next to Form guide.
- **The right bar.** The plate calculator starts from a 20 kg bar, a 10 kg EZ bar, 15 kg on a Smith machine (with a note to check the sticker, since they differ) or no bar on a plate-loaded machine. She can switch between 20 kg, 15 kg, 10 kg and No bar. With no bar there is no "Empty bar" warm-up.
- **Plates switch per exercise** in the Form Guide ("Plates helper"), for when the name doesn't say what the machine is. Her choice is saved and is in backups.
- **BW** pill on the Train set table and in the live workout: the sets she has left become bodyweight (shown as "BW"), and tapping it again goes back to the plan.
- **Next-time line** from how the last session felt, shown before her first set:
  - Easy: "You could try 42.5 kg today" (or 1 more rep on bodyweight), with **Use 42.5 kg**.
  - Right: "Same again today."
  - Hard: "Felt hard last time. Same weight today."
  - Hard twice in a row: "You could start a little lighter today", with **Use 36 kg**. It is only offered, never applied by itself.
  - With cycle-aware training on, a Hard on a likely harder cycle day doesn't count towards the lighter offer, and the line says so.

### Kept
- All logged history is unchanged. Nothing is rewritten when the app updates; the new rules apply to what she logs from now on.

## 1.2.2 — Steppers that behave like every other app, and small fixes

### Changed
- **Every + and − in dishé now repeats while held**, faster the longer it is held, and a quick tap is still one step. It is one shared behaviour (`repeatingClickable` / `HoldStepButton`), used in setup, the weight dial and height ruler buttons, goal targets, the live workout steppers, the form guide's sets, reps and weight buttons, water, stretch hold times, and More (rest timer, reminder time, height and age). A tap counts when the finger lifts, so starting a scroll on a button does nothing.
- **Daily gym reminder at any time.** Tap the time in More › Reminders to pick any minute on the phone's clock (5:00 AM to 10:59 PM), or step 5 minutes with − and +. Setup's reminder steps 5 minutes too. Changes save a moment after the last step.
- **Rest times read in minutes after 90 s** ("2 min", "1:45 min") in More, on Train, in the form guide and in the live workout.
- **Shorter cycle note** ("Energy often dips around now. If a lift feels hard, mark it Hard and its other sets ease off.") with a small **X** at the top right. Closing it hides it for the rest of the day.

### Fixed
- **More › Default rest timer** no longer cuts off the value. The editor is now − 15s, the time, + 15s, with 60s, 90s, 2 min and 3 min below.
- **Form library:** "How to perform" and "Add to routine" showed twice when opening an exercise from the library. They show once.
- **Sets open on an exercise card:** "Form guide" always reads in full; the Rest, Plates and Swap pills share the rest of the row.

## 1.2.1 — Fixes after her first look at 1.2.0

### New
- **Remove any exercise from a routine.** Long-press an exercise card on Train and confirm, or open its form guide and tap **Remove from Push** (or whichever day). Built-in exercises can go now, not only the ones she added. Undo is on the message that follows, and **Bring back N removed exercises** under "Add exercise from library" puts that day's ones back. Adding one again from the library also brings it back.
- **Her history stays.** Only the plan changes. Logged sets, records and charts for a removed exercise stay as they were, and an exercise she already logged on a date still shows on that date's list. Removing a swapped exercise removes the one it stood in for. The list of removed exercises is in backups.
- **Type the target weight.** In setup, tap the target number (it has a dotted coral underline) to type it, in kg or lbs; it is kept inside the usual range.
- **Hold + or − to go faster.** Holding a + or − button in setup keeps stepping, faster the longer it is held (target weight and the reminder time).

### Fixed
- **The reward path no longer sits on the path chips.** The peach above her current stop now has its own room under "Days in a row / All gym days", on the Progress card and in the whole path sheet.

### Changed
- The second lawyer avatar now has curly hair.

## 1.2.0 — Her picture, the whole path, and a tick you can hear

### New
- **Profile picture in More.** Tap the circle at the top of More (it now has a small pencil). She can **upload a photo** with the phone's own photo picker (dishé only ever sees the one photo she picks), or **pick one of 10 avatars** drawn for dishé in its colours: a bunny with a dumbbell, a lawyer with her gym bag, a peach with a water bottle, a panda stretching, a cat with a kettlebell, a lawyer doing curls, a bear lifting a barbell, a penguin with a towel, a pup with headphones and a duck with a yoga mat. "Remove picture" goes back to the plain icon.
- The photo is cropped to the middle square and shrunk to about 30 KB, kept in the app's private files (never in the gallery), and goes into her backup file while it is her picture, so it comes back on a new phone. An avatar choice is in backups too. Picking an avatar deletes the old photo from the phone.

### Reward path
- **The Progress card shows only the next three treats**, in full, with **See the whole path · N treats** under them. Nothing is cut off or faded any more.
- **See the whole path** opens a full-height sheet with the entire path (Days in a row and All gym days), opening scrolled to where she is now.
- **Tap any heart**, on the card or in the sheet, for a small pop-up: the milestone, how many days are left (for example "8 more days in a row") with its progress bar, or whether its treat is earned, opened, saved for later or enjoyed, with the date. An earned treat has **Scratch it** or **See treat** right there. The treat itself stays a secret until she earns it. Tapping a locked treat's label opens the same pop-up; an earned one still opens its card.

### Fixed
- **The ruler, weight dial and birthday wheels now tick out loud.** The tick used Android's key click, which only plays with the phone's "Touch sounds" setting on, and realme ships with it off. dishé now plays its own soft 30 ms tick (made for dishé, bundled in the app), still with the little vibration. It is silent when the phone is on silent or vibrate, and follows the phone's system sound volume.

## 1.1.0 — About you

### New
- **A short "about you" setup on a new phone.** After the welcome page, "Start your journey" now asks six quick questions before the tour, one per screen, in the welcome page's carbon look: height and age (the height ruler, cm or ft·in), today's weight (the weight dial, kg or lbs), tape measurements (waist, glutes / hips, thigh, arm, neck, each optional, with "How to measure"), goal (and an optional target weight), how often she trains (and a daily gym reminder), and cycle-aware training (opt-in, with the last period start). A Ready page shows her answers and her daily calories, protein and water.
- **Quick and forgiving.** Every question has "Not now", "Skip setup" jumps to the tour, a progress bar shows where she is, Back goes to the previous question (and from the first one to the welcome page, never into the app), and Back from the tour returns to the Ready page.
- **Nothing new is stored.** Each answer goes where More already keeps it (Goals and profile, Body check-in, Reminders, Cycle-aware training), so all of it can be changed later from More and is in backups exactly as before. Weight and measurements become the first body check-in ("Starting point"); doing setup again the same day updates that check-in instead of adding another.
- **Who sees it.** Only a phone with no workouts sees the welcome and setup. "Restore from backup" skips both. Phones that already have workouts never see it.
- **Preview without changing anything:** `adb shell am start -S -n com.sculptflow.app/.MainActivity --ez dishe_preview_setup true` opens the setup straight away and saves nothing (`dishe_preview_welcome` still opens the welcome page, now followed by the setup).

### Changed
- The kg / lbs choice moved from the last tour page into setup (weight step), next to the weight dial.

### Smoother day switch and 120 Hz
- **Switching days on Train no longer stutters.** The day's colour used to fade across the whole app's theme, which rebuilt every screen on every frame of the fade (about half a second). The theme now changes in one step; the soft colour shift comes from the background glow, which fades without rebuilding anything.
- **Fast screens get fast frames.** On a 90 or 120 Hz phone, dishé asks for the screen's fastest mode. The phone can still lower it to save battery. Nothing changes on a 60 Hz screen.
- `tools/measure-day-switch.ps1` taps through the day pills and prints the frame numbers, the same way every time (test phone only: it saves the last day it taps as today's plan).

### Open pages
- **Height is an open ruler.** No more box: the big number sits on top, a coral pointer marks the middle, and a full-width ruler slides under it from edge to edge. Labels every 10 cm (or on each foot and half foot in ft · in) always stay readable, because the pointer stops above them. The same ruler replaces the boxed one in Body check-in.
- **Birthday has its own page**, right after height, with her age big above the wheels. Setup is now seven questions.
- **The weight dial sits open on the page** too, with no card around it.
- The Stretch day is called **Stretch** everywhere it is shown, so it no longer cuts off as "Stretch & Mo…".

### From Fittr's feel, in dishé's design
- **Body fat trend.** The body fat card on Progress (worked out from height, waist, hips and neck) now shows how it moved since her first estimate ("−1.2% since 12 Nov") and a small trend line. A check-in that only re-measures the waist still counts; the other two carry over from her last check-in. The Ready page in setup shows the estimate too when she gave all three.
- **Scale and heart from Health Connect.** Optional, asked beside steps and sleep (or with **Add scale and heart** in More › Health Connect when already connected). Body check-in offers the weight her scale saved that day ("From your scale: 58.4 kg · Use"). The recovery card on Progress adds resting heart rate and HRV next to her usual, with a soft note when her heart is working harder than usual. Read only, kept on the phone, never in backups.
- **Setup polish.** Picking a goal moves on by itself, and so does "No, thanks" on cycle-aware training. Age is now a birthday wheel (day, month, year) that starts on her birthday, and her age then grows by itself every year. A short "Putting your plan together" moment comes before the Ready page (tap to skip). The welcome page's second line takes turns with a few short lines.
- Target weight moved from the Goal page to the Weight page, under today's weight, so the Goal page is one tap.

### Smoother
- **Setup moves like a page turn.** Next pushes the whole page left in about a fifth of a second; the new page's words then rise into place (the Ready page a little slower). Back is instant.
- **The height ruler glides after a flick** for up to about a second and settles exactly on a whole cm, with a tick on each cm and no bounce. Before, a hard flick moved it about one cm. Also in Body check-in.
- **A soft tick you can hear.** The height ruler and weight dial now give a quiet click on each step along with the vibration, in setup and Body check-in. It uses the phone's own key click (no sound file) and stays silent when the phone is on silent or vibrate, or Touch sounds is off.
- **The weight dial stops where she lets go** and settles on the nearest 0.1, like a kitchen scale, instead of coasting past her number.
- **Faster to start.** dishé now ships a startup profile, so its own code is ready on first open instead of being compiled while she uses it (the first Train day switch was the slowest frame).
- **Lighter screens.** Ticking a set no longer redraws every exercise card; switching days on Train reuses the cards instead of rebuilding the list; a Calendar month change no longer re-measures the screen (the grid is always six weeks tall); the background glow is kept between frames instead of being repainted; and the app under the welcome and setup stops animating.

### Fixed
- **A treat no longer stays waiting after an undo.** If ticking a set (or a whole exercise) earns a treat and she undoes it, the unopened treat goes back until she earns it again. A treat she has opened, or earned on an earlier day, is always hers.
- Under the welcome and setup, TalkBack no longer reaches the screens behind them; the Ready page's targets fit on a 360 dp phone; ruler labels no longer sit under the pointer; the last card on each setup page clears the Next button.

## 1.0.2

### Changed
- **The reward path moves on by itself.** It now opens on the next treat, with the last claimed one peeking out above it. Claiming a treat slides the path up; scroll inside it to see the whole path.
- **Surprises in one row.** They scroll sideways and take less space.

### Fixed
- **Claimed surprises go to the memory shelf.** They used to stay under Surprises.

## 1.0.1

### Fixed
- **Swap to any exercise from the guide.** The swap options on an exercise's guide page now have "Choose from all exercises" with search and muscle filters, like the swap in the Sets menu. Works on Train and in the live workout, and the guide moves to the exercise you pick.
- **Birthday card on the wrong day.** An unopened birthday card could pop up after any later workout. It now opens by itself only on the birthday, and otherwise waits on the Perks tab.

## 1.0.0 — Ready for everyday use

### New
- **Release signing & ProGuard hardening.** Signed release builds read `keystore.properties` (never committed), with defensive R8 keep rules for Room, Glance and Health Connect.
- **Survives background killing (ColorOS / realme).** One-time "Keep dishé running" card in More opens battery settings and shows the ColorOS steps; once allowed, it says "Background activity allowed". Rest timers now also set a backup alarm (`RestDoneReceiver`) so "Rest done" fires even if the service is killed. Daily backup re-enqueues its schedule on app start and highlights in coral with "Back up now" when older than 48 hours.
- **Offline exercise pictures.** App-wide Coil loader with a 250 MB disk cache (`respectCacheHeaders(false)`), Wi-Fi-only background prefetch for routine exercises and their top swaps (on launch and after routine changes), and a soft sand placeholder/error state instead of an empty grey square.
- **Restore drill test.** Added `RestoreDrillTest` covering full export → wipe → restore on the latest Room v8 / backup v5+ schema (sessions, sets, goals, check-ins, perks, routine edits, cycle starts, settings) plus older v4 backup compatibility.

## 0.10.0 — The app is now dishé

### New
- **New name: dishé** (ದಿಶೆ, "direction"). It shows under the icon, in the About screen, the lock-screen notification, the Today widget, the streak widget's name, shared workouts and perk pictures, and the Health Connect page.
- **New icon: growing plates.** Three plates that grow along a dotted path to a coral goal plate, on carbon. Adaptive icon with a themed (Material You) layer for Android 13+, and the same mark on the Android 12+ splash.
- **New welcome page.** First open starts on a carbon screen with the rising path line, the mark, "dishé" in Sora, ದಿಶೆ in Baloo Tamma 2 and "Your direction. Your journey." The path draws itself in (it appears at once with reduced motion on).
  - **Start your journey** opens the short tour as before (with the kg or lbs choice).
  - **Restore from backup** picks a backup file and restores it straight away (older Sculpt & Peach backups work), then opens the app. A file that isn't a backup keeps her on the welcome page with a short note.
- **The wordmark has a coral é.** "dish" in sand and the é in coral, on the welcome page and the About page.
- **A new About page, for Disha.** More → About dishé opens a full brand page (carbon, the rising path, the growing plates mark) with a note for Disha in a centred editorial layout: "For Disha.", "You are the direction behind Dishé.", the note, ನಿನಗಾಗಿ ♡ and "For you, always." It replaces the old About dialog. Close with the × or Back.
- **Screen titles are now in Sora**, the brand face: Train's day title ("Push Day"), Calendar, Progress, More, Form library, Body check-in and the titles of the three tour pages. Everything else (exercise names, sets, weights, buttons, sheet titles, body text) stays Plus Jakarta Sans.
- **The tour matches the welcome page:** coral instead of today's split colour, the wordmark with its coral é, clearer small labels, and Legs & Peach in its own purple.
- **More treats for all her gym days:** 150 jewelry, 200 new gym outfit (was 150), 250 manicure and pedicure, 300 a day out with a bnb stay and 365 fancy dinner (was 200), each with its own drawing.
- **Three more surprises,** hidden until earned: the first workout after seven or more full days away, a workout on her birthday (comes back every year), and 100,000 kg lifted in total.
- **Backups now include her settings:** theme, units, height, age, body goals, rest timer and reminders. After a restore, "Include cycle data in backups" stays on if it was on.
- **The rest timer's "Next" line keeps up** when she starts the timer by hand and goes on ticking sets.
- **Daily backup.** More → Daily backup: she saves one file once (in Google Drive, through Android's own save screen) and the app updates that same file about once a day, with internet. Opening the app catches up when the last one is over a day old. The row shows when it was last backed up and says so when it can't write to the file any more. No Google sign-in, and the app can only open that one file. An empty phone never overwrites a backup. On a new phone, "Restore from backup" can open the file from Drive. Exporting by hand works as before.
- **Period dates from Health Connect.** In Cycle-aware training, "Read period dates" picks up period starts that Flo (or another app) shares with Health Connect, so she logs them in one app. Off until she turns it on, read only, and asked separately from steps and sleep. Her own dates win, a start she removes stays removed, and logging by hand still works.
- **209 fun comparisons instead of 49,** ten of them for a lawyer.
- **Backups are now saved as `dishe_backup_<date>.json`.**
- Sora and Baloo Tamma 2 are bundled (SIL Open Font License, in `third_party/`), so the Kannada looks the same on every phone, offline.

### Unchanged on purpose
- The package id (`com.sculptflow.app`), the database and backups are untouched, so updating keeps all her history.
- The rest of the app keeps its current look; the brand colours are only on the icon, splash, welcome page and About page (see `DESIGN.md`).

### For checking
- The welcome page only shows on a phone with no workouts. To see it on a phone that has history, without clearing anything: `adb shell am start -S -n com.sculptflow.app/.MainActivity --ez dishe_preview_welcome true`. In the preview, Restore and the kg/lbs choice do nothing, and closing it changes no settings.

## 0.9.1 — Fixes from the 0.9.0 phone check

### New
- **A cute scratch card for perks.** A blushing peach watches while she rubs a glittery heart. At 60% it opens with flying hearts, a little treat and a love note. Seven colours (strawberry, lilac, cherry, peach, mint, sky, butter), shuffled every time the app starts. "Open it for me" and "Scratch again" are there too, and "Show him" sends a picture in the same style.
- **More perks, three ways to earn them.** Days in a row (7 to 90, as before, but a new round starts after the 90-day wish). All her gym days, which never reset: 25 snack delivery, 50 breakfast in bed, 100 flowers, 150 gym outfit, 200 fancy dinner. Two surprises, never mentioned until earned: a letter for her first goal, and winning every argument for ten personal bests. They pop up with the set that earns them (after the live workout, if one is running) and then stay under "Surprises".
- **A cute Perks tab.** The peach says what is waiting or how far the next treat is. Breakfast in bed shows "Saved for later" until it is claimed.
- **A reward path.** Rewards wind down the page: earned ones on a coloured road, the peach where she is now, locked ones along dots. One path for days in a row, one for all gym days.
- **A memory shelf.** Claimed treats stand on a shelf with the date they were claimed. The database moves to version 8 for that date; treats claimed before show the date they were earned.
- **Fun comparisons.** "You've lifted 100,000 kg. That's about 16 elephants." 49 of them, a different one each time the Perks tab opens, on "Another one", and after every workout. None repeats until she has seen all that fit her numbers.
- **Choose any exercise as a swap.** "Machine taken?" has "Choose from all exercises": the whole library (860+) with search and a muscle filter, closest matches first, last weights shown. Search understands "db", "rdl", plurals and "pull down". What is already in today's plan is greyed out. A swap picked this way is suggested again next time.

### Changed
- **One look across the app.** Same screen titles, card padding, gaps, filter chips, title actions, buttons, day cells and status colours on every screen, and labels in sentence case. The rules are in `DESIGN.md`.
- **Less text.** Goals show only the dates beside their chip ("Around Feb 19 · goal Feb 17"); several helper texts are shorter.

### Fixed
- **Perks earned together** open one after the other. Closing a card without scratching keeps them all on the Perks tab instead of popping up again after every exercise.
- **"Days until your next treat"** on the recap and streak widget skips treats she already has.
- **A goal expected a few days late** no longer says "on time".
- **Compare two check-ins** in inches: the change always matches the two values shown.
- **No dark buttons for a moment at start** when the phone is dark and the app is set to Light. The empty window Android shows while the app loads still follows the phone's own theme.
- **Faster start.** The exercise catalog, the More tab and Health Connect are no longer prepared on the main thread at launch. A new `phone` build type (`./gradlew :app:assemblePhone`) is optimised like release but signed with the debug key, so it updates the installed app in place and keeps its data.
- **A workout started by mistake can be ended.** The live workout shows "End" until something is logged, then "Finish".
- **Smarter swaps, rebuilt.** Every lift in the plan has hand-picked stand-ins that train the same movement at another station, and none of them is already in that day's plan. Exercises added from the library are matched by movement and station instead of alphabetically by muscle. Her usual swap still comes first; other history only moves an exercise up when it is the same movement. Stretches and mobility drills are never suggested for a lift.
- **Exercise details are no longer cut off** on Train: long ones wrap, so the reps always show.
- **Water shows what was logged:** one glass reads "0.25 L", not "0.3 L".
- **A reached goal** shows its target and "best so far", instead of "70 → 60 kg".
- **Compare Two Check-Ins** uses her last measurement when a check-in only has a weight, and says when it was taken.
- **Right pictures** for Flat Bench Dumbbell Press and Dumbbell Rear-Delt Flyes (loaded online, like the other library pictures).
- **Messages no longer cover "Complete set"** in the live workout.
- **Streak widget** says "Done" only when the whole plan is done, otherwise "Legs & Peach · 3 of 15".
- **The live workout notification** is no longer filed under silent notifications. It still makes no sound or vibration. It uses a new channel, so any changes made to the old one start fresh.
- **Body Check-In** no longer says "Nothing to save yet" when a photo or profile change is ready to save.
- **Train and the live workout plan open sets the same way**, so the card no longer shows 0 kg when the next set is planned at 20 kg.
- **Today widget in optimised builds** no longer hangs on its loading spinner (a WorkManager class was missing a shrinker keep rule).
- **Tapping an exercise name** on Train opens its guide, like tapping the photo. Only the "Sets" button opens the sets.
- **Compact Train screen layout:** single-row exercise cards with inline `Sets` (the "Last" hint line stays removed), slimmer routine card (44 dp ring, no eyebrow), tighter header/tabs/chips/list spacing, and a 58 dp floating tab bar so ~4 cards fit above the bar.
- **Goal, swap, photo compare and Health Connect sheets** stay below the status bar.
- The Swap pill is on the opened exercise card (the 0.9.0 notes said every card).

## 0.9.0 — Goals, machine swap, photo overlay, Today widget, Health Connect

Version 0.9.0 also includes the full UI/UX review pass listed under "Unreleased" below.

### New
- **Goals with a finish line.** Progress › Stats opens with a Goals card. Pick a lift, set a target (steps of 2.5 kg / 5 lb, a suggestion one step past her best), and optionally a date. Each goal shows how far she is, a pace chip (Ahead, On track, Behind, Steady, Reached) and, once there are three sessions over ten days, the date her trend reaches the target. The live workout shows a small goal chip on that lift, and a set that reaches a target is celebrated once. Goals are in backups (old backups restore without goals).
- **"Machine taken? Swap it."** A Swap pill on every exercise card and a "Machine taken?" link in the live workout open a sheet with three alternatives for the same muscles: the ones she picked before for this lift first, then the ones with her own history, each with last time's weight and a suggested start. Stretches and cardio never swap into strength work.
- **Progress photo overlay.** Body Check-In has Take photo / From gallery. The camera shows her previous photo as a see-through ghost (adjustable), a 3 or 10 second timer and front/back flip, with Retake / Use photo. Body › Progress photos has Compare, a before/after wipe slider with date pickers.
- **Today widget.** A new home-screen widget in three sizes: today's split, exercises done as a ring, what's up next, the streak, and one button (Start, Resume, View or Open). Start opens straight into today's workout. Follows dark and light mode and the app's colours; the existing streak widget stays.
- **Health Connect steps and sleep (opt-in, read only).** More › Data and privacy › Health Connect. When connected, Body shows last night's sleep, today's steps and 7-day averages, and Train adds a soft note on a short night. Nothing is written to Health Connect and nothing leaves the phone; "Turn off" removes access.
- **Build check on GitHub.** `.github/workflows/android-build.yml` runs the unit tests and builds a debug APK on every push to main and every pull request.

### Data
- Room database 6 → 7: new `strength_goals` table, additive migration, schema `7.json` committed. Cycle data stays in its own private database.
- Backup format 5 adds `goals`.
- Rest timer auto-start is unchanged (off by default).

### Tests
- New: GoalProjectorTest, SwapSuggesterTest, RecoveryAndWidgetTest (domain), RoomMigration6To7Test, WorkoutBackupCodecGoalsTest (app).

## Unreleased — full UI/UX review pass

Reviewed on a phone in dark and light mode, with generated training data (7 days to 6 months) as well as an almost empty app.

### New
- **New tab bar.** Floating bar with its own icon set, a clear selected state, the rest countdown on Train and a dot on Progress when a perk is ready.
- **Thumb-zone controls in the live workout.** A bottom panel with weight (±2.5 kg / 5 lb) and rep steppers, "Complete set N", "Next: …", "Finish workout", Skip and a manual rest button. It hides while typing.
- **Resume clock.** Train shows "Resume workout · 4:07" while a live workout is open, and "Continue workout" when some work is already logged.
- **Date pickers** for the custom range and for comparing two body check-ins.
- **Separate units.** Weight (kg/lbs) and height and measurements (cm/in) are now set independently.

### Changed behaviour
- **The rest timer follows Auto-Start everywhere.** "Done" on the lock screen used to start it always; now it does so only when Auto-Start Rest Timer is on. Rest never starts after the last set of the workout.
- **Exercise cards:** tapping the card opens its sets, tapping the photo opens the form guide.
- **Body Check-In** saves nothing until a value is moved or switched on, so last time's numbers are no longer logged by accident.
- **Open sets follow today's weight.** After a set at 19.5 kg the next one is planned at 19.5 kg, not at last time's 12 kg. Eased (Hard) sets are never eased twice.
- **Partly done exercises count as partly done:** "2 of 3 sets" with a partial ring, and a workout can be finished with sets still open.
- **Perk rewards wait** until the workout is over and its recap is closed.

### Fixed
- **Body trend chart crash** when the change badge contained a percent sign.
- **Cycle pattern was biased.** Different lifts that share a PR group used one baseline, so every part of the cycle could read above her usual. Each lift is now compared only with itself, against its own trend (so steady progress isn't read as a cycle effect), and the parts of the cycle balance around her average.
- **Day label.** One extra exercise from another split no longer renames the day; the label moves only when the other split has more exercises logged.
- **Volume** is calculated from the sets actually done, in Progress, the recap and Wrapped.
- **"Save & Mark Complete"** ticks the open sets and keeps the ones already ticked. Undo brings back the previous sets.
- **Quick taps on a stepper** are no longer lost.
- **Units:** the form guide, recap, shared recap image and Sculpt Symmetry now follow the chosen units. The plate calculator is still in kg.
- **Calendar:** rest days count as covered, and period starts show as dots.
- **Dates** are readable everywhere instead of 2026-12-23.

### Improved
- **Train:** estimated time left, slimmer hero card, one row for Stretch, Rest and Water, a title that shrinks only when it must, no empty gap above the hero card, and "Loading your day" at start.
- **Live workout:** the photo shrinks once lifting starts, the next set scrolls into view, and the rest timer says "Set 3 of 4 · name".
- **Progress and Body:** shorter volume figures, no stubs for empty weeks, "Show all" for long history, vertical scrolling works over charts, unchanged values are neutral, and arm, thigh and neck gains are no longer red.
- **More:** grouped into Workout, Reminders, Library, App, Data and privacy, and About; duplicate check-in row removed.
- **Cycle settings:** logging comes first, the last three starts with "Show all", and a confirmation before removing one.
- **Look and accessibility:** readable text colours in dark and light, consistent card shapes, larger touch targets (mostly 48dp), and sheets that stay below the status bar.

### Under the hood
- No database schema change. Removed the Haze blur library.
- New app files: `SculptBottomBar`, `designsystem/icons`, `DateLabels`, `PastDatePickerDialog`, `VolumeLabel`. New colour helpers: `accent.text`, `asText()`, `readableOn()`.
- Domain: `isFullyLogged`, `volumeKg`, `resolveDayType`, `setsRepsLabel`, `nextUpLabel`, `toggleAllSets`, `estimatedMinutesLeft`, `BodyHealthMetricEvaluation.inUnit`; `SetTargetPlanner.targetFor` takes today's sets; `CyclePatternAnalyzer` uses a Theil–Sen trend per exercise and no longer takes `groupOf`.
- Tests: new `PartialSetsAndDayTypeTest` and `DayLabelRepositoryTest`; more cases for the cycle pattern, set targets and units; the app walkthrough test follows the new layout.
- Not checked on a phone yet: opening sets by tapping a card, the reward waiting for the recap, the lock-screen controls and Restore from Backup.
- Version is still 0.8.0 (versionCode 8).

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
