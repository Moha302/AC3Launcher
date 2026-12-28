# AC3 Launcher for Android (Android Studio Project)

Kotlin + Jetpack Compose + NDK Vulkan probe launcher designed for **Assassin's Creed III** on Android (wrapping a Wine/Box64/DXVK container such as Winlator using your own legally owned game files).

## Open & Build in Android Studio
1. Extract `AC3Launcher.zip`.
2. Open **Android Studio** -> **Open** -> select the `AC3Launcher` folder.
3. Let Gradle sync (ensure **Android SDK 35**, **NDK**, and **CMake** are installed via *Tools -> SDK Manager -> SDK Tools*).
4. Run on a physical Snapdragon or MediaTek Android device (Android 8.0+ / API 26+).

## Key Modules
- `app/src/main/cpp/vulkan_probe.cpp`: Probes the real `VkPhysicalDeviceProperties` dynamically via `libvulkan.so` to detect Adreno vs Mali/Immortalis accurately.
- `HardwareOptimizer.kt`: Selects Turnip (Adreno) or Vortek/DXVK 1.10.3 (Mali/Immortalis) plus Box64 dynarec flags and resolution/FPS caps.
- `UniversalControllerManager.kt`: Normalizes Xbox, DualShock 4, DualSense, Switch Pro, Backbone/Kishi, generic HID gamepads, keyboard/mouse, and hot-plugging into a unified XInput-compatible `GamepadState`.
- `Assassin3ConfigPatcher.kt`: Generates/patches `Assassin3.ini` and container environment variables for smooth frame pacing and shader caching.
- `ui/TouchOverlay.kt`: Customizable on-screen virtual controls for devices without a physical gamepad.
