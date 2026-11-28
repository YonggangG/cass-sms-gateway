# README runtime screenshots

The English and Chinese README use the corresponding language from the actual
v0.1.4 Android app, not generated mockups.

## Reproduce

1. Run the manually dispatched `README runtime screenshots` workflow in GitHub Actions.
2. It downloads the published v0.1.4 APK and checks SHA-256
   `d70a57c04848830ac992010fffb72c2eb9d007faaccbb6e7a127b23d392d766c`.
3. The runner boots an Android 15 / API 35 Google APIs x86_64 emulator with a
   Pixel 6 profile, 1080 × 2400 display, 320 dpi and default font scaling.
4. `tests/capture_readme.py` installs the APK and grants notification permission,
   launches the app, taps Start, and confirms the HTTP listener returns 401
   without a token. It captures Chinese, switches the real UI to English,
   captures English, then stops the service.
5. Download the `cass-sms-v0.1.4-runtime-screenshots` artifact. Inspect both PNGs
   before copying them into `docs/images/` and publishing README links.
   Android themes may uppercase button labels; verify English labels case-insensitively.
6. Use `android-en.png` only in README.md and `android-zh-CN.png` only in
   README.zh-CN.md. Keep captions explicit about emulator provenance.

No real SIM, SMS data or sending is used. The displayed token belongs only to a
disposable terminated emulator, never a live phone. These images demonstrate
app startup, UI language and a serving LAN listener; they do not establish
real-phone SMS functionality, reboot restoration or long-duration reliability.
The published APK and v0.1.4 tag are unchanged by screenshot/documentation work.

## Verified capture

- Successful run: https://github.com/YonggangG/cass-sms-gateway/actions/runs/46161831007
- Captured the released APK on 2026-11-28. Both 1080 × 2400 PNGs were visually inspected:
  English/Chinese labels match, running state and address are visible, and no SMS records are shown.
- Images are unretouched. Android 15 draws status-bar icons over part of the top title
  in this version; the screenshots preserve that real UI limitation rather than hiding it.
- SMS permissions and battery exemption are not granted in this disposable capture;
  this is not a screenshot of a fully configured production gateway.
