# AC3 Launcher (Standalone Android Build)

Custom Android launcher front-end packaged on top of the open-source [Winlator](https://github.com/brunodev85/winlator-app) engine (`com.winlator`) for running legally owned PC copies of *Assassin's Creed III* on Android (`arm64-v8a`).

> **Legal & Trademarks Disclaimer:** This project is an independent, unofficial community tool and is **not** affiliated with, endorsed by, or sponsored by Ubisoft Entertainment or the Winlator project. *Assassin's Creed* and *Assassin's Creed III* are trademarks of Ubisoft Entertainment. No copyrighted game files, binaries, or Ubisoft assets are included or distributed in this repository — users must supply their own legally purchased PC installation (`AC3SP.exe`).

## Package ID Compatibility (`com.winlator`)

This build intentionally retains `applicationId = "com.winlator"`. Upstream `winlator-app` and its pre-compiled `imagefs` / native components contain hardcoded references to `/data/data/com.winlator`. Performing a partial package ID migration breaks RootFS extraction, Wine prefix resolution, and native IPC. Because of this, **AC3 Launcher cannot be installed side-by-side with another `com.winlator` APK** on the same device.

## Features

- Dedicated `AC3HomeActivity` landing screen (landscape, density-independent `dp` layout, scrollable panels).
- Hardware-aware GPU detection (regex-parsed Adreno model vs. Mali/Immortalis) with safe fallback profiles and EGL cleanup.
- Safe RootFS installation lifecycle with duplicate-install/launch guards and free-space verification.
- Game directory picker via Android Storage Access Framework (`OpenDocumentTree`), including `AC3SP.exe` verification (case-insensitive) and external SD card path resolution where Android permits.
- Android 11+ (`MANAGE_EXTERNAL_STORAGE`) and Android 8–10 (`READ/WRITE_EXTERNAL_STORAGE`) storage permission handling.
- Live hardware controller (manette) detection via `InputManager.InputDeviceListener`.
- Discoverable **Engine Settings** button (Winlator container manager fallback).

## Installation & Setup

1. Download the signed APK artifact from GitHub Actions (`AC3Launcher-release-apk` when release signing secrets are configured, or `AC3Launcher-debug-apk` for unsigned/CI builds).
2. Enable **Install unknown apps** for your browser or file manager and install the APK (`arm64-v8a`, Android 8.0+ / API 26+).
3. On first launch, grant storage access when prompted (on Android 11+, enable **All files access** for AC3 Launcher so the Wine runtime can read your game folder).
4. Tap **Browse Game Folder** and select the folder containing `AC3SP.exe`.
5. Choose a frame rate cap (`30`, `45`, or `60` FPS) and tap **Play Assassin's Creed III**.
   - First run extracts the bundled RootFS (~150 MB+); ensure at least **1.5 GB** of free internal storage.

## Troubleshooting

- **RootFS installation fails or stalls:** Confirm at least 1.5 GB free internal storage, force-stop the app, reopen it, and tap Play again.
- **`AC3SP.exe` not found:** Ensure you picked the exact folder containing `AC3SP.exe` (not a parent folder). On Android 11+, confirm **All files access** is enabled.
- **External SD card game folder:** Direct `File` paths are resolved from `/storage/<VOLUME-ID>/...` when readable; if Android scoped storage blocks direct Wine access, move the game folder to internal storage (`/sdcard/Games/AC3`).
- **Black screen or crash on boot:** Confirm the **Did the game exit unexpectedly?** prompt or switch to a safer profile (lowers resolution to `800x600`, sets Box64 to `STABILITY`, and toggles driver safely on Adreno devices).
- **Controller not detected:** Pair via Bluetooth or connect over USB-C OTG; the manette status updates live on the home screen.

## Building & Release Signing (GitHub Actions)

CI builds automatically on pushes to `main` and `fix/audit-and-hardening` (and via manual `workflow_dispatch`).

To produce a **persistently signed Release APK** (required for in-place app updates across builds), configure these **repository secrets** in **Settings → Secrets and variables → Actions**:

- `KEYSTORE_BASE64`: Base64-encoded PKCS12/JKS keystore (`base64 -w0 release.jks`).
- `KEYSTORE_PASSWORD`: Keystore password.
- `KEY_ALIAS`: Signing key alias.
- `KEY_PASSWORD`: Signing key password.

Never commit `.jks` / `.keystore` files or plaintext passwords to the repository.

If those secrets are **not** configured, CI still compiles, tests, lints, and verifies the build, and clearly labels the artifact as a **debug** APK (never mislabeled as a production release APK).

## Third-Party Licenses & Attribution

- **Winlator / `winlator-app`:** Licensed under **LGPL-2.1** — [brunodev85/winlator](https://github.com/brunodev85/winlator) and [brunodev85/winlator-app](https://github.com/brunodev85/winlator-app).
- **Wine:** LGPL-2.1+ ([winehq.org](https://www.winehq.org/))
- **Box64 / Box86:** MIT ([ptitseb/box64](https://github.com/ptitseb/box64))
- **DXVK:** zlib/libpng ([doitsujin/dxvk](https://github.com/doitsujin/dxvk))
- **Mesa (Turnip / VirGL):** MIT ([mesa3d.org](https://www.mesa3d.org/))
- **VKD3D:** LGPL-2.1+
