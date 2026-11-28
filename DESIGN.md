# MOCHI — Visual & Interaction Direction

**Product:** MOCHI Android control panel for configuring a Liquid Glass navigation treatment in other apps.  
**Primary user:** one owner configuring the app from an Android phone.  
**Primary job:** tune the Instagram glass surface and understand honestly whether those settings are merely saved or already connected to the target app.

## Independent visual identity

MOCHI is a precision instrument for optical surfaces, not a conventional Android settings list. Its signature is a restrained cyan optical trace against a deep blue-black field, with broad, quiet control panels and a live glass sample.

### Color tokens

| Token | Hex | Use |
|---|---|---|
| Deep Current | #07131D | Main canvas |
| Night Glass | #102330 | Primary panels |
| Raised Slate | #183747 | Selected and raised surfaces |
| Structural Line | #294858 | Borders and separators |
| Ion Cyan | #79E3E8 | Primary focus and active values |
| Deep Cyan | #347F91 | Progress and selected backgrounds |
| Mist | #F1F8FA | Primary text |
| Steel Mist | #9CB4C0 | Secondary text |
| Muted Steel | #718C9A | Quiet metadata |
| Warm Signal | #FFC36D | Pending and caution status |

Accent is reserved for active controls, selected states, and values. It is not used as a general decorative fill. Text contrast takes priority over glass translucency.

### Shape and spacing rules

- Large grouped panels: 24 dp corners.
- App rows and preview surfaces: 18–20 dp corners.
- Compact controls: 12–14 dp corners.
- Circular status and color indicators use true circles.
- Screen horizontal inset: 18 dp on narrow phones.
- Panel internal inset: 18 dp.
- Major section gap: 18 dp.
- Control group gap: 16 dp.
- Labels and values align on a shared row; supporting text stays secondary.
- Interactive targets are at least 44 dp high/wide where practical.
- Long text wraps within the available width; no fixed-width cards or fixed-height content panels.

### Typography

Use Android system sans for dependable Arabic glyph coverage. The hierarchy is deliberately compact:
- Product wordmark: 29 sp, extra bold.
- Section title: 17 sp, bold.
- Control title: 13–14 sp, medium/semibold.
- Supporting text: 11–12 sp.
- Values: 12 sp, semibold.
- Line height for explanatory text: 16–18 sp.

### Screen structure

One vertically scrolling control surface:
1. Compact MOCHI identity header.
2. Honest engine/runtime status.
3. Supported target list.
4. Live parameter preview.
5. Instagram controls grouped by optical purpose.
6. Advanced rendering controls behind disclosure.
7. Future targets clearly marked unavailable.
8. Save error shown inline without hiding the controls.

### Interaction contract

- Every persisted value belongs to a target app; no global control silently changes all apps.
- Numeric adjustments are clamped to their declared range and saved after each deliberate increment/decrement.
- Switches and color choices persist immediately.
- The UI never says an adapter is active merely because a preference is enabled.
- Instagram settings remain marked as pending Batch 4 delivery until the runtime bridge consumes them.
- Unsupported apps have no interactive enable controls.
- Reset restores the current app's documented defaults.
- The preview is explicitly approximate; it does not claim to reproduce the target app's captured backdrop or real shader pipeline.
- Errors remain visible and actionable; they do not disappear behind an inaccessible transient snackbar.

## Architecture and dependency policy

- **No Material or Material 3 dependencies, components, themes, or visual conventions.**
- Compose UI and Compose Foundation are the rendering substrate only.
- MOCHI owns its palette, shapes, typography, control components, and interaction states.
- AndroidX Preferences DataStore owns durable local preferences.
- The existing engine remains the single source of truth for valid glass parameter ranges via GlassConfig.sanitized().
- No icon package is added; supplied project assets remain the icon source.
- Do not copy GPL-3.0 source into MOCHI.
- Keep the UI honest about the missing Batch 4 runtime/configuration bridge.

## Validation requirements

- Search source and Gradle dependency declarations for Material/Material3 references.
- Run all module unit tests and assemble all modules in GitHub Actions.
- Exercise narrow and wide layouts, large font settings, Arabic text expansion, empty/error states, and touch target sizes on-device.
- Treat CI success as build/test evidence only; it does not prove Xposed injection, AGSL output, or performance on the target device.
