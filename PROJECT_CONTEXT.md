# MOCHI — Project Context
**Document:** `PROJECT_CONTEXT.md`  
**Project status:** Batch 1 and Batch 2 verified green by GitHub Actions; Batch 3 (Settings & Controls) implemented in source; Batch 3 build pending.  
**Last updated:** 2026-11-28 (Batch 3 implementation)

---

## 1. Project Overview

**MOCHI** is a personal Android customization application intended to apply a **Liquid Glass-style navigation bar** to supported third-party Android applications.

The application is for the owner's personal use, not a public product at this stage.

The intended experience includes:
- A shared Liquid Glass rendering engine.
- App-specific adapters that identify and customize navigation bars inside supported apps.
- A central MOCHI control panel.
- Independent enable/disable and appearance settings for each supported app.
- An architecture that can support additional app adapters without rewriting the shared rendering engine.

### Product description

> MOCHI is a personal Android customization app that brings Liquid Glass effects to navigation bars in other apps, featuring a shared rendering engine, per-app customization controls, and an extensible architecture for supporting multiple applications.

---

## 2. Owner's Development Environment and Constraints

The project owner:
- Works entirely from an Android phone.
- Does not have a PC or Android Studio.
- Uses GitHub's web interface and GitHub Actions as the trusted build workflow.
- May use Claude Web to inspect and modify the repository.
- Is a beginner and needs technical explanations in clear, simple language.

### Required workflow
1. Inspect the real GitHub repository before changing anything.
2. Work in small, clearly defined batches.
3. Provide a short report after each batch.
4. Wait for the owner's explicit approval before starting the next batch.
5. Provide complete file contents and exact repository paths when files need to be added or replaced.
6. A build is considered successful only when GitHub Actions finishes successfully and displays a green checkmark.
7. Never claim that a build, test, or integration succeeded without evidence.

Do not assume the owner can run local Gradle commands, use a terminal, or open Android Studio.

---

## 3. GitHub Repositories and Reference Sources

### Main project repository

- **Repository:** `mohammadyahia398-design/Mochi`
- **URL:** https://github.com/mohammadyahia398-design/Mochi
- **Purpose:** The Android application being developed.

**Verified state (2026-11-28, before Batch 1 files were added):** the live repository contained one commit (`Initial commit`) with only a `.gitignore`. No Gradle files, no source, no workflow, no `PROJECT_CONTEXT.md`. Batch 1 adds the files listed in section 14. Recheck the live repository at the start of every new conversation.

### Primary code reference: InstaGlass

- **Repository:** `maciasdav/InstaGlass`
- **URL:** https://github.com/maciasdav/InstaGlass
- **Purpose:** Primary reference and potential source for the Instagram-specific Liquid Glass implementation.
- **License previously identified:** MIT. Verify the current repository license and preserve all required notices and attribution when reusing code.

InstaGlass is Instagram-specific. Do not blindly copy its entire project or assume its implementation can be used unchanged in MOCHI. Inspect its actual source, imports, dependencies, Gradle configuration, manifest, framework entry points, and runtime assumptions first.

### Other previously identified reference repositories

These are candidates for investigation, not automatically approved dependencies:

1. **LiquidTab**  
   https://github.com/big-dictator/LiquidTab  
   Potential reference for shared architecture, Liquid Glass rendering, and app-adapter organization. Its previously observed license was GPL-3.0; verify before reuse. Review the implications of GPL-3.0 before incorporating code into MOCHI.

2. **WaThemer**  
   https://github.com/ayane-04/wathemer  
   Potential WhatsApp-specific reference. Its previously observed license was GPL-3.0; verify before reuse and assess license implications.

3. **Liquid-Bottom**  
   https://github.com/tqmane/Liquid-Bottom  
   Previously inspected as a visual/documentation reference. No reusable Android Kotlin implementation was identified at that time. Recheck before relying on it.

4. **LSPosed**  
   https://github.com/LSPosed/LSPosed  
   Potential hooking framework reference. Previously inspected release information indicated support through Android 14, not confirmed Android 17 support. Do not recommend installation on the owner's device without current, reliable compatibility evidence.

5. **Vector Framework**  
   https://github.com/chouex/LSPosed  
   Potential alternative hooking framework reference. Compatibility with the owner's device and Android version has not been established.

6. **Magisk**  
   https://github.com/topjohnwu/Magisk  
   Root-management reference. Root is not a confirmed project prerequisite until the implementation approach and device compatibility have been investigated.

Do not add any of these repositories as dependencies merely because they appear in this document. Verify source, license, maintenance status, API compatibility, and necessity first.

---

## 4. Target Device and Compatibility Risk

The owner has reported using an **HONOR X9d** and an Android 17 / MagicOS 11 environment. Verify the exact device software version before making device-specific claims.

The intended feature modifies the navigation bar inside other applications. This is not equivalent to drawing a normal navigation bar inside MOCHI itself.

A solution may require an app-injection or hooking mechanism, such as an Xposed-compatible framework, and may require Root. This introduces major risks:

- The required framework may not support the device's Android version.
- Bootloader unlocking and Root may be unavailable, restricted, or risky.
- Bootloader unlocking may wipe device data.
- Root or hooking may affect banking apps, security checks, OTA updates, and device stability.
- A module that works on one Android version or device may fail on another.

**Critical rule:** Do not assume that LSPosed, Vector, Magisk, or any other framework is compatible with HONOR X9d / Android 17 / MagicOS 11. Do not instruct the owner to unlock the bootloader, root the phone, or install a system-level module until compatibility and risks have been researched and clearly explained.

First establish whether a technically viable and acceptably safe runtime approach exists.

---

## 5. Target Applications and Expansion

### Initial priority
- Instagram — first adapter, based primarily on the InstaGlass reference.

### Potential future adapters
- WhatsApp
- YouTube
- TikTok (global version)
- Douyin (Chinese version), as an experimental later target

Do not promise that every app can be supported. Each app may use different UI structures, navigation components, rendering methods, and update cycles.

TikTok and Douyin are separate applications with different package identities and service ecosystems. Treat them as separate adapters if support is pursued.

The architecture should make future adapters possible, but do not implement unverified adapters or claim compatibility before testing.

---

## 6. Planned Architecture

The intended design should separate these responsibilities:

### A. MOCHI Android application
Responsible for:
- Main user interface.
- Settings and app-specific controls.
- Saving user preferences.
- Previewing appearance where technically possible.
- Showing runtime and adapter status.

### B. Shared Liquid Glass Engine
Responsible for reusable rendering and visual behavior, such as:
- Glass surface rendering.
- Blur and transparency.
- Highlight, edge, shadow, and depth effects.
- Shape, corner radius, and sizing.
- Animation and interaction effects.

Only implement effects that are technically supported by the chosen runtime and target Android environment. Do not claim physically accurate refraction or background blur if the implementation cannot provide it.

### C. Hooking / Runtime Bridge
Responsible for:
- Connecting MOCHI configuration to code running in supported target apps.
- Registering and initializing adapters.
- Passing configuration safely.
- Handling target app lifecycle and UI changes.
- Avoiding crashes and conflicts.

The exact framework and inter-process/configuration mechanism are **not yet selected or verified**.

### D. App Adapters
Each adapter is responsible for:
- Identifying the relevant navigation UI in its target app.
- Applying the shared glass engine to the correct UI elements.
- Handling layout changes, gestures, and lifecycle behavior.
- Failing safely if the target app's UI changes or the expected element is absent.

Keep Instagram-specific logic separate from the shared rendering engine.

---

## 7. Four-Batch Implementation Plan

Implementation must be divided into the following four batches. Complete only one batch at a time and wait for the owner's explicit approval before moving on.

### Batch 1 — Liquid Glass Engine
Scope:
- Inspect reusable rendering code from InstaGlass and other approved references.
- Design the shared rendering module.
- Implement required glass drawing and visual effects.
- Separate rendering logic from Instagram-specific behavior.
- Identify and document required dependencies.

Expected outcome:
A reusable Liquid Glass engine, subject to the verified runtime and Android compatibility.

### Batch 2 — Instagram Adapter
Scope:
- Inspect InstaGlass source files and framework entry points in detail.
- Adapt only the necessary Instagram-specific logic.
- Detect the relevant Instagram navigation bar.
- Apply the shared Liquid Glass engine.
- Handle interaction, animation, layout changes, and lifecycle behavior.
- Add safe failure handling.

Expected outcome:
An Instagram adapter integrated with the shared engine, only if a compatible runtime approach is established.

### Batch 3 — Settings & Controls
Scope:
- Build the MOCHI control panel.
- Add independent enable/disable settings for each app.
- Add appearance controls such as transparency, blur, color, size, and corner radius, where supported.
- Save settings persistently.
- Add a preview where technically feasible.
- Keep settings independent per target app.

Expected outcome:
A functional settings and configuration interface connected to the shared configuration model.

### Batch 4 — Runtime & Integration
Scope:
- Integrate the engine, runtime bridge, adapter registration, and settings.
- Configure required manifests, Gradle files, resources, and dependencies.
- Implement initialization and configuration delivery.
- Add diagnostics and error handling.
- Verify the complete build through GitHub Actions.
- Document how future adapters should be added.

Expected outcome:
An integrated project that builds successfully and has a documented, verified runtime path. Do not claim that target-app injection works unless it has actually been tested.

---

## 8. Source Inspection Requirements

Before implementation, inspect the actual repositories and establish a source-based inventory.

For InstaGlass, inspect at minimum:
- Root and app-level Gradle files.
- Android Manifest.
- Xposed or other framework entry-point declarations.
- Main hook entry point.
- Navigation bar detection and modification logic.
- Glass rendering and drawable classes.
- Shader code.
- Animation and interaction code.
- Settings and preference storage.
- Resources and assets.
- All imports and external dependencies.
- License and notice files.
- Build workflows and supported SDK versions.

Previously observed InstaGlass source filenames included examples such as:
- `HookEntry.kt`
- `TabBarGlass.kt`
- `GlassParams.kt`
- `ModulePrefs.kt`
- `Settings.kt`
- `Config.kt`
- `CapsuleGlassDrawable.kt`
- `GlassPillDrawable.kt`
- `GlassRim.kt`
- `Shaders.kt`
- `BarPressEffect.kt`
- `PillApi.kt`
- `PillDragView.kt`
- `PillFollower.kt`
- `PillMotion.kt`
- `RailGlass.kt`
- `RenderThreadAnim.kt`
- `OffThreadPill.kt`
- `LayoutGuard.kt`
- `ScrollWatcher.kt`
- `VideoBlur.kt`
- `ViewDumper.kt`
- `GlassLog.kt`

This is a preliminary list, not a verified complete inventory. Re-read the current repository and confirm exact paths, names, responsibilities, and dependencies. Do not create files based only on this list.

Before implementation, report:
1. Actual MOCHI repository structure and status.
2. Actual reference repository structure.
3. Which files are reusable, adaptable, unnecessary, or incompatible.
4. All required dependencies and their licenses.
5. The proposed MOCHI package/module structure.
6. The runtime and device compatibility risks.
7. The actual file list proposed for each batch.

Previously discussed estimates suggested approximately 34 files and 2,500–6,500 lines, but these were rough planning estimates only. Do not treat them as requirements or targets. Produce a new estimate after source inspection.

---

## 9. Licensing and Attribution

Before copying or adapting any source:
- Verify the repository's current license.
- Identify which files or portions of code will be reused.
- Preserve copyright notices, license files, and required attribution.
- Review GPL-3.0 obligations before combining GPL-licensed code with MOCHI.
- Do not remove license headers or notices.
- Record the origin and license of reused components in project documentation.

If the licensing implications are unclear, stop and explain the issue before integrating the code.

---

## 10. Project Context Documentation — Mandatory

Maintain this file at the root of the MOCHI repository:

`PROJECT_CONTEXT.md`

This is the permanent technical handover document for the project.

Update it after every approved implementation batch. It must accurately describe:
- Project vision and scope.
- Actual architecture and directory structure.
- Libraries, dependencies, versions, licenses, and source links.
- Important files and their responsibilities.
- Completed work and implementation status.
- Pending work and next steps.
- Technical decisions and the reasons behind them.
- Known bugs, risks, and compatibility limitations.
- Tests performed and actual GitHub Actions build status.
- Any changes to the four-batch plan.

Documentation rules:
- Keep it synchronized with the actual source code.
- Clearly distinguish implemented, partially implemented, planned, and unverified features.
- Never describe planned work as completed.
- Preserve important decisions and unresolved questions.
- Include enough detail for a new Claude conversation to continue without repeating earlier investigations.
- At the start of a new conversation, read `PROJECT_CONTEXT.md` and inspect relevant source files before continuing.
- Do not replace the full context with a short summary.

---

## 11. Reporting Format

At the end of each approved batch, provide a concise report:

### Batch status
- Completed / Partially completed / Blocked

### Files
- New files
- Modified files
- Removed files (only if explicitly approved)

### Technical changes
- Main functionality implemented
- Dependencies and licensing notes
- Important design decisions

### Verification
- Tests actually run
- GitHub Actions result
- Known issues and unverified behavior

### Documentation
- Confirm whether `PROJECT_CONTEXT.md` was updated

Then stop and wait for the owner's explicit approval.

---

## 12. Immediate First Task — Inspection Only

At the beginning of work:

1. Open and inspect the current MOCHI GitHub repository.
2. Clone or otherwise retrieve the current InstaGlass repository contents for inspection.
3. Inspect relevant supporting repositories only where they may solve a clearly identified requirement.
4. Verify licenses, dependencies, framework entry points, and Android compatibility.
5. Determine whether a safe and technically viable runtime approach exists for the reported HONOR device and Android environment.
6. Prepare the source inventory and proposed file list for all four batches.
7. Report findings in simple language.

**Do not implement Batch 1 yet. Do not modify project files yet. Do not perform Root, bootloader, or other risky device operations. Wait for the owner's explicit approval after presenting the inspection report.**

---

## 13. Non-Negotiable Principles

- Inspect before coding.
- Verify before claiming.
- Reuse source responsibly.
- Keep the architecture modular.
- Work in four approved batches.
- Preserve working functionality.
- Maintain `PROJECT_CONTEXT.md`.
- Explain risks before risky actions.
- Never invent test results or compatibility.
- The owner gives explicit approval before each next batch.

**The goal is a real, maintainable Android project—not a mockup, a pile of copied files, or an unverified promise of compatibility.**


---

## 14. Batch 1 — Liquid Glass Engine (status: written, build unverified)

### 14.1 Status (honest summary)
- **Implemented (source written):** the whole engine, 10 source files, 5 test files, Gradle setup, GitHub Actions workflow, license files.
- **Verified here:** the engine and test sources compile with Kotlin 2.4.20 against hand-written Android stubs, and all 37 JVM unit tests pass with a local shim runner (see 14.6). The shader logic was compared with InstaGlass after stripping comments and is identical.
- **NOT verified:** the real Gradle/Android build, the real `android.jar` signatures, the real JUnit run, and any on-device rendering. **GitHub Actions has not run on these files. No green checkmark exists yet.** The files could not be pushed from the Claude sandbox (no repository write access), so the owner must add them to the repository.
- **Not done by design (scope):** Instagram adapter, settings UI, runtime/hooking bridge, Root, other apps.

### 14.2 Decisions and reasons
- **Own Gradle module `:engine`** (Android library, package `com.mochi.glass`), no `:app` module yet. Reason: Batch 1 is only the engine; an app shell belongs to Batch 3/4. The workflow builds the library (`assembleDebug`) and runs its unit tests.
- **No Gradle wrapper in the repo.** Reason: `gradle-wrapper.jar` is a binary the owner cannot easily create from a phone. The workflow installs Gradle 8.11.1 through `gradle/actions/setup-gradle`. A wrapper can be added later.
- **Plain `android.graphics` / `View` / `Drawable`, no Jetpack Compose, no AndroidX.** Reason: the future target is code drawn inside other apps (their own View hierarchy), and zero runtime dependencies is safest. The engine has **no runtime dependencies**.
- **minSdk 33, compileSdk 36.** Same minimum as InstaGlass (RuntimeShader/AGSL needs API 33). compileSdk 36 chosen (InstaGlass uses targetSdk 36). Not verified on the owner's device.
- **Tool versions copied from InstaGlass, not independently verified:** Android Gradle Plugin 8.10.1, Kotlin 2.4.0, Gradle 8.11.1, JDK 21, actions `checkout@v7`, `setup-java@v6`, `setup-gradle@v6`. The Claude sandbox cannot reach Google Maven / Maven Central / Gradle, so none of these were resolved here.
- **The engine does not know any app.** What is behind the glass comes through the `GlassBackdropSource` interface (adapters implement it in Batch 2).

### 14.3 Directory structure (new files)
```
.github/workflows/build.yml          GitHub Actions: unit tests + assembleDebug
.gitignore                           (existing, unchanged)
NOTICE                               third-party attribution
PROJECT_CONTEXT.md                   this file
build.gradle.kts                     plugin versions
gradle.properties
settings.gradle.kts                  includes :engine
licenses/Apache-2.0.txt              Kyant0/backdrop licence text
licenses/InstaGlass-MIT.txt          InstaGlass licence text
engine/build.gradle.kts              Android library, minSdk 33, JUnit only for tests
engine/src/main/AndroidManifest.xml  empty manifest
engine/src/main/kotlin/com/mochi/glass/
    GlassConfig.kt            settings model, defaults, validation (errors / sanitized)
    GlassGeometry.kt          pure layout maths (rect, corner radius, capture size, shadow room)
    GlassCapabilities.kt      GlassTier (FULL / BLUR_ONLY / FLAT) and the pure tier decision
    GlassShaders.kt           AGSL: lens, lens + dispersion, rim light (from Kyant0/backdrop)
    GlassRim.kt               rim light + outline painting (adapted from InstaGlass)
    GlassSurfaceDrawable.kt   the renderer + GlassBackdropSource interface
    GlassView.kt              ready-made View: drawable background, per-frame update, press feedback
    GlassPressEffect.kt       press spring (grow + glow), FrameScheduler / Choreographer scheduler
    SpringValue.kt            pure spring maths (response + damping ratio)
    GlassLog.kt               logcat helper
engine/src/test/kotlin/com/mochi/glass/
    GlassConfigTest.kt  GlassGeometryTest.kt  GlassCapabilitiesTest.kt
    SpringValueTest.kt  GlassPressEffectTest.kt
```

### 14.4 Rendering techniques (what the code does)
`GlassSurfaceDrawable` (draw order): outer shadow (cut out of the glass area) -> clip to rounded shape -> background captured into a low-resolution `RenderNode` (default 0.33x) with a `RenderEffect` chain **blur -> saturation -> lens shader** -> colour tint (`1 - transparency`) -> soft top light gradient -> press glow -> inner edge shadow -> thin outline -> angled rim light (AGSL, PLUS blend).

| Effect | Status | Notes |
|---|---|---|
| Translucent tint, corner radius, size, shadows, light gradient, outline | Implemented, compiles in stub check, not seen on a device | plain canvas drawing |
| Background blur + saturation | Implemented, not seen on a device | `RenderEffect`, API 31+ |
| **Refraction** | Implemented as the real AGSL edge-lens from Kyant0/backdrop (samples are displaced along the edge normal, optional 7-sample colour dispersion). It bends only the **captured copy** of what is behind the glass, within an edge band. It is not full physical refraction and it depends on the adapter providing a real `drawBackdrop`. Not seen on a device. | API 33+ |
| Rim light | Implemented (AGSL) | falls back to outline only if the shader fails |
| Press feedback | Implemented: grow (2%), glow under finger, spring return | scaled by `animationIntensity`; 0 = no frames at all |
| Smooth transitions between configs | **Not implemented** | only the press spring and the reusable `SpringValue` exist |

Fallback tiers (`GlassTier`): FULL (needs API 33, hardware canvas, no failures); BLUR_ONLY (lens/shader unavailable or failed); FLAT (no hardware canvas, capture failed, or API < 31: mostly opaque tint + gradient + outline). A shader or capture exception is caught once, logged under tag `MochiGlass`, and the surface degrades instead of crashing.

Known simplification: the drawable ignores `setAlpha`/`setColorFilter` (same as InstaGlass); use `GlassConfig.transparency`. With no `GlassBackdropSource` (or `hasBackdrop() == false`) the surface draws only its tint over whatever is really behind it, with no blur.

### 14.5 Dependencies and licences
- Runtime dependencies: **none**. Test: `junit:junit:4.13.2` (EPL-1.0).
- **Kyant0/backdrop v2.0.0 AGSL shaders** (Apache-2.0, Copyright 2025 Kyant) — https://github.com/Kyant0/backdrop — in `GlassShaders.kt`; logic unchanged, comments translated. Licence text in `licenses/Apache-2.0.txt`, notice in `NOTICE`.
- **InstaGlass** (MIT, Copyright (c) 2026 maciasdav) — https://github.com/maciasdav/InstaGlass — pipeline structure adapted from `CapsuleGlassDrawable.kt` and `GlassRim.kt`. Licence text in `licenses/InstaGlass-MIT.txt`, notice in `NOTICE`. Everything Instagram-specific was left out. The InstaGlass preview photos are not covered by its licence and were not used.
- Written independently (not copied): `GlassConfig`, `GlassGeometry`, `GlassCapabilities`, `SpringValue`, `GlassPressEffect`, `GlassView`, the shadows/light-gradient code, tests.
- InstaGlass files **not reused in Batch 1** (application/Instagram/Xposed specific or Batch 2/4 material): `HookEntry`, `TabBarGlass`, `RailGlass`, `LayoutGuard`, `ScrollWatcher`, `VideoBlur`, `ViewDumper`, `PillMotion`, `PillDragView`, `PillFollower`, `PillApi`, `OffThreadPill`, `RenderThreadAnim` (hidden-API reflection), `BarPressEffect`, `GlassPillDrawable`, `Config`, `Settings`, `ModulePrefs`, `GlassParams` (replaced by `GlassConfig`), and the whole `app/` package. `compileOnly de.robv.android.xposed:api:82` and the Miuix/Compose dependencies were not taken. The LiquidTab and WaThemer repositories (GPL-3.0) were **not** used.
- The MOCHI repository itself has no licence file yet (owner decision pending).

### 14.6 Tests
- Written (JUnit 4, JVM only): config defaults/validation/NaN/infinity/clamping, geometry (centring, shadow room, radius, capture size), tier decision, spring (convergence, overshoot, rest, bad time steps), press effect (frame scheduling stops at rest, intensity 0, cancel, dispose, no stacking) with a fake frame scheduler.
- Run here: compiled with Kotlin 2.4.20 against hand-written stubs of the Android classes (written from memory, so they can hide real signature mismatches); 37 tests executed with a local shim instead of JUnit; **37 passed, 0 failed**. This is NOT the Gradle test task.
- Not testable without a device or Robolectric (not added): `GlassSurfaceDrawable` drawing, `GlassRim`, `GlassView`, shader behaviour.
- **GitHub Actions result: not run yet.**

### 14.7 Known limitations and risks
- Build unverified (14.1). Most likely failure points: tool versions copied from InstaGlass, a signature mismatch against the real Android SDK, the action versions.
- Nothing was seen on a device. HONOR X9d / Android 17 / MagicOS 11 compatibility is unknown.
- `GlassView` updates the background on every pre-draw (same approach as InstaGlass); cost on slow devices is unmeasured.
- Blur on a reduced-resolution capture hides quality loss by design; `backdropResolutionScale` trades speed for sharpness.
- Video (`SurfaceView`) content cannot be captured by `View.draw`; InstaGlass worked around this in `VideoBlur.kt` (not ported; Batch 2 topic).
- Runtime/hooking approach for other apps is still undecided (section 4 unchanged).

### 14.8 Exact starting point for Batch 2
1. Add the Batch 1 files to the repository and get a **green** GitHub Actions run (fix any compile error first).
2. Then, in Batch 2: create the Instagram adapter as a separate module/package that depends on `:engine` and implements `GlassBackdropSource` (draw the Instagram views that lie behind the bar into the given canvas, as `CapsuleGlassDrawable.record()` does in InstaGlass).
3. Before writing it, re-read InstaGlass `HookEntry.kt`, `TabBarGlass.kt`, `LayoutGuard.kt`, `ScrollWatcher.kt`, `VideoBlur.kt`, and settle the runtime question (section 4) with evidence; no Root or framework step without explicit approval.
4. Public engine entry points for adapters: `GlassConfig`, `GlassBackdropSource`, `GlassSurfaceDrawable`, `GlassView`, `GlassPressEffect`, `GlassTier`.


---

## 15. Live repository review — 2026-11-28

### Current repository state
- The Batch 1 engine source, its five JVM test files, Gradle project files, license texts, NOTICE, and PROJECT_CONTEXT.md are present in the live `main` branch.
- At the time of this historical review, the repository contained only `:engine`. Subsequent commits added `:instagram-adapter` and `:app`; see the later authoritative status section at the end of this document.
- The earlier statement in section 3 describing the repository as containing only the initial `.gitignore` is historical and no longer describes the current repository.

### Workflow correction
- Workflow files are located at `.github/workflows/apply-patch.yml` and `.github/workflows/build.yml`.
- `Apply patch` accepts root-level ZIP uploads, safely rejects path traversal, skips workflow files, extracts the remaining files, removes processed ZIP archives, and commits the extracted changes.
- GitHub Actions pushes made with the repository's `GITHUB_TOKEN` do not normally trigger a second `push` workflow. Therefore `Build` now also listens for completion of the `Apply patch` workflow using `workflow_run`, and runs only when the patch workflow completed successfully.
- At that historical point, `Build` ran the engine tests and AAR task. The later workflow also tests the Instagram adapter and app, assembles the app APK, and uploads the APK plus engine AAR; see section 16.
- Direct source pushes, pull requests, and manual dispatches also trigger `Build`.
- Workflow source changes have been committed to `main`. That was the status at the time of the historical review; later verified green runs are recorded in section 16.

### Verified build configuration
- Root Gradle plugin versions: Android Gradle Plugin 8.10.1 and Kotlin Android plugin 2.4.0.
- Gradle installed by CI: 8.11.1.
- CI JDK: 21.
- Engine module: compileSdk 36, minSdk 33, JVM target 17.
- Engine runtime dependencies: none. Unit tests use JUnit 4.13.2.

### Current verification status
- Source files and build configuration were retrieved from the live repository.
- No successful run had been confirmed at that historical review time. Later successful runs are recorded in section 16.
- Device rendering and app-injection remain untested. The current repository is an engine library, not yet a complete installable MOCHI application.

### Next action
1. Open the Actions tab and inspect the Build run triggered by the workflow update.
2. If it fails, use the failing step's log and fix the actual reported error.
3. Do not start Batch 2 until Batch 1 has a green Actions build and the runtime compatibility question is separately addressed.


---

## 15. Batch 2 — Instagram Adapter (implementation added; CI pending)

**Reference inspection**
- InstaGlass: https://github.com/maciasdav/InstaGlass — current repository license verified as MIT.
- Its README states that its implementation requires Android 13+, Root, and LSPosed or Vector. Its source resolves Instagram navigation resources by name, rather than relying on numeric resource IDs.
- The relevant Instagram resource names inspected were `tab_bar`, `feed_tab`, `clips_tab`, `direct_tab`, `search_tab`, and `profile_tab`.
- LiquidTab: https://github.com/big-dictator/LiquidTab — current repository license verified as GPL-3.0. No LiquidTab source has been copied into MOCHI.

**Implemented in this batch**
- Added `:instagram-adapter`, a separate Android library module depending on the shared `:engine`.
- Added an Xposed entry point restricted to the exact `com.instagram.android` main process.
- Added lifecycle hooks for Activity resume/destroy, resource-name-based tab-bar discovery, idempotent installation, weak-reference window watching, and cleanup on detach/destroy.
- Added a glass capsule and selected-tab glass pill using the existing `GlassView` / `GlassConfig` engine API.
- Added a backdrop source that records the content behind the tab bar while excluding the tab bar itself from the capture.
- Preserved Instagram's original tab controls and touch handling; the overlay is non-clickable and inserted below the original tab children.
- Added safe failure handling: missing or changed Instagram views are ignored rather than guessed or modified.
- Added unit tests for process filtering, tab selection fallback, and the known resource-name order.
- Added a minimal `:app` module to package the Xposed module metadata and entry-point asset. The user-facing settings and control panel remain Batch 3.
- Updated GitHub Actions to test the adapter, build the application APK, and upload the APK plus engine AAR.

**Known limitations / not yet verified**
- Batch 2 was initially source-integrated pending CI; its subsequent successful run is recorded in section 16.
- The current adapter overlays Instagram's existing phone bottom bar. It does not yet float the bar over the feed or rewrite Instagram's content margins; those invasive layout changes are intentionally deferred until the basic adapter is validated.
- Tablet/side-rail navigation is not implemented in this batch.
- Instagram's UI changes across releases. The adapter requires at least four recognized tab views and safely does nothing if they are missing.
- The module requires a compatible Xposed runtime and typically Root. The InstaGlass README lists LSPosed or Vector; this does **not** establish compatibility with the owner's HONOR X9d / Android 17 / MagicOS environment.
- No device installation or live Instagram test has been performed. Do not unlock the bootloader, root, or install a framework based only on this source build.
- Batch 3 began only after the owner explicitly approved it on 2026-11-28.


---

## 16. Authoritative live status — 2026-11-28 (Batch 3)

This section supersedes older status statements above where they conflict. Earlier sections are retained as historical decision records.

### Verified Batch 2 build
- Commit: `995972bf6aaa405f6648f5083925c2c296766b46`
- GitHub Actions run: https://github.com/mohammadyahia398-design/Mochi/actions/runs/46182299344
- Result: **success**. The job completed successfully, including engine tests/build, Instagram adapter tests/build, app APK assembly, and artifact upload.
- Batch 1 and Batch 2 are therefore source-integrated and CI-green. This does not prove runtime injection works inside Instagram or on the owner's HONOR device.

### Batch 3 — Settings & Controls (source integrated; CI pending)
- Added a native Jetpack Compose control panel with a bespoke dark Liquid Glass visual direction. The UI is Arabic-first and right-to-left.
- Added official AndroidX Compose UI / Material 3 dependencies and Preferences DataStore for durable local settings.
- Added a per-target settings model for Instagram, WhatsApp, YouTube, TikTok, and Douyin. Only Instagram is presented as available; unsupported targets are explicitly marked as future work and have no misleading active switches.
- Added independent Instagram settings for enablement, transparency, blur, saturation, tint color, highlight, shadow, reflection, corner radius/capsule shape, refraction, chromatic aberration, animation intensity, and backdrop capture resolution.
- Settings are stored under per-app keys in Preferences DataStore. Numeric values are sanitized through the engine's `GlassConfig.sanitized()` before saving or conversion.
- Added an approximate in-app preview. It is not a real capture of Instagram's backdrop and is labelled accordingly.
- The interface explicitly states that settings are saved locally and that applying them inside Instagram awaits Batch 4's runtime/configuration bridge.
- Added unit tests for defaults, unsupported-app defaults, numeric sanitization, color, and capsule radius.
- Added `DESIGN.md` as the durable UI/interaction contract.
- GitHub Actions now runs `:app:testDebugUnitTest` as well as engine and adapter tests/builds, then assembles the APK and uploads it with the engine AAR.

### Batch 3 dependencies and sources
- AndroidX repository: https://github.com/androidx/androidx — Apache-2.0.
- Jetpack Compose UI/Foundation 1.13.0 and Material 3 1.5.0 — Apache-2.0; stable releases listed by Android Developers on 2026-11-18.
- Activity Compose 1.13.0 — AndroidX.
- Preferences DataStore 1.3.0 — Apache-2.0; stable release listed by Android Developers on 2026-10-21.
- No icon pack or third-party visual kit was added. The design uses Material 3 controls and native Compose shapes.
- GPL-3.0 LiquidTab and WaThemer source was not copied.

### Batch 3 limitations
- Batch 3 preferences are local to the MOCHI app. Batch 4 must design and implement a safe configuration delivery bridge to the target process; the Instagram adapter does not consume these values yet.
- The Instagram enable switch therefore records the intended setting but does not activate/deactivate the hook at this stage.
- Only Instagram is configured in this batch. Other listed apps are informational placeholders, not implemented adapters.
- The preview approximates tint, shape, and highlight only. It does not measure target-app blur, shader output, or real backdrop capture.
- Device UI, touch, font rendering, and accessibility have not yet been checked on the HONOR X9d. CI is not a device test.

### Next gate
Wait for the Batch 3 GitHub Actions run to finish green. If it fails, inspect and fix the actual failing step. Do not start Batch 4 until the owner reviews the Batch 3 report and explicitly approves it.


---

## 16. Batch 3 — Post-build audit and hardening (2026-11-28)

**Status:** Source hardening committed; the latest GitHub Actions result must be checked before calling Batch 3 complete. No device test has been performed.

### Confirmed build failure and correction
- The failed Batch 3 run stopped at `:app:checkDebugAarMetadata`.
- Exact cause: AndroidX dependencies were present while `android.useAndroidX` was not enabled.
- Fixed in commit `fcb25c30baf5b4a539e7c921d0df557ed7a604f8` by adding `android.useAndroidX=true` to root `gradle.properties`.
- The earlier Compose `weight` import correction is a separate source correction; it was not the cause of that failed run.

### Additional verified source corrections
- `GlassSurfaceDrawable`: backdrop capture failures now use bounded retry backoff rather than remaining permanently disabled after one transient failure. Replacing the backdrop source resets the failure state. A missing backdrop no longer causes an invalidation on every pre-draw.
- `GlassView`: `release()` is idempotent and removes its pre-draw listener even when called while the view is still attached. A released view does not re-register the listener.
- `SettingsScreen`: slider labels now reflect the live drag value instead of displaying the previous persisted value until release.
- `SettingsScreen`: save operations rethrow coroutine cancellation instead of swallowing it inside `runCatching`.
- `SettingsRepository`: Preferences DataStore now replaces a corrupted preferences file with empty preferences, allowing the app to recover with defaults. Unsupported target apps are forced to remain disabled when saving and reading settings.
- `.github/workflows/apply-patch.yml`: ZIP extraction now rejects traversal paths, `.git` path components, symlink/special-file entries, duplicate paths, oversized archives/files/patches, and destinations that resolve outside the repository. Workflow files remain excluded from ZIP patching.
- `.github/workflows/build.yml`: artifact name is now `mochi-debug-build` rather than a stale Batch 2 label.

### Commits in this hardening sequence
- `d9fb5aa` — recover from transient backdrop capture failures
- `923e8fc` — make GlassView release safe and idempotent
- `709abb0` — update slider labels during drag
- `27ae036` — harden patch ZIP extraction
- `39c6308` — avoid redundant redraws without a backdrop
- `ca2933f` — rename build artifact
- `2ea86fe` — recover corrupted settings and guard unsupported targets
- `3c0b86a` — preserve coroutine cancellation during saves
- `cf11cfa` — reset interaction state and disable input on GlassView release

### Remaining boundaries
- Batch 3 settings are persisted in MOCHI but are not yet delivered into the Instagram process. That integration remains Batch 4 and must not be described as working.
- Instagram runtime behavior, Xposed framework compatibility, and HONOR device compatibility remain unverified.
- Do not mark this audit complete until the newest Actions run builds all modules, passes all unit tests, and uploads both the APK and engine AAR.


---

## 17. Batch 4 — Runtime / Configuration Bridge (2026-11-28)

**Implementation status:** source implemented in PR #2; the current code passed GitHub Actions on commit `6f0f4bb979b08340d2f013906527938726db05d5`. The final merge and main-branch verification must still be recorded after merge. No live-device test has been performed.

### Architecture
- Added a read-only Android `ContentProvider` in the MOCHI app, hosted in the MOCHI process.
- The provider observes the existing Preferences DataStore flow on `Dispatchers.IO` and keeps the latest Instagram settings in an `AtomicReference`. Binder reads therefore do not wait for disk I/O.
- Added a versioned IPC contract in `:instagram-adapter` at authority `com.mochi.app.runtime`, method `read_instagram_settings`, schema version `1`.
- The provider transfers only the Instagram enabled flag and sanitized visual `GlassConfig` fields. No credentials, arbitrary commands, or write API are exposed.
- The provider checks Android's verified `getCallingPackage()` value and the calling UID's package list. Only the dedicated `com.instagram.android` UID is accepted; all other callers, shared UIDs, missing providers, invalid schemas, and IPC errors fail closed.
- The manifest declares the provider as exported because Instagram is a separate app, and declares Instagram package visibility for the UID check. The provider itself performs the authorization check; the framework's `call()` entry point does not provide per-method permission enforcement.
- Instagram registers a `ContentObserver` for the settings URI. DataStore changes notify the observer, which reloads the latest snapshot and updates or removes the live overlay without requiring an app restart.
- The adapter installs only when the provider reports an available, enabled configuration. Disabling the setting removes the overlay and restores the original Instagram bar background. New settings update both glass surfaces in place.
- All incoming values are sanitized again through `GlassConfig.sanitized()` before reaching the renderer.
- The adapter remains restricted to Instagram's main process and phone bottom navigation. Other apps and tablet side-rail navigation remain unsupported.

### Tests and dependencies
- Added app unit tests for the exact verified caller and dedicated UID policy, including null, empty, spoofed, and shared-UID cases.
- Added adapter unit tests for fail-closed provider state and the enabled/available activation gate.
- Existing engine tests continue to validate configuration bounds and sanitization.
- No new third-party runtime dependency was added; the bridge uses Android framework IPC, existing DataStore, and the existing engine API.

### Verified CI for the implementation
- Commit: `6f0f4bb979b08340d2f013906527938726db05d5`
- Push run: https://github.com/mohammadyahia398-design/Mochi/actions/runs/46192551233
- Pull request run: https://github.com/mohammadyahia398-design/Mochi/actions/runs/46192556036
- Result: **success** for Gradle configuration, all unit tests, all module builds, APK assembly, and artifact upload.
- Artifact: `mochi-debug-build` (debug APK and engine AAR).

### Confirmed intermediate failures and fixes
- Commit `4dc1c1c6` failed because a closing brace was missing in `InstagramAdapter.kt`; the adapter object boundary was corrected in the following commit.
- A later intermediate commit failed because the caller-policy function signature had been changed before its provider call site was updated. The provider was updated to pass both Android's verified calling package and the UID package list.
- These failures were from intermediate commits, not the verified final implementation commit above.

### Remaining validation boundaries
- CI verifies compilation and JVM tests, not the actual cross-process ContentProvider call from Instagram.
- Xposed/LSPosed installation, framework version, Android 17 / MagicOS 11 compatibility, Instagram resource identifiers, live rendering, and behavior on the HONOR X9d remain unverified.
- Do not advise bootloader unlocking or rooting based only on this build. Validate the supported runtime and device path before asking the owner to make system-level changes.
- If the provider is missing, inaccessible, or cannot authenticate the caller, the adapter intentionally does nothing.


### Final main-branch verification — 2026-11-28
- Batch 4 PR #2 was merged into `main` using squash merge.
- Main commit: `533cb2cccec5c9c8960881a609cf45fd533825ee`.
- Main GitHub Actions run: https://github.com/mohammadyahia398-design/Mochi/actions/runs/46192817967
- Result: **success**. Gradle configuration, all engine/adapter/app unit tests, all module builds, APK assembly, and artifact upload completed successfully.
- Artifact: `mochi-debug-build`, approximately 12.5 MB, containing the debug APK and engine AAR.
- This verifies the merged source on `main`; it does not replace the required device test of the provider IPC, Xposed runtime, Instagram UI, or HONOR compatibility.
