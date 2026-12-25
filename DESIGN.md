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
Pick the role, not a size: `SculptText` in `designsystem/theme/Type.kt`. Everything is Plus Jakarta Sans except `ScreenTitle`, which is Sora (the dishé brand face) so the brand carries through the app. Keep exercise names, numbers, buttons, sheet titles and body text in Plus Jakarta Sans: Sora is wider and its digits are harder to scan mid-set.

| Role | Size | For |
|---|---|---|
| `ScreenTitle` | 26 ExtraBold | The name of a screen, in a header at least 48dp tall |
| `SheetTitle` | 20 Bold | The first line of a bottom sheet |
| `SectionTitle` | 18 Bold | A heading above a group of cards |
| `CardTitle` | 16 Bold | The heading inside a card, without an icon |
| `SettingLabel` | 15 Medium | A settings row |
| `RowTitle` | 14 Bold | A name in a list |

- **Labels are in sentence case** ("Weekly volume"), joined with " · ". Split names ("Legs & Peach") and exercise names keep their capitals. No all-caps labels.
- **Numbers** use `fontFeatureSettings = "tnum"`.
- **Helper text** is one short line. If a chip or number already says it, leave it out.

## 4. Shape, Spacing & Tactile Craft
- **Spacing Scale:** `4dp`, `8dp`, `12dp`, `16dp`, `20dp`, `24dp`. Screens: 16dp sides, 8dp above the header, 16dp between cards. Train stays tighter (8dp) on purpose.
- **Cards:** `LiquidGlassSurface`, 20dp corners, 16dp padding, neutral border. Sheets 28dp, things inside a card 12dp, chips and buttons full pills.
- **Chips:** always `SculptChip` (selected = soft accent fill + accent outline). A row of filters scrolls, it doesn't wrap.
- **Small action beside a title:** always `SculptActionPill`.
- **Buttons:** accent fill for the main action (52dp in sheets), soft accent for secondary ones.
- **Day cells:** rounded squares; split colour = trained, light lavender = rest, blue = freeze.
- **Status colours:** `SuccessGreen`, `GoldAccent`, `AlertRed`; `InfoBlue` for water, freezes and averages.
- **Minimum Touch Targets:** `48dp × 48dp` on all checkboxes, day pills, and action buttons for one-handed gym usability.
- **Image Outlines:** `1dp` neutral alpha border (`Color.Black.copy(alpha = 0.08f)` in light mode, `Color.White.copy(alpha = 0.10f)` in dark mode) around exercise photos so light backgrounds never bleed into the surface.

### Perks are the exception
The scratch card, the cards on the Perks tab and the fun comparison after a workout are meant to feel cute and girlie, so they have their own look and stay light in dark mode: gingham, a scalloped card, the peach with a bow, Mochiy Pop One headings and Gaegu love notes. Every card sits on its own pastel. Drawings and the seven looks (`PerkLook`, shuffled at each app start, never the same for neighbours on the path) are in `designsystem/components/PerkArt.kt`, shared with the picture she sends. Don't use these fonts or colours elsewhere.

### The dishé brand is the other exception
The app is called **dishé** (ದಿಶೆ, "direction"). The brand lives in `designsystem/brand/DisheBrand.kt` and is used for the launcher icon, the Android 12+ splash icon, the first page of the welcome (`DisheWelcomePage`) and the "about you" setup after it (`ProfileSetupFlow`, same carbon look), the About page (`DisheAboutPage`) and screen titles (Sora only): carbon `#15171B`, coral `#FF6B57`, sand `#F2E6D8`, ember `#D2412E` (Kannada on light), stone `#B9B3AB`; "dishé" in Sora 800 with the é in coral (`DisheBrand.wordmark()`), ದಿಶೆ in Baloo Tamma 2 Bold (both bundled, so Kannada renders offline). The mark is the "growing plates": start ring → sand plate → coral goal plate along a dotted path, and the same mark is the icon (`res/drawable/ic_launcher_foreground.xml`) and the logo (`DisheMark`). Keep the two in step. The rest of the app keeps the studio look above.

## 5. Motion Tokens (`motion-foundations` adapted for Compose)
- **Day Theme Morph (`Pull ↔ Push ↔ Peach`):** `animateColorAsState(tween(280, FastOutSlowInEasing))`
- **Tab / Pill Spring:** `spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)`
- **Tactile Check-Off:** Press scale `0.97f` (`tween(110ms)`) + `HapticFeedbackType.LongPress` + smooth check icon crossfade.
- **Start ↔ Finish Photo Toggle:** `Crossfade(tween(220ms))` inside the Exercise Guide sheet.
- **Reduced Motion:** Respect `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` by clamping transitions to instant/opacity fades.
