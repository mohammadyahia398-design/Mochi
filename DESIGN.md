# MOCHI — Visual & Interaction Direction

**Product:** MOCHI Android control panel for configuring a Liquid Glass navigation treatment in other apps.  
**Primary user:** one owner configuring the app from an Android phone.  
**Primary job:** tune the Instagram glass surface and understand honestly whether those settings are merely saved or already connected to the target app.

## Visual identity

MOCHI should feel like a precision instrument made from dark glass, not a generic Android settings list.

- **Deep current** — `#07111B`: full-screen blue-black foundation.
- **Night glass** — `#101E2B`: primary setting surfaces.
- **Raised slate** — `#183445`: selected app and active surface.
- **Ion cyan** — `#75E7EF`: primary interaction and selected state.
- **Cold blue** — `#8CB8FF`: secondary optical accent.
- **Mist text** — `#F0F7FC`: primary reading contrast.
- **Muted steel** — `#93AABB`: helper text and supporting metadata.

System sans typography is retained for Arabic glyph coverage and legibility. Product identity comes from spacing, optical gradients, restrained cyan highlights, and the liquid preview—not a decorative font.

## Layout

One vertically scrolling control surface, tuned for narrow phones:
1. Compact MOCHI identity header.
2. Honest runtime/connection status.
3. Supported target list.
4. Live parameter preview.
5. Instagram controls grouped by optical purpose.
6. Advanced rendering controls behind disclosure.
7. Future targets clearly marked unavailable.

## Interaction contract

- Every persisted value belongs to a target app; no global slider silently changes all apps.
- Sliders update a local draft while dragging and persist when the drag ends.
- Switches and color choices persist immediately.
- The UI never says an adapter is active merely because a preference is enabled.
- Instagram settings remain marked as pending Batch 4 delivery until the runtime bridge consumes them.
- Unsupported apps have no interactive enable controls.
- Reset restores the current app's documented defaults.
- The preview is explicitly approximate; it does not claim to reproduce the target app's captured backdrop or real shader pipeline.
- All content scrolls naturally; no fixed-height panels or hidden scrollbars.

## Implementation rules

- Compose Material 3 owns app-level UI primitives.
- AndroidX Preferences DataStore owns durable local preferences.
- The existing `:engine` remains the single source of truth for valid glass parameter ranges via `GlassConfig.sanitized()`.
- No icon package is added; the current interface uses text and simple native shapes.
- Do not copy GPL-3.0 source into MOCHI as part of this batch.
