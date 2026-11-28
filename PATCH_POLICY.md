# Safe Instagram patch policy

The only approved patch mode for MOCHI is the integrated, manager-free LSPatch CLI.

The wrapper `scripts/patch-instagram-safe.sh` requires:
- the exact pinned LSPatch CLI JAR;
- the non-debuggable MOCHI release APK (`com.mochi.app`);
- Instagram's original base APK first, followed by any required split APKs.

It invokes LSPatch with `--sigbypasslv 0 --embed <MOCHI.apk>` and does not enable manager mode, signature bypass, debug mode, dex injection, extra permissions, cleartext traffic, DocumentsProvider, GMS redirection or fake signatures.

The wrapper then verifies each output against its original:
- package ID remains `com.instagram.android`;
- no Android permission is added;
- debuggable state and `usesCleartextTraffic` remain unchanged;
- the base APK contains exactly one embedded module, `com.mochi.app`;
- the loader config has manager disabled, signature bypass level 0, no added permissions, no DocumentsProvider, no GMS redirection and no fake signature.

A failed check means the patched APK must not be installed. The wrapper is not a substitute for reviewing the exact source and testing on the HONOR device.
