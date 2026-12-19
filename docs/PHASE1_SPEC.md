# Phase 1 Specification — Custom Gym & Peach Companion (Android)

Built strictly with ECC skills: `android-clean-architecture`, `compose-multiplatform-patterns`, `frontend-design-direction`, `design-system`, `make-interfaces-feel-better`, `motion-foundations`, `kotlin-patterns`, `kotlin-coroutines-flows`, `kotlin-testing`.

## 1. Routine Structure (100% Faithful to User PDFs)

### Split Modes (Day Types)
1. **PULL DAY (Day 1)** — Deep Emerald Teal (`#168074`)
   - **Must Perform (Bold in PDF 1):** Lat Pulldown (shoulder width), V grip Pulldown, Seated rowing, Bicep dumbbell curl & Hammer curl (Alternative), Back Extensions.
   - **Accessories:** Single arm dumbbell rowing, Reverse Pec deck (Shoulder fly).
   - **Mandatory Add-ons (PDF 3):** Pre-workout *Scapula Strengthening* + Post-workout *Back Stretching*.
2. **PUSH DAY (Day 2)** — Vibrant Berry Rose (`#D64550`)
   - **Must Perform (Bold in PDF 1):** Shoulder dumbbell press, Incline dumbbell/barbell press (or Flat), Dumbbell side raises, Single arm dumbbell triceps overhead extensions.
   - **Accessories:** Pec dec Butterfly, Triceps pushdown (straight rod).
   - **Mandatory Add-ons (PDF 3):** Pre-workout *Scapula Strengthening* + Post-workout *Shoulder/Back Cooldown*.
3. **LEGS DAY (Day 3)** — Electric Iris (`#7E4EAC`)
   - **Must Perform (Bold in PDF 1):** Hamstring Curls, Leg Press, Leg Extensions, Glute bridges/Glute circuit, Abductors and Adductors.
   - **Accessories:** Bodyweight squats, Calf raises.
   - **Mandatory Add-ons (PDF 3):** Pre-workout *Hip Mobility Routine*.
4. **PEACH PROGRAM — WORKOUT A (Week 1 Rotation)** — Warm Terracotta Peach (`#E86F48`)
   - Tempo Seated Leg Curls (`X-2-3-1`), Deficit Romanian Deadlifts (Pyramid + Rep Out), Hamstring Hyperextensions S/S Abductors (Super Set), Split Stance Romanian Deadlift, Barbell Glute Bridges.
   - **Mandatory Add-ons (PDF 3):** *Hip Mobility Routine*.
5. **PEACH PROGRAM — WORKOUT B (Week 2 Rotation)** — Warm Terracotta Peach (`#E86F48`)
   - Prone Leg Curls (Rest Pause Set), Paused Stiff Legged Dumbbell Deadlifts (Pyramid + Rep Out), V-Squat Machine Good Mornings, Standing Single Leg Leg Curls, Abductors (Last Set Double Drop Set), Reverse Lunges.
   - **Mandatory Add-ons (PDF 3):** *Hip Mobility Routine*.
6. **REST DAY CARDIO & MOBILITY** — Sunlit Amber (`#D99326`)
   - Incline Walking (30 mins), Elliptical (15 mins) / Stairmaster (15 mins), Bodyweight HIIT (30–45 mins total), plus Full Stretching Guide (*Scapula Strengthening*, *Back Stretching*, *Hip Mobility*).

## 2. Clean Architecture Package Layout (`com.sculptflow.app`)
Following `android-clean-architecture`:
- `domain/` (Pure Kotlin — zero Android dependencies)
  - `model/`: `WorkoutDayType`, `MuscleGroup`, `SetMethodology`, `Exercise`, `WorkoutSession`, `ExerciseLogEntry`, `AttendanceStats`, `TrainingTerm`
  - `repository/`: `ExerciseRepository`, `WorkoutLogRepository`
  - `usecase/`: `GetExercisesByDayAndMuscleUseCase`, `SuggestTodayWorkoutUseCase`, `ToggleExerciseCompletionUseCase`, `UpdateExerciseMetricsUseCase`, `ObserveDailySessionUseCase`, `ObserveAttendanceStatsUseCase`, `ObservePersonalBestsUseCase`
- `data/`
  - `catalog/`: `RoutineCatalogSeed` (40+ exercises with exact sets/reps, priority flags, rest period ranges, form cues, bundled `0.jpg`/`1.jpg` asset paths, and verified YouTube URLs) + `TrainingTermsCatalog`
  - `local/`: Room `GymDatabase`, `WorkoutSessionEntity`, `ExerciseLogEntity`, `WorkoutDao`
  - `mapper/`: Entity <-> Domain mappers
  - `repository/`: `ExerciseRepositoryImpl`, `WorkoutLogRepositoryImpl`
- `designsystem/`
  - `theme/`: `Color.kt`, `Type.kt`, `Shape.kt`, `Motion.kt`, `SculptTheme.kt`
  - `components/`: `DayTypePill`, `MuscleFilterChip`, `RestTimerPill`, `ConcentricExerciseRow`, `MethodologyBadge`
- `presentation/`
  - `navigation/`: Type-safe `@Serializable` routes (`TrainRoute`, `CalendarRoute`, `LibraryRoute`)
  - `train/`: `TrainViewModel` + `TrainScreen` + `ExerciseGuideSheet` + `StretchChecklistSheet`
  - `calendar/`: `CalendarViewModel` + `CalendarScreen` (Monthly color-coded dot grid, total gym days attended, streak, day inspection & backdate editing)
  - `library/`: `LibraryViewModel` + `LibraryScreen` (Full Push/Pull/Legs/Peach browser, Training Terms & Rest Periods reference, Personal Bests)
- `di/`: Hilt modules (`DatabaseModule`, `RepositoryModule`, `UseCaseModule`)

## 3. Verification & Media Strategy
- **Exercise Images:** Verified `free-exercise-db` start (`0.jpg`) & finish (`1.jpg`) photos bundled locally in `app/src/main/assets/exercises/` so 100% of form images load offline with zero broken links.
- **YouTube Links:** Every exercise mapped to a verified, oEmbed-checked `https://www.youtube.com/watch?v=...` form tutorial.
- **Tests:** JUnit5 + MockK + Turbine + Kotlin Coroutines Test covering all UseCases (`SuggestTodayWorkoutUseCase`, `ObserveAttendanceStatsUseCase`, `ToggleExerciseCompletionUseCase`, etc.) plus Room/Repository mapping tests.
