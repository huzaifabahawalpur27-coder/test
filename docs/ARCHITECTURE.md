# HyperOS Control Center — Architecture

## Product goals
A device-aware HyperOS utility suite for China and Global ROMs. It must explain compatibility, separate read-only inspection from privileged changes, and never imply a change succeeded until Android confirms it.

## Layers
1. **Compose UI** — Dashboard, Apps, Customization, Toolkit, Updates, Settings.
2. **Feature modules** — device profile, app inventory, app details, locale, AppOps, notifications, battery, display, update catalog.
3. **Domain contracts** — capability results, compatibility verdicts, operation preview/confirmation, execution result and rollback metadata.
4. **Platform adapters** — public Android APIs and settings intents; Shizuku UserService adapter for operations that need shell/system identity.
5. **Data** — Room/local preferences for device profile and favourites; remote signed/catalogued feature metadata later.

## Privilege boundary
- Default: read-only.
- Public Android APIs first.
- Shizuku permission is requested only when the user invokes a feature that needs it.
- Privileged actions require a preview, explicit confirmation, result verification, and rollback guidance.
- No silent debloating, package disabling, permission changes, data clearing, or secure-setting writes.
- Each operation declares required identity (app / shell / root), ROM/API compatibility, risk, verification and reversibility.

## Feature roadmap
### Foundation (current milestone)
- Device and ROM fingerprint.
- Installed-app inventory using PackageManager.
- Notification settings shortcuts.
- Display setting diagnostics where readable.
- Shizuku connection/permission status.
- Capability/unsupported-state UI.

### System tools
- Shizuku UserService with typed operations (no arbitrary shell textbox).
- App locale read/set.
- AppOps read-only first.
- Standby and battery diagnostics.
- Refresh-rate profiles where supported.

### HyperOS intelligence
- Version and security patch tracker.
- China/Global ROM feature matrix.
- Verified update/changelog feed.
- Feature catalog with minimum version, device family and evidence links.

### Customization
- Safe shortcuts and documented settings first.
- Privileged customization only after device-specific validation and reversible implementation.

## Compatibility model
Every feature reports one of: Supported, Limited, Unsupported, PermissionRequired, Unknown. The result includes Android API, HyperOS build/region, required privilege and an explanation. Never infer support solely from a device marketing name.

## Testing and release gates
- Gradle compile and lint.
- Unit tests for compatibility and command argument validation.
- Test on emulator plus Redmi K80 HyperOS China ROM.
- Verify no privileged operation occurs without confirmation.
- Debug APK for internal testing; signed release build only after test gates.
