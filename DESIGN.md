# Design System — Editorial Athletic Studio

Generated using ECC skills: `frontend-design-direction`, `design-system`, `make-interfaces-feel-better`, and `motion-foundations`.

## 1. Design Direction & Anti-Slop Contract
- **Purpose:** Daily gym companion tailored for a dedicated Push / Pull / Legs + Perfect Peach (Hamstring & Glute A/B) + Mandatory Stretching & Rest-Day Cardio routine.
- **Audience & Context:** Regular female gym-goer using the app one-handed between sets on the gym floor (often under dim overhead lighting or weak gym Wi-Fi).
- **Tone:** Warm Editorial Athletics — energetic, colorful, confident, and tactile. Inspired by editorial athletic studios (Nike Training Club, Alo) rather than dark-purple generic SaaS templates.
- **Anti-Slop Rules:**
  - NO generic purple/blue gradients.
  - NO nested cards-inside-cards.
  - NO decorative glassmorphism blurs over busy content.
  - NO marketing hero banners on the first screen — launch straight into today's actionable workout.
  - All counters, timers, sets, reps, and streak numbers use `fontFeatureSettings = "tnum"` (tabular numerals) so digits never jitter horizontally.

## 2. Color System (Split-Coded Palette)

### Light Mode ("Warm Alabaster Studio")
| Token | Hex | Usage |
|---|---|---|
| `Canvas` | `#FAF7F4` | Primary screen background |
| `Surface` | `#FFFFFF` | Exercise rows, bottom sheets, elevated containers |
| `SurfaceMuted` | `#F3EDE7` | Inactive chips, subtle dividers, calendar empty cells |
| `InkPrimary` | `#1C1819` | Primary headings, exercise titles |
| `InkSecondary` | `#635B5E` | Target sets/reps, guidance metadata |
| `BorderSubtle` | `#E6DFD9` | 1dp crisp card/row borders |

### Dark Mode ("Espresso Gym Floor")
| Token | Hex | Usage |
|---|---|---|
| `CanvasDark` | `#131113` | Primary screen background |
| `SurfaceDark` | `#1E1A1E` | Exercise rows, bottom sheets |
| `SurfaceMutedDark` | `#2B252A` | Inactive chips, subtle dividers |
| `InkPrimaryDark` | `#F7F3F0` | Primary headings |
| `InkSecondaryDark` | `#B2A9AD` | Metadata, guidance |
| `BorderSubtleDark` | `#332C32` | 1dp crisp borders |

### Split Signature Accents (Dynamic Day Morphing)
| Workout Day Type | Primary Accent | Soft Tint (Light) | Soft Tint (Dark) | Semantic Meaning |
|---|---|---|---|---|
| **Pull Day** | `#168074` (Deep Emerald Teal) | `#E2F3F0` | `#132D2A` | Back, Rear Delts, Biceps |
| **Push Day** | `#D64550` (Vibrant Berry Rose) | `#FBE8EA` | `#33171B` | Shoulders, Chest, Triceps |
| **Legs Day** | `#7E4EAC` (Electric Iris) | `#F0E9F8` | `#261A34` | Full Lower Body |
| **Peach A / B** | `#E86F48` (Warm Terracotta Peach) | `#FDECE6` | `#351D16` | Hamstring & Glute Rotation |
| **Stretch / Cardio** | `#D99326` (Sunlit Amber) | `#FCF3DF` | `#332611` | Mandatory Mobility & Rest-Day HIIT/Cardio |
| **Priority / Must** | `#D64550` / `#C97A16` | `#FFF4E0` | `#332611` | Bold "MUST PERFORM" badge from PDF 1 |

## 3. Typography & Hierarchy
- **Display / Screen Titles:** `Plus Jakarta Sans` (or geometric Sans Bold) — 26sp / Bold, tight tracking (`-0.5sp`).
- **Section / Muscle Headers:** 18sp / SemiBold.
- **Exercise Title:** 16sp / SemiBold, max 2 lines with clean ellipsis.
- **Sets/Reps & Timers:** 14sp / Medium with `fontFeatureSettings = "tnum"`.
- **Guidance & Form Cues:** 14sp / Regular, 20sp line height.

## 4. Shape, Spacing & Tactile Craft
- **Spacing Scale:** `4dp`, `8dp`, `12dp`, `16dp`, `20dp`, `24dp`.
- **Concentric Corner Radii:**
  - Outer containers / sheets: `24dp`
  - Exercise rows / cards: `18dp`
  - Inner thumbnails (`72dp × 72dp`): `12dp` (`outer 18dp - 6dp padding` or clean `12dp` inset)
  - Filter pills / badges: `999dp` (full capsule) or `10dp`
- **Minimum Touch Targets:** `48dp × 48dp` on all checkboxes, day pills, and action buttons for one-handed gym usability.
- **Image Outlines:** `1dp` neutral alpha border (`Color.Black.copy(alpha = 0.08f)` in light mode, `Color.White.copy(alpha = 0.10f)` in dark mode) around exercise photos so light backgrounds never bleed into the surface.

## 5. Motion Tokens (`motion-foundations` adapted for Compose)
- **Day Theme Morph (`Pull ↔ Push ↔ Peach`):** `animateColorAsState(tween(280, FastOutSlowInEasing))`
- **Tab / Pill Spring:** `spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)`
- **Tactile Check-Off:** Press scale `0.97f` (`tween(110ms)`) + `HapticFeedbackType.LongPress` + smooth check icon crossfade.
- **Start ↔ Finish Photo Toggle:** `Crossfade(tween(220ms))` inside the Exercise Guide sheet.
- **Reduced Motion:** Respect `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` by clamping transitions to instant/opacity fades.
