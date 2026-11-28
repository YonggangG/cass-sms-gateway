# v0.1.4 validation — 2026-11-28

## Observed results

- `source ~/opt/android-build-env/env.sh; bash tests/run.sh`: PASS.
  Exercises bind failures/retry, recovery after listener closure, duplicate start,
  explicit stop, stop during retry, and closing an active waiting client.
  These are actual JVM socket tests, not Android lifecycle/device tests.
- `gradle --no-daemon assembleRelease`: BUILD SUCCESSFUL, including lintVitalRelease.
- `apksigner verify --verbose --print-certs`: v2 signature verified.
  Certificate SHA-256 matches the existing W-site v0.1.3 release:
  `068ef87156b8b968d72d977af975f2dc7b0e064ba6ac312ddaf8e9fc984b9ed6`.
  Existing local signing key retained (Android debug certificate, release variant non-debuggable).
- `aapt dump badging`: com.yuanbao.casssms, versionCode 5, versionName 0.1.4,
  min SDK 26 / target SDK 35. Special-use permission present, dataSync permission removed.
- `git diff --check`: passed.
- APK SHA-256: `d70a57c04848830ac992010fffb72c2eb9d007faaccbb6e7a127b23d392d766c`.
- Full `lintRelease` was also run: **not clean**, 5 errors / 10 warnings.
  All 5 errors concern the pre-existing SMS permission / implicit telephony
  hardware declaration for ChromeOS. Not changed in this phone-specific patch.
  Warnings include intentional persistent wake lock, synchronous enabled-state
  save, battery-exemption Play policy, and existing locale/API/UI/backup/icon issues.
  No baseline or suppression was added to disguise these findings.
- `adb devices`: no connected devices. No emulator/system image installed.
  Pixel 6a installation, SMS regression, Doze, process recreation, boot, and
  overnight endurance remain **unverified**. Do not label this device-proven.

## Delivery

W download page and main.html updated (62 dated cards checked newest-first).
Public HTTPS APK downloaded back successfully; SHA-256 matches the built APK.
GitHub publication is tracked in [v0.1.4 release notes](RELEASE-v0.1.4.md). No phone installation performed.

## Design checks

- The UI writes enabled/disabled intent before requesting a service start/stop.
  onStartCommand only reads it; a delayed start cannot overwrite a newer manual stop.
- One accept thread owns retries (5 seconds in production), avoiding overlapping
  bind threads. A closed or failed listener exits through try-with-resources.
- Client tasks are bounded; stop closes accepted sockets and interrupts workers.
- isRunning reflects actual bound socket state, not the tap of a UI button.
- Foreground notification/CPU wake lock lifetime is the service lifetime.
- Sticky recreation and boot/package restore honor the saved switch.
  No exact alarm, perpetual job, or force-stop bypass is installed.
- Restore receiver only accepts BOOT_COMPLETED/MY_PACKAGE_REPLACED and is not exported.
- Recovery does not retry an SMS send, preventing recovery-induced duplicate SMS.

## Pixel 6a acceptance checklist

1. Install over v0.1.3 without uninstalling. Confirm token and messages retained.
2. Open app, allow notifications/SMS permissions as needed.
3. Tap Allow continuous background operation and approve battery exemption.
4. Tap Start LAN service; open the URL from another trusted LAN device.
5. Send/receive one authorized test SMS; verify Chinese and English content.
6. Screen off, app backgrounded, keep Wi-Fi available; poll status from the PC
   for at least 8 hours (prefer 24). Record gaps without generating SMS.
7. Toggle Wi-Fi off/on; use new URL if DHCP changes the address.
8. With ADB, test non-force-stop process death; verify Android's sticky recreation.
   Do not use `am force-stop` as a sticky-service test.
9. Reboot and unlock once; previously enabled service should restore.
10. Tap Stop while running and while recovering; verify no restart, including
    after reboot. Start again for normal usage.
11. Test system Force stop separately: expect silence until reopening the app.
12. Collect `adb logcat -s CassLan ActivityManager AndroidRuntime` for failures;
    don't publish SMS/token-bearing logs.

## References

- https://developer.android.com/develop/background-work/services/fgs/timeout
- https://developer.android.com/develop/background-work/services/fgs/service-types#special-use

The old dataSync type is a strong explanation for an Android 15 six-hour stop,
but the user's Android version and logs were unavailable, so causality is not confirmed.

## Subsequent Android runtime capture

The published v0.1.4 APK was installed and launched successfully in a GitHub-hosted
Android 15 emulator. Chinese/English UI and an HTTP listener returning an unauthenticated
401 response were verified in [run 46161831007](https://github.com/YonggangG/cass-sms-gateway/actions/runs/46161831007).
See [screenshots](SCREENSHOTS.md). This adds emulator startup evidence only;
Pixel 6a hardware, SMS, reboot/process recovery and overnight operation remain unverified.
