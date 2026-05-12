# Cass SMS Gateway

Cass SMS Gateway is a lightweight Android LAN SMS gateway MVP for Pixel 7.

The phone runs a local HTTP server. Devices on the same trusted Wi‑Fi/LAN can open the phone's web page or API to send SMS messages and view recently received SMS messages saved by the app.

> **Security warning:** This app controls SMS sending. Use it only on a trusted private LAN. Do **not** expose the current version directly to the public Internet.

## Download

Latest release APK:

- [Cass SMS Gateway v0.1.3 release](https://github.com/YonggangG/cass-sms-gateway/releases/tag/v0.1.3)
- Direct APK: [cass-sms-gateway-0.1.3-release.apk](https://github.com/YonggangG/cass-sms-gateway/releases/download/v0.1.3/cass-sms-gateway-0.1.3-release.apk)

Package name:

```text
com.yuanbao.casssms
```

Current version:

```text
0.1.3 / versionCode 4
```

## Features

- Starts a local HTTP server on the phone: `http://PHONE_LAN_IP:8080`
- Web UI for sending SMS
- Web UI for viewing recent SMS messages received after app installation/authorization
- Multi SIM/eSIM support through Android `SubscriptionManager`
- Lets the user choose `subscriptionId` when sending SMS
- No cloud server
- Simple token protection: a random token is generated on first run and shown in the phone UI as part of the full web address
- Android SMS permission helper: includes a “Set as default SMS app” entry to work around Pixel/Android SMS permission restrictions
- Phone UI shows LAN service running/stopped state
- Phone UI supports long-press selection and one-tap copy for the web URL
- Includes SMS/MMS receiver, SENDTO activity, and RESPOND_VIA_MESSAGE service declarations required for default SMS app eligibility
- Release variant build: locally signed and non-debuggable
- Chinese / English bilingual UI in both the Android app and the LAN Web Server page

## Permissions

- `SEND_SMS`: send SMS messages
- `RECEIVE_SMS`: receive new SMS broadcasts
- `READ_SMS`: reserved for future inbox/history reading; current MVP mainly stores newly received SMS after app authorization
- `READ_PHONE_STATE`: read SIM/eSIM subscription information
- `INTERNET` / `ACCESS_WIFI_STATE`: provide the LAN HTTP service and show the local IP address
- `FOREGROUND_SERVICE` / `POST_NOTIFICATIONS`: keep the service running and show a foreground notification

## How to use

1. Install the APK on the Android phone.
2. Open **Cass SMS Gateway**.
3. Tap **English UI** if you want the phone UI in English. Tap **中文界面** to switch back to Chinese.
4. Tap **Grant SMS / SIM / notification permissions**.
5. If Android does not allow SMS permissions, tap **Set as default SMS app** first, temporarily set Cass SMS Gateway as the default SMS app, then return and grant permissions.
6. Tap **Start LAN service**.
7. Tap **Copy web address**, or long-press/select the URL shown in the phone UI.
8. Open the URL from a PC/browser on the same Wi‑Fi/LAN, for example:

```text
http://192.168.1.23:8080/?token=<token-shown-on-phone>
```

The web page defaults to the browser language and also includes a Chinese / English switch.


## PC Web Console

A LAN PC-side web console is available in:

```text
pc-console/
```

It connects to the phone Gateway, shows gateway status, lists SIM/eSIM choices, sends SMS, displays message history, and incrementally backs up new message records to a local CSV file. See `pc-console/README.md` for deployment. Docker / Portainer is supported with image target `ghcr.io/yonggangg/cass-sms-pc-console:latest`.

## API

### Send SMS

```bash
curl -X POST 'http://PHONE_IP:8080/api/send?token=TOKEN' \
  -H 'Content-Type: application/json' \
  -d '{"to":"+15551234567","text":"hello","subscriptionId":1}'
```

### Read recent messages

```bash
curl 'http://PHONE_IP:8080/api/messages?token=TOKEN'
```

### Read status and SIM/eSIM list

```bash
curl 'http://PHONE_IP:8080/api/status?token=TOKEN'
```

## Build locally

This project uses a minimal Android Gradle setup.

```bash
cd cass-sms-gateway
source ~/opt/android-build-env/env.sh
gradle --no-daemon assembleRelease
```

Release APK output:

```text
app/build/outputs/apk/release/app-release.apk
```

Verification commands used for v0.1.3:

```bash
~/Android/Sdk/build-tools/35.0.0/apksigner verify --verbose app/build/outputs/apk/release/app-release.apk
~/Android/Sdk/build-tools/35.0.0/aapt dump badging app/build/outputs/apk/release/app-release.apk
```

## Real-device test status

### 2026-05-11 / v0.1.2 / Pixel 7

- SMS permissions can now be enabled.
- Sending and receiving SMS from the phone's local browser was tested successfully.
- Accessing the phone web page from another LAN device still needs broader testing.

### 2026-05-11 / v0.1.3

- Built successfully as a release APK.
- APK signature verified with APK Signature Scheme v2.
- `aapt dump badging` confirmed package, SDK, permissions, and version metadata.
- Added bilingual Chinese / English UI for the Android app and the LAN web page.

## Current limitations

- This is still an MVP. Use only in trusted LAN environments.
- Do not port-forward or expose the current version directly to the public Internet.
- MMS, cloud relay, multi-user accounts, audit logs, and rate limiting are not implemented.
- Full historical inbox reading is not implemented yet; the current UI mainly displays SMS messages received and stored after the app is installed and authorized.
- Android vendor battery optimization may interrupt long-running background behavior. If needed, exclude the app from battery optimization.
- To unlock SMS permission restrictions during testing, Android may require temporarily setting Cass SMS Gateway as the default SMS app. You can switch back to Google Messages after testing.

## Changelog

### 0.1.3

- Added Chinese / English UI switch in the Android app.
- Saved the Android UI language choice in app preferences.
- Added Chinese / English UI switch in the LAN Web Server page.
- Web UI defaults to browser language and saves the choice in `localStorage`.
- Added bilingual text to the compose placeholder activity and foreground service notification.

### 0.1.2

- Completed/adjusted manifest entries required by Android default SMS app rules:
  - `SMS_DELIVER`
  - `WAP_PUSH_DELIVER`
  - `ACTION_SENDTO`
  - `ACTION_RESPOND_VIA_MESSAGE`
- Added `RECEIVE_MMS` and `RECEIVE_WAP_PUSH` permissions.
- Added an **Open app system settings** button to help with Android restricted settings / permission pages.
- Switched the published APK to a locally signed, non-debuggable release variant.

### 0.1.1

- Added default SMS app role request entry to handle Pixel/Android SMS permission restrictions.
- Added manifest components required for default SMS app eligibility.
- Phone UI buttons now show service running/stopped state.
- Web address and help text are selectable, and a **Copy web address** button was added.

## License

No license has been selected yet. All rights reserved unless a license is added later.
