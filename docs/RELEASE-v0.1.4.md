# Cass SMS Gateway v0.1.4

## English

Continuous LAN service reliability update for Pixel 6a / Pixel 7.

- Replace finite dataSync foreground-service classification with a declared specialUse continuous LAN gateway.
- Automatically retry failed/interrupted listener binding every 5 seconds.
- Persist enabled state; support Android sticky recreation and boot/package-update restore.
- Manual Stop disables restoration and releases listener, clients, workers and CPU wake lock.
- Add battery-exemption control, accurate running/recovering state, bounded client workers and socket read timeout.
- Update English and Chinese README with installation, upgrade and limitations.

Install over the old APK without uninstalling, allow continuous background operation, then tap Start LAN service once. Keep Wi-Fi connected; plugged-in use is recommended. Android Force stop requires reopening the app; recovery timing is controlled by Android.

Validation: release build, six JVM socket/recovery checks, v2 signature and metadata passed. Certificate matches v0.1.3. Full lint retains five existing ChromeOS/telephony errors and ten warnings. Pixel 6a installation, SMS regression and 8–24 hour endurance are not yet device-tested.

## 中文

面向 Pixel 6a / Pixel 7 的 LAN 常驻稳定性更新：

- 修正服务类型，避免将常驻网关当成有时限的 dataSync。
- 监听异常或端口绑定失败每 5 秒自动重试。
- 保存启停状态，支持系统 sticky 恢复及开机、更新后恢复。
- 手动停止不会自动重启，并释放连接、线程和 CPU 唤醒锁。
- 新增电池优化豁免入口、真实状态显示及客户端资源限制。
- 同步中英文 README 的升级、使用说明和限制。

直接覆盖安装，不要卸载；允许持续后台运行后点一次 Start LAN service。建议插电并保持 Wi-Fi。系统强行停止后需要重新打开应用，恢复时间由 Android 决定。

已通过 release 编译、6 项 JVM 恢复测试、签名及版本验证，签名与 0.1.3 相同。完整 lint 仍有 5 项旧有 ChromeOS/电话硬件声明错误及 10 项警告；Pixel 6a 真机安装、短信回归、8–24 小时锁屏运行仍待验证。

## Publish manifest

- Source: repository main, tagged v0.1.4 after documentation commit.
- Assets: cass-sms-gateway-0.1.4-release.apk; SHA256SUMS.txt.
- APK SHA-256: d70a57c04848830ac992010fffb72c2eb9d007faaccbb6e7a127b23d392d766c.
- APK: com.yuanbao.casssms / versionCode 5 / min SDK 26 / target SDK 35.
- APK is a non-debuggable release variant using the existing local signing certificate.
- APK binaries stay in release assets, not Git history.
