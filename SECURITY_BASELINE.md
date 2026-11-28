# MOCHI Security Baseline

Status: initial source-level audit and CI hardening  
Audited repository revision: `20305c29ee8fd025c7aac6b7d8327abca551b4d3`  
Scope: MOCHI app, engine, Instagram adapter, Gradle declarations, manifests and build workflow.

## Intended security boundary

MOCHI is a local visual customization module. It must not log in to Instagram, read credentials or session tokens, inspect messages, automate taps, send messages/comments/likes, or transmit user content.

The adapter is intended to:
- hook only the main `com.instagram.android` process;
- find the bottom navigation by resource names;
- draw a glass overlay and selected-tab pill without replacing Instagram's controls;
- read only MOCHI's visual settings through a read-only ContentProvider call;
- fail closed if the provider/configuration is unavailable.

## Direct dependency inventory

| Module | Direct dependency | Version / scope | Purpose |
|---|---|---|---|
| app | AndroidX Compose BOM | 2026.11.01 | Compose version alignment |
| app | Activity Compose | 1.13.0 | Compose activity host |
| app | Compose UI | BOM-managed | UI primitives |
| app | Compose Foundation | BOM-managed | Layout and gestures |
| app | Compose UI tooling preview | BOM-managed | Preview annotations |
| app | DataStore Preferences | 1.3.0 | Local visual settings |
| app | JUnit | 4.13.2, tests only | Unit tests |
| engine | JUnit | 4.13.2, tests only | Unit tests |
| instagram-adapter | `:engine` | local module | Glass rendering |
| instagram-adapter | Xposed API | 82, compileOnly | Compile-time hook interfaces; not packaged as a runtime library |
| instagram-adapter | JUnit | 4.13.2, tests only | Unit tests |

Build plugins declared directly:
- Android Gradle Plugin 9.1.0
- Kotlin Android 2.4.0
- Kotlin Compose compiler plugin 2.4.0

No HTTP client, analytics SDK, crash-reporting SDK, ad SDK, advertising identifier SDK, or remote database SDK is declared directly in the inspected Gradle files.

The CI dependency report is now emitted for `debugRuntimeClasspath`. This is important because a direct-dependency list alone cannot establish the full transitive dependency graph.

## Source-level observations

- The app manifest declares no Android permissions. It exposes only the launcher Activity and a settings provider.
- The provider's `call` method accepts one read-only settings method, checks the caller package and UID package list, and returns bounded visual parameters. Its general query/insert/update/delete surfaces are inert.
- DataStore stores only visual values such as blur, tint, transparency, and animation intensity.
- The adapter hooks Activity lifecycle methods and does not implement message APIs, account APIs, network APIs, accessibility services, camera/microphone capture, or input automation.
- The glass backdrop is rendered into an in-memory, surface-sized RenderNode for the navigation overlay. It is not written to storage or transmitted by the inspected code.
- The app manifest limits package visibility to the Instagram package query. Backup is disabled.

## CI privacy gate

The merged debug APK is checked after assembly with Android's `aapt dump permissions`. The build fails if *any* `uses-permission` entry appears in the final APK. The manifest also explicitly removes common network, camera, microphone, contacts, SMS, call-log, location, media/storage, package-query, overlay, boot and notification permissions if a dependency attempts to merge them.

This is a guardrail, not proof that arbitrary future native code is safe. A new dependency or permission must be reviewed before the gate is changed.

## Loader decision — not approved for device installation yet

JingMatrix/LSPatch is the closest fit because its integrated mode patches one APK and embeds the module without Root, Magisk or Zygisk. However, the inspected upstream master cannot yet be approved for this Android 17 target:

1. Its pinned Vector core has an Android 17 native crash. PR #133 proposes the core update that fixes it, but that PR is still open.
2. Issue #140 reports an independent 16 KiB APK-entry alignment crash in LSPatch 1.2/canary 492. The upstream issue is open.

The safe engineering route is a reproducible private fork/build with both fixes reviewed and included, followed by CI checks and runtime validation on the target Android version and page size. Do not install an upstream stock LSPatch build on the target device as a workaround.

## Audit limits and release gates

This is a source-level review of the repository revision above, not a guarantee of zero vulnerabilities. Before a modified Instagram APK is considered installable, the project still needs:
- a complete resolved dependency/SBOM review and dependency integrity pinning;
- review of the exact loader/core commits and all native code included in the patched APK;
- verification that the final merged MOCHI module has zero permissions;
- verification of the patched APK's package ID, signing identity, module scope, and embedded files;
- a clean CI build and runtime testing on the actual HONOR device.

Do not uninstall the official Instagram app until a tested patched APK is available and its installation path is confirmed. Uninstalling can remove local drafts and other on-device app data.
