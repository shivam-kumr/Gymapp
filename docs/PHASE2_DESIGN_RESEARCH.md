# Phase 2 UI/UX Research & v0.2.0 Liquid Glass Blueprint

Sources synthesized: `design-inspiration-mcp` (`browse_mobbin`, `browse_dribbble`, `get_color_palettes`, `get_design_brief`, `get_premium_taste`, `get_micro_copy`), `/liquid-glass-design`, `frontend-design-direction`, `make-interfaces-feel-better`, and industry patterns from **Alive**, **Ladder**, **Sweat**, **Hevy**, and **Apple Fitness**.

## 1. Key Findings Applied to v0.2.0
1. **Depth & Liquid Glass (`liquid-glass-design` + Haze `1.6.10`):**
   - Plain flat backgrounds make translucent surfaces invisible. v0.2.0 introduces a **Dynamic Ambient Aura Mesh** behind scrollable content that shifts color smoothly per active split (`Pull` Teal/Mint, `Push` Berry/Coral, `Legs & Peach` Apricot/Terracotta, `Cardio` Sunlit Amber).
   - **Floating Liquid Glass Bottom Dock & Rest Pill:** Real hardware-accelerated `hazeEffect` backdrop blur (`HazeMaterials.thin()`) + 1dp top-lit specular border (`White.copy(0.45f) -> White.copy(0.10f)`) + diffused shadow, hovering cleanly above scrolling cards.
2. **Hero Progress Ring & Streak Loop (`Apple Fitness` + `Duolingo` + `Ladder`):**
   - Top hero glass card features an animated circular completion ring, tabular numeral counters, active streak flame pill, and mandatory warm-up/cooldown quick pill.
3. **Gym-Floor Ergonomics (`Hevy` + `Alive`):**
   - **Previous-Session Ghost Targets (`Last: 20 kg × 12`):** Displayed directly on exercise cards and pre-suggested in the logger sheet so progressive overload requires zero memory.
   - **Rest Timer Controls:** Floating glass countdown pill with `-15s`, `+30s`, and `Stop` controls.
4. **3-Tab Unified Split Architecture:**
   - Top-level training tabs unified to **3 Primary Splits**: **Pull**, **Push**, and **Legs & Peach** (plus a compact **Rest/Cardio** pill).
   - **Legs & Peach** unifies Standard Legs, **Peach Week A**, and **Peach Week B** under a clean segmented selector inside the tab (auto-selecting Week A or Week B by ISO week while letting her switch anytime).
   - Shared biomechanical movements (e.g., *Back / Hamstring Hyperextensions*, *Seated Hamstring Curls*, *Glute Bridges*, *Abductors*) share a canonical `prGroupId` so Personal Bests and "Last Time" hints stay unified across Pull and Legs & Peach.
