# AC3 Launcher

A landscape, single-game Android launcher overlay built on top of **[GameNative](https://github.com/utkarshdalal/GameNative)** (pinned to commit `5e5103b20d92ba77490221592fa3bbcdd0bc09a7`).

> **Important package conflict notice:** This APK intentionally keeps `applicationId = app.gamenative` because native runtime paths inside GameNative depend on it. **It cannot be installed side by side with the official GameNative app.**

## What it does
- Opens directly to a landscape **Assassin's Creed III** screen (`AC3HomeActivity`) using `77742.jpg` as both launcher icon and hero banner—skipping the GameNative library and Steam QR login screen.
- Registers your chosen local folder (containing `AC3SP.exe`) directly with GameNative (`PrefManager.customGameManualFolders` + `CustomGameScanner.getOrGenerateGameId`) without copying game files. Requires **All files access** on Android 11+.
- Launches via GameNative's native `app.gamenative.LAUNCH_GAME` intent (`app_id` int extra, `game_source=CUSTOM_GAME`).
- Provides **Ubisoft Connect** sign-in via GameNative's `UbisoftOAuthActivity` and warns if Ubisoft loader DLLs are detected without signing in.
- Queries `BestConfigService` for GPU-matched settings and writes them to the container before launch; falls back to `1280x720` with a `30 FPS` cap when offline or unmatched.
- Provides a single **Safe mode** toggle (`1280x720`, `30 FPS` cap, defaults).
- Displays live connected gamepad status via Android `InputManager`.
- Patches `MainActivity.onEndProcess` to return to `AC3HomeActivity` when the game exits.

## What is NOT included
- No copyrighted *Assassin's Creed III* files (`AC3SP.exe`, assets, DLC, or cracks). You must supply your own legally owned PC copy.
- No guarantee that every AC3 retail/patched build runs standalone without Ubisoft Connect; builds lacking a GameNative Ubisoft install record may fail to launch or require Ubisoft sign-in.

## Building (GitHub Actions)
The workflow `.github/workflows/build-apk.yml` builds `:app:assembleModernRelease-signed` (ARM64, API 29+) and fails explicitly if signing secrets are missing.

Configure these four GitHub Repository Secrets (**Settings → Secrets and variables → Actions**):
- `KEYSTORE_BASE64` — base64-encoded JKS/PKCS12 keystore
- `KEYSTORE_PASSWORD` — keystore password
- `KEY_ALIAS` — signing key alias
- `KEY_PASSWORD` — signing key password

APK output path in CI: `upstream/app/build/outputs/apk/modern/release-signed/*.apk` (uploaded as artifact `AC3Launcher-arm64-release-signed`).

## Credits & License
- Engine & runtime: **[GameNative](https://github.com/utkarshdalal/GameNative)** by Utkarsh Dalal and contributors (GPL-3.0).
- License: **GPL-3.0** (see `LICENSE`).
- Disclaimer: Unofficial fan project. Not affiliated with Ubisoft or GameNative maintainers. *Assassin's Creed III* is a trademark of Ubisoft Entertainment.
