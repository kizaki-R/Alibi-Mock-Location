# Changelog

All notable changes to **Alibi Mock Location** are documented in this file.

## [1.0.0] - 2026-11-27

### Added
- Pure Modern Xposed API 101+ (`libxposed` API 101.0.1 / service 101.0.0) module architecture targeting Android 9–16+ (API 28–36+).
- Independent, live-synced `RemotePreferences` toggles:
  - Hide `Location.isMock()` / `Location.isFromMockProvider()` flags and strip mock extras.
  - Hide `Settings.Secure` (`mock_location`) and `AppOpsManager` (`android:mock_location`) states.
  - Hide `ACCESS_MOCK_LOCATION` permission declarations in `PackageManager` scans.
  - Optional toggle to hide Developer Options (`development_settings_enabled`) and ADB (`adb_enabled` / `adb_wifi_enabled`).
  - Verbose debug logging under logcat tag `AlibiML`.
- Material 3 Day/Night Edge-to-Edge UI with inline Auto / 繁體中文 / 简体中文 / English dropdown switcher, dynamic `XposedService` hero card, built-in Self-Check card, and footer pills.
