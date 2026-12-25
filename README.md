# SC CDN Finder — Android Alpha 0.2

Native Kotlin starter for Android 8+ (minSdk 26), targeting Android 15 / API 35.
The interface uses a colorful, playful game-tool aesthetic, with original UI elements and no copied Supercell logos or game artwork.

## Features in this alpha
- Select APK, XAPK or ZIP via Android Storage Access Framework.
- Stream ZIP entries and inspect DEX, SO, XML, JSON, TXT and config-like files without loading the entire archive into RAM.
- Find candidate HTTP(S) URLs and 32/40-character hexadecimal strings.
- Manually request `https://<cdn>/<fingerprint>/fingerprint.json`.
- GitHub Actions workflow builds a debug APK and publishes it as a downloadable workflow artifact. Pushing a `v*` tag also attaches the APK to a GitHub Release.

## Build APK on GitHub (no Android Studio required)
1. Create a new empty repository on GitHub.
2. Upload the **contents** of this project folder to the repository root (the `.github/workflows/android.yml` file must be at that path).
3. Open the repository's **Actions** tab and enable workflows if GitHub asks.
4. Choose **Android APK** → **Run workflow**.
5. When the run completes, open it and download **SC-CDN-Finder-debug** from Artifacts.
6. Extract the artifact ZIP; install `app-debug.apk` on the Android device. Android may ask you to allow installation from that file manager/browser.

Every push to `main`/`master` also triggers a build. To create a GitHub Release, push a tag such as `v0.2.0`; the workflow attaches the debug APK to that release.

## Local build
Requires JDK 17, Android SDK Platform 35, and Gradle 8.9:

```bash
gradle assembleDebug
```

## Current limitations
- Automatic Supercell game-server handshake / Fingerprint acquisition is not implemented yet. The supplied Python downloader's protocol must be ported and tested separately.
- URL strings found in an APK are candidates, not proof that they are live CDNs.
- The archive scanner is streaming and memory-conscious, but its current first version uses ZIP stream parsing; split APK sets and some uncommon archive variants may need separate handling.
- Fingerprint check is a manual HTTPS GET; asset queue, SHA-1 verification, patching and asset viewer are future work.

## Project layout
- `app/src/main/java/.../MainActivity.kt` — UI and current scanner/checker logic
- `.github/workflows/android.yml` — GitHub Actions build pipeline
