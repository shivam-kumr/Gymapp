# Sculpt & Peach — experience flow (v0.7.0)

The app is used two ways, equally: **during a workout** (one hand, between sets, sweaty, glancing) and **looking back** (on the sofa, curious, wanting proof of progress). v0.7.0 is designed as one loop rather than a set of features:

```
 Plan  ──►  Do  ──►  Celebrate  ──►  Reflect  ──►  Learn
 Train      Live       PR moment      Progress      Guide / Library
 tab        workout    + scratch      (muscle map,   (demo loop,
                       card + recap   charts)        form notes)
   ▲                                                     │
   └─────────────────────────────────────────────────────┘
```

## 1. Plan — Train tab
- The day's split, exercises and streak live here, as before.
- One primary action in the hero card: **Start workout** → **Resume workout · 3/6** → **Review workout**. The label always tells her where she is.
- Rest days and stretch days don't show the button.

## 2. Do — Live workout (new full-screen route)
- Opened from Train; slides up, keeps the screen awake, minimises back to Train without losing anything (same `TrainViewModel`, same database rows).
- One exercise per page (swipe between them), segmented progress bar at the top (tap a segment to jump), session clock.
- Each exercise shows the **looping form demo** (start ↔ finish photos cross-fading), "Last time" numbers, and big set rows with **ghost values from last session**.
- **Swipe a set right to complete it**, or tap the 48 dp check. Haptic tick on every completion.
- The **rest timer dock** is the same component Train uses, so timing looks and behaves identically on both screens.
- Finish → workout recap (existing), then back to Train.

## 3. Celebrate
- **New personal record** (heaviest weight or best estimated 1RM vs. all earlier days for that lift family): confetti from two cannons, a soft chime only if the ringer is on, a drop-in card ("New PR · Hip thrust · 80 kg × 8"), confirm haptic. Skipped entirely under reduced motion.
- **Scratch card** reveals use the same confetti and haptic, so every reward feels like the same app.
- Records need history: the first time she logs a lift is never a "PR".

## 4. Reflect — Progress tab
- **Muscles this week**: an original front/back anatomical figure (self-drawn for this app, no third-party art). Each muscle is shaded by working sets this week (0 → 12+). Tap a muscle for sets, the 10–20 sets/week guide, and which exercises hit it.
- **Strength charts**: smooth curves, drag to scrub with haptic ticks, estimated 1RM as a dashed line, gold dots on PR sessions, all in her chosen kg/lbs.
- Empty states explain what will appear and how to get it, instead of a blank card.

## 5. Learn — Guide sheet and Library
- The exercise guide opens on the looping demo by default ("Side by side" toggle for the still frames).
- Library search with no results offers to clear the search.

## First open
- A three-page welcome (split days → logging sets → muscle map) ending with a kg/lbs choice. Existing users with any logged history never see it.

## Shared building blocks (one look everywhere)
| Component | Used by |
|---|---|
| `ExerciseDemoLoop` | Live workout, guide sheet |
| `RestTimerDock` | Train, Live workout |
| `CelebrationBurst` | PR celebration, scratch card |
| `SmoothTrendChart` | Strength history (Progress) |
| `MuscleAnatomyMap` | Progress, welcome page 3 |
| `SculptEmptyState` | Progress, Library, Live workout |
| `SculptHaptics` | Every check-off, PRs, rewards |

## Rules kept
- Room schema and migrations unchanged; no data is rewritten.
- Editorial Athletic Studio palette and Plus Jakarta Sans throughout.
- Reduced-motion setting is respected by the demo loop, reveal animations and confetti.
