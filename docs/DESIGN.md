# Color Maker: Design Document

Status: draft v1 · 2026-12-02

## 1. Overview

Color Maker is a free, open-source (MIT) Android app for painters. The user picks a **target colour**, from a colour wheel or from a photo, and the app tells them **which of their own paints to mix, and in what proportions**, to get that colour. Recipes can be edited interactively: the user sees what an edited mix produces, or lets the app re-balance the other paints to keep hitting the target.

### Goals

- Accurate, physically based paint-mixing predictions (subtractive, pigment-like), not RGB averaging.
- Works with the paints the user really owns, captured with the phone camera.
- Practical output: simple ratios a painter can measure, plus quantities for large batches.
- Honest about uncertainty: always show how close a recipe gets and when a target is out of reach.
- Fully offline. No accounts, no tracking, no ads.

### Non-goals (for now)

- Matching commercial wall-paint brand catalogues (their data is usually not freely redistributable).
- Digital/additive colour mixing (light, screens).
- iOS or desktop versions.

## 2. Users and media

Users are artists: easel painters and mural / wall painters.

**Medium** (binder) is chosen per palette:

| Medium | Notes |
|---|---|
| Acrylic | Dries noticeably darker than when wet |
| Oil | Small shift on drying; slow drying, so mixing on the palette is easy |
| Egg tempera | Dries lighter and more matte; mixes are usually built in thin layers |

Paints of different media are never combined in one recipe.

**Scale** is chosen per recipe and only affects how amounts are presented:

| Scale | Units | Typical use |
|---|---|---|
| Easel | parts, drops, grams | small batches on a palette |
| Wall | ml / litres for a chosen total volume | murals, large surfaces |

## 3. Core concepts

| Concept | Meaning |
|---|---|
| **Paint** | One real paint the user owns: name, medium, optional pigment code (e.g. PB29), colour samples, derived optical data |
| **Palette** | A named set of paints of one medium (e.g. "My oils", "Mural acrylics") |
| **Target** | The colour the user wants to reach, plus where it came from (wheel or photo) |
| **Recipe** | A list of (paint, amount) pairs, its predicted colour and its distance to the target |
| **ΔE** | Perceptual colour difference (CIEDE2000). Used for every "how close" figure |

ΔE is shown to users through plain-language tiers:

| ΔE | Label |
|---|---|
| < 1 | Indistinguishable |
| 1 – 2 | Very close |
| 2 – 5 | Close, visible side by side |
| 5 – 10 | Noticeably different |
| > 10 | Different colour |

## 4. Features

### 4.1 Picking a target colour

**Colour wheel**
- HSV wheel with a separate brightness slider.
- Hex and RGB input fields.
- Recently used colours.

**Photo**
- Take a picture in-app (CameraX) or pick one from the gallery.
- Sample mode selector:
  - **Average area:** adjustable radius; uses the **median** of the area so glossy highlights, dust and canvas texture are ignored.
  - **Exact pixel:** pinch-zoom plus a magnifier loupe shown above the finger, with a crosshair and visible pixel grid.
- Lighting handling (see section 7):
  - In-app capture locks auto-exposure and auto-white-balance.
  - Optional white reference: the user taps a white area (ideally a swatch of their white paint) and the image is normalised to it.

### 4.2 Palettes and paints

- Starter palettes with generic pigments per medium (e.g. Titanium White, Ivory Black, Ultramarine Blue, Phthalo Blue, Cadmium Yellow, Cadmium Red, Alizarin Crimson, Yellow Ochre, Burnt Sienna, Burnt Umber). These are marked **approximate**, since real brands differ.
- Users create their own palettes and add paints:
  1. Name, medium, optional pigment code.
  2. **Masstone sample:** photograph a thick, opaque swatch of the paint straight from the tube.
  3. **Tint sample (recommended):** photograph a mix of the paint with the palette's white at a fixed ratio. The default is 1 part paint to 10 parts white, and the ratio is editable.
  4. A white reference in each capture is strongly recommended; the app guides the user to include it.
- Accuracy badge per paint: **Basic** (masstone only) or **Calibrated** (masstone + tint).
- Each palette has one designated **white**. Calibration depends on it.
- A paint can also be entered manually by hex value (Basic accuracy).
- Starter palettes are read-only. Any palette, starter ones included, can be copied into an editable palette of your own.
- A palette needs its white and at least one other paint before it can be used for matching. Your own usable palettes are offered first.
- A tint sample that the model can't fit (for example, a tint photographed in different light) is reported as **Tint sample didn't fit** and the paint falls back to Basic.

### 4.3 Finding recipes

Inputs: target, palette, **maximum number of paints N** (1–5, default 3), scale.

Output: ranked recipes, grouped by paint count. Each recipe shows:
- Target and predicted colour side by side (split swatch).
- Paints with amounts as **rounded practical ratios** in whole parts (e.g. 2 : 6 : 1), plus the exact ratio on demand.
- ΔE and its tier label, for both the rounded and the exact recipe.
- "Closest achievable" banner when even the best recipe has ΔE > 5, with a hint about what kind of paint is missing (e.g. "your palette has no vivid violet").

A **Best match** card at the top picks the recipe that balances closeness and simplicity. Recipes that make a clearly different colour (ΔE ≥ 10) are hidden when better ones exist.

Ranking prefers **fewer paints** when the accuracy difference is small: fewer pigments means cleaner, less muddy mixes and an easier mix.

### 4.4 Editing a recipe

One recipe screen with a single toggle:

```
Target ■ | Mix ■     ΔE 1.4 · Very close
[✓] Keep target colour
──────────────────────────────────────────────
🔒 Cadmium Red        ████░░░░░░   2 parts
   Titanium White     ██████░░░░   3 parts
   Burnt Umber        █░░░░░░░░░   ½ part
[+ Add paint]   [⇄ Swap]   [Exact / Rounded]
```

- **Keep target colour: off (free play).** Any change (amount, adding/removing or swapping a paint) immediately updates the predicted colour and its ΔE to the target.
- **Keep target colour: on (re-balance).** When the user changes one paint's amount, that paint is locked automatically and the remaining unlocked paints are re-optimised to hit the target again. Paints can be locked/unlocked manually with 🔒. Swapping a paint re-optimises the unlocked amounts.
- If all paints are locked, the toggle behaves like free play and says so.
- Amounts change with − / + (half parts below 5 parts, whole parts above), or by tapping the amount and typing it.
- Re-balancing produces fractional parts; **Round to whole parts** rewrites the recipe in measurable whole parts.
- Undo/redo for every edit, including lock changes and the toggle itself.

### 4.5 Amounts and quantities

- Easel scale: parts (default), with optional conversion to drops or grams (0.1 g steps below 100 g, then 1 g).
- Wall scale: the user enters the total volume needed (e.g. 2.5 l); the app gives ml per paint in 5 / 10 / 50 ml steps depending on the total.
- Amounts always add up exactly to the total (largest-remainder rounding). A paint whose share is below one step is shown as "a touch", with advice to mix a bigger batch.
- The chosen scale and totals are remembered between recipes.
- Mixing tips shown with recipes: start with the paint that has the largest share; and, for any paint where adding 1 % of the mix more moves the colour by over ΔE00 1, "add it last, a little at a time". Strength is judged within the recipe rather than per paint, because a Basic paint's real strength is unknown until it has a tint sample.
- Medium note: e.g. "Acrylic dries darker. Let a test dab dry before mixing a large batch."

### 4.6 Saving

- Saved recipes with their name, note, target, predicted mix and palette. Paint names and colours are copied into the recipe, so it stays readable after its palette changes; it can be reopened in the editor while the palette still has all its paints, and saving it again updates it.
- Saved palettes and paints.
- Share a recipe as text: target (hex and colour name), palette, parts, batch amounts if chosen, predicted match. An image card is a later option.

### 4.7 Accessibility and first run

- Swatches are described in plain words ("dark muted green, #3A4A38") from CIELAB lightness, chroma and hue; the names are also shown next to hex values, which helps colour-blind artists.
- The colour wheel has a spoken state and screen-reader actions (turn hue, change saturation); the hex field is a full alternative.
- Every per-paint control names its paint ("Lock amount of Cadmium Red").
- Layouts are checked at 1.5× font scale.
- A four-page introduction on first launch, reachable again from "How it works".

## 5. Screens and navigation

```
Home
 ├─ New match ─► Target picker (Wheel | Photo)
 │                 └─► Match setup (palette, max paints, scale)
 │                       └─► Results ─► Recipe editor
 ├─ Palettes ─► Palette editor ─► Add / edit paint (capture masstone, tint)
 ├─ Saved recipes ─► Recipe editor
 └─ Settings (default medium, units, ΔE display, about/licences)
```

Single activity, Jetpack Compose, Material 3, Navigation Compose. Light and dark themes. Swatches are always drawn on a neutral grey surround, so the surrounding UI colour doesn't bias perception.

## 6. Colour engine

A pure Kotlin module with no Android dependencies, fully unit-tested. It is the heart of the app.

### 6.1 Colour spaces

- sRGB ⇄ linear RGB ⇄ CIE XYZ (D65) ⇄ CIELAB.
- CIE76 (plain Lab distance) where a fast, approximate distance is enough.
- CIEDE2000 for all user-facing ΔE values and final ranking.

### 6.2 Spectral representation

Pigments mix per wavelength, not per RGB channel, so paints are modelled spectrally:

- Reflectance sampled at 10 nm steps from 380 to 730 nm (36 bands).
- **RGB → reflectance upsampling:** Scott Burns' LHTSS method finds the smoothest reflectance curve, bounded to (0, 1), with exactly the sampled colour. It is computed once per paint.
- **Reflectance → colour:** integrate against the CIE 1931 2° observer and a D65-like illuminant to get XYZ. To keep the project free of unlicensed data tables, both are analytic: the Wyman–Sloan–Shirley (2013) fit of the colour matching functions, and a 6504 K black body adapted to the exact D65 white point with the Bradford transform.

Limitation: a camera captures three values, not a full spectrum, so two different pigments that look identical in RGB will get the same curve (metamerism). The tint calibration reduces this problem but cannot remove it.

### 6.3 Mixing model: two-constant Kubelka–Munk

Each paint has an absorption curve K(λ) and a scattering curve S(λ). For a mix with volume fractions cᵢ:

```
K_mix(λ) = Σ cᵢ·Kᵢ(λ)
S_mix(λ) = Σ cᵢ·Sᵢ(λ)
q = K_mix / S_mix
R(λ) = 1 + q − √(q² + 2q)
```

A Saunderson correction accounts for light reflected at the paint surface, so predicted colours aren't too saturated or too dark. Its coefficients are a per-medium setting (gloss oil differs from matte tempera).

### 6.4 Deriving K and S from photos

All values are per wavelength. From reflectance R, the ratio is `q(R) = (1 − R)² / (2R)`.

- **White paint** (palette reference): S_w = 1 by definition, K_w = q(R_white).
- **Basic paint** (masstone only): K_p / S_p = q(R_masstone). S_p is estimated as √(Y_paint / Y_white), a constant across wavelengths: dark pigments scatter much less light than white. Assuming S_p = 1 makes dark paints far too strong; S_p ∝ Y makes them too weak. This gives reasonable predictions, but real tinting strength needs a tint sample.
- **Calibrated paint** (masstone + tint at paint fraction c):

  ```
  q_m = q(R_masstone),  q_t = q(R_tint)
  S_p = (1 − c)·(K_w − q_t·S_w) / (c·(q_t − q_m))
  K_p = q_m·S_p
  ```

  The result is smoothed and clamped to stay physically valid. If the data is inconsistent (e.g. a bad photo), the paint falls back to Basic and the user is told why.

### 6.5 Solver

**Search** (find recipes from scratch):
1. Enumerate paint combinations of size 1..N from the palette.
2. Prune with a cheap coarse pass: evaluate each combination at a few starting ratios and keep the most promising combinations.
3. Refine the survivors with Nelder–Mead on the ratio simplex (softmax parameterisation keeps ratios positive and summing to 1), minimising CIEDE2000.
4. Drop recipes where a paint's share falls below a threshold (that paint isn't really needed), de-duplicate, and rank by ΔE with a penalty per extra paint.

Pairs are searched exhaustively. Larger combinations are built by beam search: the best combinations of one size are each extended by every other paint, and the most promising are refined.

The search runs on a background dispatcher and streams results, so the best recipes appear quickly and the list improves as the search continues.

**Re-balance** (keep-target editing): the same refinement, but only over unlocked paints, with locked paints' amounts fixed in parts. Since a mix depends only on proportions, unlocked amounts are free non-negative values. This is a small problem (≤ 4 variables) and runs within a frame.

**Rounding:** search whole-part recipes near the exact solution (total up to 100 parts, because strong paints can need 1 part in 60) and pick the smallest total whose ΔE is at most 0.5 worse than the exact recipe; if none qualifies, the closest one. Both ΔE values are reported.

Performance target: full search for a 30-paint palette with N = 4 in under 1 s on a mid-range phone. Measured on a desktop JVM: about 50 ms.

## 7. Camera and lighting pipeline

1. **Capture:** CameraX with AE and AWB locked once the user starts a capture session (via Camera2 interop). Gallery images are used as-is.
2. **Decode:** sRGB → linear RGB. Images with an embedded colour profile are converted to sRGB first.
3. **Sample:** median of the area or exact pixel, in linear RGB.
4. **Normalise (optional):** if a white reference is marked, apply a von Kries adaptation in Bradford cone space that maps the photographed white to one fixed standard white (sRGB 0.95 grey). This removes the light's tint and the exposure together, and every photo corrected against the same white paint agrees. Bradford was chosen over per-channel RGB gains after simulating paints spectrally under black-body light: at 4000 K it leaves an average ΔE00 of 1.6 against 2.3, from 10.6 uncorrected. An overexposed (clipped) or too-dark white is flagged.
5. Result: a colour comparable across photos taken under different lighting.

Recommended workflow shown to users, in order of reliability:
1. Target and paint swatches in the same photo.
2. A white reference (the palette's white paint) in every photo.
3. Separate photos with no reference (works, but the app warns about accuracy).

Stretch goals: RAW (DNG) capture on supported phones; colour-checker card support.

## 8. Architecture

### Modules

| Module | Contents | Depends on |
|---|---|---|
| `:engine` | Colour spaces, spectral data, Kubelka–Munk, calibration, solver, rounding | nothing (pure Kotlin/JVM) |
| `:app` | Compose UI, ViewModels, CameraX, Room persistence, image sampling | `:engine` |

More modules are added only if `:app` grows enough to need them.

### Stack

- Kotlin, Gradle with Kotlin DSL and a version catalog.
- Jetpack Compose, Material 3, Navigation Compose.
- ViewModel with immutable UI state in `StateFlow`; unidirectional data flow.
- Coroutines for solver and image work.
- CameraX for capture; Photo Picker for the gallery.
- Room for palettes, paints, recipes. Starter palettes live in code with negative ids, so they never clash with stored ones.
- Manual dependency injection through a small app container. No DI framework, to keep the code easy to follow.
- minSdk 28 (Android 9, for `ImageDecoder`: correct photo rotation and colour-profile conversion), target the latest stable SDK.

### Code style

- Readable, small, well-named functions and types; comments only where the code can't explain itself (e.g. the physics formulas).
- The engine API uses domain types (`Reflectance`, `Paint`, `Recipe`), not raw arrays, at its boundary.

### Data model (persistence)

```
Palette(id, name, medium, whitePaintId)
Paint(id, paletteId, name, pigmentCode?, masstoneRgb, tintRgb?, tintRatio?, source: Starter|Photo|Manual)
Recipe(id, name, note, targetRgb, mixRgb, paletteId, paletteName, medium, deltaE, createdAt)
RecipeItem(recipeId, position, paintId, paintName, paintRgb, parts)
```

Optical data (K, S curves) is derived from samples and cached, not stored as the source of truth. This way, engine improvements apply to existing paints automatically.

## 9. Testing and validation

- **Engine unit tests:**
  - Colour conversions against published reference values.
  - CIEDE2000 against the Sharma et al. test dataset.
  - Kubelka–Munk properties: a paint mixed with itself is unchanged; adding white raises lightness; mixing is order-independent.
  - Calibration round trip: a synthetic paint → simulated masstone and tint → recovered K/S → predictions match.
  - Solver: mix a known recipe, solve for its colour, expect the same recipe (or an equally close one).
- **Editor tests** for the editing rules (locks, re-balance, steps, swap, undo/redo), kept in a plain `RecipeEditor` class so they run without Android.
- **Real-world validation:** a set of physical swatches (known recipes, photographed) per medium, used to tune the Saunderson coefficients and track prediction error across releases.

## 10. Milestones

| # | Milestone | Content |
|---|---|---|
| M0 | Skeleton | Gradle project, `:engine` and `:app` modules, CI build and tests, licence, README |
| M1 | Engine | Colour spaces, ΔE, spectral upsampling, Kubelka–Munk, calibration, solver, rounding, with tests |
| M2 | MVP | Colour wheel, starter palettes, match setup, results, read-only recipe view |
| M3 | Editing | Free play / keep-target toggle, locks, swap, add/remove, undo, exact vs rounded |
| M4 | Photo targets | Camera and gallery, area/pixel sampling, loupe, AE/AWB lock |
| M5 | Own palettes | Palette editor, paint capture (masstone + tint), accuracy badges |
| M6 | Lighting & scale | White reference normalisation, easel/wall scale, quantity calculator, medium notes |
| M7 | Polish | Saved recipes, sharing, mixing tips, accessibility, onboarding |
| Stretch | | RAW capture, colour-checker support, pigment-code library, localisation |

## 11. Risks and open questions

| Risk | Mitigation |
|---|---|
| Phone cameras and processing distort colours | AE/AWB lock, white reference, same-photo workflow, RAW later |
| Phone screens are not calibrated | Emphasise the recipe and ΔE over the swatch; test-mix advice |
| RGB-only data can't capture full pigment spectra (metamerism) | Tint calibration; state the limitation; pigment-code library later |
| Starter palette data is approximate | Mark as approximate; encourage calibrated own paints; validate with real swatches |
| Solver too slow for large palettes | Coarse OKLab pruning, streaming results, cap on palette size per search |
| Wet/dry colour shift | Medium notes now; optional per-medium dry-shift correction later |

Open questions:
- Source of starter pigment data that is compatible with MIT. Default plan: our own measured swatches.
- Default tint ratio for calibration (1:10 suits strong pigments; weak earths may need 1:4). Possibly suggest it per paint.
