# MOCHI Security Baseline

Status: initial source-level audit and CI hardening  
Audited MOCHI repository revision: `20305c29ee8fd025c7aac6b7d8327abca551b4d3`  
Scope: MOCHI app, engine, Instagram adapter, Gradle declarations, manifests and build workflow.

## Intended security boundary

MOCHI is a local visual customization module. It must not log in to Instagram, read credentials or session tokens, inspect messages, automate taps, send messages/comments/likes, or transmit user content.

The adapter is intended to:
- hook only the main `com.instagram.android` process;
- find the bottom navigation by resource names;
- draw a glass overlay and selected-tab pill without replacing Instagram's controls;
- read only MOCHI's visual settings through a read-only ContentProvider call;
- fail closed if the provider/configuration is unavailable.

## Direct MOCHI dependency inventory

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

No HTTP client, analytics SDK, crash-reporting SDK, ad SDK, advertising identifier SDK, or remote database SDK is declared directly in the inspected MOCHI Gradle files.

The CI dependency report is emitted for `debugRuntimeClasspath`. A direct-dependency list alone cannot establish the full transitive dependency graph.

## Loader choice and scope

**Selected candidate: JingMatrix/LSPatch integrated CLI, built from pinned source — not the LSPatch Manager app.**

Why this route:
- LSPatch's integrated mode embeds the module and runtime into one target APK; it does not require Root, Magisk, KernelSU, Zygisk, or a resident manager app.
- We build only Gradle task `:jar:buildRelease`, which creates the standalone patcher CLI and its embedded loader payload. We deliberately do not build or install `:manager`.
- The CLI is a build-time tool, not an Android app installed on the phone.
- The default CLI signature-bypass level is 0. We will keep it disabled unless a separately reviewed, demonstrated compatibility need arises.
- The patcher source adds `QUERY_ALL_PACKAGES` only in manager mode and adds extra permissions only when explicitly requested. Our intended integrated CLI invocation will not enable manager mode, add permissions, request cleartext traffic, inject a DocumentsProvider, or use Google-services replacement.

This is a candidate selected for controlled testing, not yet approved for installation. The approved command policy is documented in `PATCH_POLICY.md`; the wrapper and verifier in `scripts/` force the no-manager, signature-bypass-level-0 mode and compare the patched manifest with the original before installation.

## Pinned compatibility fixes used by the CLI build

The dedicated CI workflow starts from LSPatch master commit `4d573639e4192c33afb3f1b76b16fc248dbeb830`, then applies two reviewed, pinned changes:

1. `hyowonbernabe/LSPatch` commit `ba20bceec4116aba06067cfdb626abc7858667e7`: updates the Vector core submodule to `c4a701aadbf9b4c7a7a65046fe4b9be322a909da`, which addresses the Android 17 tagged-`jfieldID` crash.
2. `2B-4G10/LSPatch` commit `bfe019ecdbc27be999a9c6c03850300e9bdd8df2`: aligns the embedded native libraries and original APK to 16 KiB boundaries, addressing the 16 KiB page-device crash.

Both upstream pull requests remain unmerged at the time of this audit. The build pins exact commit hashes rather than following moving branches. The exact diffs are small and were inspected: the first changes only a submodule pointer; the second changes only APK/native-library alignment constants.

## LSPatch CLI dependency inventory (first pass)

The CLI build path `:jar:buildRelease` includes:
- `:patch` and `:apkzlib`;
- `:patch-loader` and `:meta-loader` payloads;
- Vector core modules required by the hook runtime, including pinned LSPlant, Dobby, XZ, fmt, DexBuilder and parallel-hashmap sources;
- Commons IO 2.22.0, JCommander 1.82, Gson 2.15.0, Guava 33.7.2-jre, Android apksig 8.0.2, Bouncy Castle 1.87, JSR-305, AutoValue annotations/processor, and hidden API bypass.

The upstream LSPatch pin had Bouncy Castle 1.70 and Guava 32.0.1-jre. Those are not accepted for our build:
- Bouncy Castle 1.70 is inside the affected range for [CVE-2026-5588](https://cve.publicdato.com/cve/CVE-2026-5588) and [CVE-2026-71888](https://nvd.nist.gov/vuln/detail/CVE-2026-71888). The official [Bouncy Castle 1.87 release](https://www.bouncycastle.org/download/bouncy-castle-java/) includes security and correctness fixes.
- Guava 32.0.1-jre is affected by [CVE-2026-102554](https://osv.dev/vulnerability/RHLW-2026-beae96651cf48d01), a deserialization resource-exhaustion issue; the dependency advisory lists 33.7.2-jre as the non-vulnerable version.
- Gson 2.13.1 had no direct vulnerability listed in the package advisory, but is refreshed to 2.15.0. Commons IO is refreshed to 2.22.0; its published security page lists CVE-2024-47554 as fixed in 2.14.0 and later.

The private build patch upgrades Bouncy Castle to 1.87 and Guava to 33.7.2-jre, and refreshes Commons IO and Gson. CI asserts the upgraded versions are actually resolved and rejects the old coordinates. The loader's separate Vector core catalog is also patched so every resolved Gson runtime is 2.15.0, not the core's upstream 2.14.0. The native build pins official Ninja 1.13.1 by SHA-256 and replaces the Ninja binary bundled with Android SDK CMake, because AGP selected that older 1.10.2 binary instead of PATH and LSPlant requires Ninja 1.11+ for C++20 modules. Android apksig 8.0.2 and JCommander 1.82 are retained for compatibility; the reviewed package sources did not show a direct advisory for these selected versions.

The `:manager` module is intentionally excluded. Its manifest declares broad package visibility, Internet/network-state, package install/delete, foreground service, boot receiver and notification permissions; its source also includes network-backed module-store dependencies and Shizuku integration. None of those manager features is needed for the integrated CLI patch path.

The dedicated CLI workflow prints the resolved dependency graphs for the patcher, APK library and loader modules before building. This remains a first-pass source/dependency audit; native Vector/LSPlant/Dobby code and transitive artifacts still require review and integrity pinning before a device release.

## Source-level MOCHI observations

- The MOCHI app manifest itself declares no Android permissions. It exposes only the launcher Activity and a settings provider. CI builds debug and non-debuggable release variants; only the release APK is approved for embedding in Instagram.
- The final merged APK currently includes one AndroidX-generated permission: `com.mochi.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. AndroidX declares it with `protectionLevel="signature"`; it is an app-private guard used to keep dynamic receivers non-exported on older Android versions. It does not grant network, media, contacts, camera, microphone, location, SMS, account, or device-control access. It does not trigger a user permission prompt.
- The provider's `call` method accepts one read-only settings method, checks the caller package and UID package list, and returns bounded visual parameters. Its general query/insert/update/delete surfaces are inert.
- DataStore stores only visual values such as blur, tint, transparency, and animation intensity.
- The adapter hooks Activity lifecycle methods and does not implement message APIs, account APIs, network APIs, accessibility services, camera/microphone capture, or input automation.
- The glass backdrop is rendered into an in-memory, surface-sized RenderNode for the navigation overlay. It is not written to storage or transmitted by the inspected code.
- The app manifest limits package visibility to the Instagram package query. Backup is disabled.

## CI privacy gate

The merged debug MOCHI APK is inspected after assembly. The build fails if any permission other than the exact AndroidX dynamic-receiver signature permission appears, and it verifies that this permission is declared with signature protection. The manifest also explicitly removes common network, camera, microphone, contacts, SMS, call-log, location, media/storage, package-query, overlay, boot and notification permissions if a dependency attempts to merge them.

A source scanner also rejects network clients, messaging/contact/camera/microphone/location/storage/clipboard APIs, accessibility or input automation, process execution, and analytics/tracking SDKs in MOCHI production code. The scan is deliberately strict and runs in CI.

These are guardrails, not proof that arbitrary future native code is safe. A new dependency or API must be reviewed before the gate is changed.

## Important process boundary

An Xposed module executes inside Instagram's process. That means the module technically shares the process's privileges and could access process memory if malicious code were written. The current MOCHI adapter source does not contain such code, but Android's permission system cannot sandbox a module away from its host process. This is why we will inspect every MOCHI source change and every loader/native dependency, and why no opaque module or unreviewed feature will be embedded.

## Audit limits and release gates

This is a source-level review of the repository revision above, not a guarantee of zero vulnerabilities. Before a modified Instagram APK is considered installable, the project still needs:
- a complete resolved dependency/SBOM review and dependency integrity pinning;
- review of the exact loader/core commits and all native code included in the patched APK;
- verification that the final merged MOCHI module has no sensitive permissions;
- verification of the patched APK's package ID, signing identity, module scope, embedded files, and permission diff using the safe patch wrapper;
- a clean CI build and runtime testing on the actual HONOR device.

Do not uninstall the official Instagram app until a tested patched APK is available and its installation path is confirmed. Uninstalling can remove local drafts and other on-device app data.
