# HyperOS Control Center

A dark-themed native Android utility dashboard for Xiaomi HyperOS devices, with optional Shizuku integration.

## Target setup
- Redmi K80 / HyperOS China ROM (best-effort compatibility; Xiaomi may restrict individual commands)
- Shizuku 13.5 or newer
- Android 8.0+ (minSdk 26)

## Included
- Shizuku binder and permission status
- User-app and all-package inventory
- App label and package name search
- Per-app locale inspection and confirmed locale override
- Per-app AppOps inspection
- Package version/install metadata inspection
- Per-app notification settings shortcut
- Display refresh-rate setting inspection
- App standby inspection
- App management shortcut
- Shell identity diagnostic
- Dark premium Compose interface

## Safety
Read-only inspection is the default. Setting an app locale requires explicit confirmation. The app does not uninstall, disable, freeze, clear data, or alter system packages. Locale overrides cannot add translations absent from an app's resources.

## Build
Requires JDK 17, Android SDK platform 35, build-tools 35.0.0, and Gradle 8.9.
Run: gradle --no-daemon assembleDebug
APK: app/build/outputs/apk/debug/app-debug.apk

The GitHub Actions workflow builds a debug APK on push or manual dispatch and uploads it as an artifact.

## Install
1. Install app-debug.apk on Redmi K80.
2. Start Shizuku.
3. Open this app and tap Check / authorize Shizuku.
4. Approve the request in Shizuku.
5. Use Apps and Tools to inspect device settings.

Initial implementation; not a certified Xiaomi utility and not affiliated with Xiaomi or Shizuku.
