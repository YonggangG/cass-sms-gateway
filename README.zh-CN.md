# Cass SMS Gateway

[English](README.md) | 简体中文

Pixel 6a / Pixel 7 局域网短信网关 MVP。手机运行一个本地 HTTP 服务，局域网 PC 可以通过手机网页/API 发送短信并查看安装后收到的短信。

## 应用运行截图

<img src="docs/images/android-zh-CN.png" alt="Cass SMS Gateway v0.1.4 中文运行界面，局域网服务已启动" width="360" />

已发布的 v0.1.4 APK 在 Android 15 模拟器（Pixel 6 配置）中的真实中文界面截图。
没有真实短信数据，图中 token 仅属于已结束的一次性模拟器，不是实际手机凭据。
截图证明界面和服务启动，不代表 Pixel 6a 长时间稳定性测试。
[截图方法和成功运行记录](docs/SCREENSHOTS.md)。

## APK

- [GitHub Release v0.1.4](https://github.com/YonggangG/cass-sms-gateway/releases/tag/v0.1.4)
- [下载 release APK](https://github.com/YonggangG/cass-sms-gateway/releases/download/v0.1.4/cass-sms-gateway-0.1.4-release.apk)
- [SHA-256 校验文件](https://github.com/YonggangG/cass-sms-gateway/releases/download/v0.1.4/SHA256SUMS.txt)

[0.1.4 下载页](https://w.claw.holocat.com/cass-sms-gateway.html) · [APK 直链](https://w.claw.holocat.com/downloads/cass-sms-gateway-0.1.4-release.apk)

Release APK:

```text
app/build/outputs/apk/release/app-release.apk
```

包名：`com.yuanbao.casssms`

当前版本：`0.1.4` / `versionCode 5`

## 功能

- 手机端开启 `http://手机局域网IP:8080`
- 网页发送短信
- 网页查看最近短信（应用安装并授权后收到的 SMS）
- 支持多 SIM/eSIM：通过 Android `SubscriptionManager` 读取 active subscriptions，发送时选择 `subscriptionId`
- 无云服务器
- 简单 token 保护：首次运行生成随机 token，手机界面显示完整访问地址
- Android SMS 权限限制处理：提供“设为默认短信应用”入口，用于解除 Pixel/Android 对短信权限的限制
- 手机主界面显示局域网服务已启动/已停止状态
- 手机主界面的网页地址可长按选择，并提供“复制网页地址”按钮
- 补齐 Android 默认短信应用资格所需的 SMS/MMS receiver、SENDTO activity、RESPOND_VIA_MESSAGE service 声明
- 发布包改为 release variant（本地签名、非 debuggable），减少 debug APK 对系统信任判断的干扰
- APK 主界面和局域网 Web Server 页面支持中文 / English 双语界面切换

## 权限

- `SEND_SMS`：发送短信
- `RECEIVE_SMS`：接收新短信广播
- `READ_SMS`：预留给历史短信读取；当前 MVP 主要保存安装后收到的短信
- `READ_PHONE_STATE`：读取 SIM/eSIM subscription 信息
- `INTERNET` / `ACCESS_WIFI_STATE`：提供局域网 HTTP 服务并显示本机 IP
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` / `POST_NOTIFICATIONS`：用户启用的常驻 LAN 前台服务和通知
- `WAKE_LOCK`：开启时保持 CPU 可用，停止时释放
- `RECEIVE_BOOT_COMPLETED`：开机后恢复此前已启用的服务
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`：由用户同意的电池优化豁免请求

## 使用方法

1. 安装 APK。
2. 打开 **Cass SMS Gateway**。
3. 点击“授权短信 / SIM / 通知权限”。
4. 如果 Android 设置里显示 SMS 权限不允许打开，先点击“设为默认短信应用（解除 SMS 权限限制）”，临时把 Cass SMS Gateway 设为默认短信应用，再返回授权。
5. 点“允许持续后台运行”，同意系统电池优化豁免提示，再点“启动局域网服务”。
6. 点“复制网页地址”，或长按选择网页地址。
7. 在同一 Wi‑Fi/LAN 的 PC 浏览器打开手机界面显示的地址，例如：

```text
http://192.168.1.23:8080/?token=<手机显示的token>
```


## PC 端 Web 控制台

新增电脑端控制台位于：

```text
pc-console/
```

用途：在局域网另一台电脑上打开网页，连接手机 Cass SMS Gateway，实现：

- 显示手机 Gateway 在线 / 离线状态
- 选择 SIM/eSIM
- 发送短信
- 查看收/发短信记录
- 后台定时同步，并把新增记录备份到本地 CSV：`pc-console/data/sms-records.csv`

部署方法见：`pc-console/README.md`。支持 Docker / Portainer，镜像目标为 `ghcr.io/yonggangg/cass-sms-pc-console:latest`。

## API

发送短信：

```bash
curl -X POST 'http://PHONE_IP:8080/api/send?token=TOKEN' \
  -H 'Content-Type: application/json' \
  -d '{"to":"+15551234567","text":"hello","subscriptionId":1}'
```

读取最近短信：

```bash
curl 'http://PHONE_IP:8080/api/messages?token=TOKEN'
```

状态和 SIM 列表：

```bash
curl 'http://PHONE_IP:8080/api/status?token=TOKEN'
```


## 本机编译

```bash
source ~/opt/android-build-env/env.sh
bash tests/run.sh
gradle --no-daemon assembleRelease
```

输出：`app/build/outputs/apk/release/app-release.apk`。构建需要 Android SDK 35、JDK 17、Gradle 8.7；本地签名配置沿用 `~/.android/debug.keystore`，其他机器新生成的密钥不能覆盖现有安装。

## 真机测试状态

### 2026-11-28 / 0.1.4

- release 编译、6 项本机 socket/恢复测试、签名和版本元数据校验通过。
- 签名与既有 0.1.3 APK 一致，升级请覆盖安装，不要先卸载。
- 完整 lint 仍有 5 项既有 ChromeOS/电话硬件声明错误及 10 项警告，见 [验证记录](docs/VALIDATION.md)。
- Pixel 6a 未连接：安装、短信回归、进程/重启恢复和 8–24 小时锁屏运行尚待真机验证。


### 2026-05-11 / 0.1.2 / Pixel 7

- SMS 权限现在可以打开。
- 手机本机浏览器访问本地网页后，可以发送和接收短信。
- 局域网其它机器访问手机网页尚未测试。

## 当前限制

- release variant、非 debuggable，沿用本地 Android debug 证书签名，与旧版一致；不是 Play Store 正式分发签名。
- 只建议在可信局域网使用；不要端口映射到公网。
- 目前不做 MMS、不做云中继、不做多用户账号。
- 收件箱历史读取尚未实现完整 UI；当前显示应用运行后接收到并保存的短信。
- Android 厂商省电策略可能影响后台长期运行，必要时把应用加入电池优化白名单。
- 为了解除 SMS 权限限制，测试时可能需要临时设为默认短信应用；测试后可切回 Google Messages。

## 变更记录

### 0.1.4

- 修正常驻前台服务类型，保存启停状态，支持 sticky/开机/更新恢复。
- 监听异常或端口绑定失败每 5 秒重试；完善资源释放和真实状态显示。
- 增加电池优化豁免入口、客户端资源限制和本机恢复测试。


### 0.1.1

- 增加默认短信应用角色申请入口，处理 Pixel/Android 中 SMS 权限不可打开的问题。
- 增加默认短信应用所需的 manifest 组件声明。
- 手机界面按钮现在显示服务已启动/已停止状态。
- 网页地址和说明文字支持选择复制，并新增“复制网页地址”按钮。

### 0.1.2

- 按 Android 官方默认短信应用要求补齐/调整 manifest：`SMS_DELIVER`、`WAP_PUSH_DELIVER`、`ACTION_SENDTO`、`ACTION_RESPOND_VIA_MESSAGE`。
- 增加 `RECEIVE_MMS`、`RECEIVE_WAP_PUSH` 权限声明。
- 增加“打开本应用系统设置”按钮，方便处理 Android 的 restricted settings / 权限页。
- 发布 APK 改为 release variant，本地签名但非 debuggable。

### 0.1.3

- APK 主界面新增中文 / English UI 切换按钮，并保存用户选择。
- 局域网 Web Server 页面新增中文 / English UI 切换按钮，默认跟随浏览器语言并保存到 localStorage。
- 默认短信撰写占位页和前台服务通知补充双语提示。

## 0.1.4 常驻运行与自动恢复

- 点击启动后记住开关；端口绑定失败或监听异常后每 5 秒重试。成功监听后才显示“已启动”。
- 常驻 LAN 网关改用带用途声明的 `specialUse` 前台服务。旧版 `dataSync` 在 Android 15 / target 35 上受后台累计 6 小时/24 小时限制，与数小时后停止相符，但没有 Pixel 6a 日志，不能确认唯一原因。
- 进程被回收时由 Android 的 `START_STICKY` 恢复；重启解锁后、应用更新后、重新打开界面时，仅恢复之前已开启的服务。系统决定恢复时间，不保证立即恢复。
- 点击“停止服务”保存关闭状态，关闭监听和客户端、线程池、CPU 唤醒锁，不会自动重启。
- 安装后点“允许持续后台运行（电池优化豁免）”，同意系统提示，保持 Wi-Fi，建议接电。常驻 CPU 唤醒锁会增加耗电。
- 系统强行停止、Active apps 的停止操作、电池限制或断网仍可能中断，强行停止后需重新打开应用；不承诺绕过 Android 限制。Wi-Fi/IP 改变后使用新的网页地址。
- 客户端读取超时 15 秒，最多 16 个工作线程，请求体分配最多 64 KiB；自动恢复不会重发短信。
- 覆盖安装，不要先卸载，以保留 token、短信记录和语言。旧版未保存开关，首次升级后需要打开应用并点一次启动。覆盖安装要求安装包签名一致。
- 本版为侧载包；将来发布 Play Store 需审查特殊用途和电池豁免政策。

测试方法与真机待验项见 [docs/VALIDATION.md](docs/VALIDATION.md)。
