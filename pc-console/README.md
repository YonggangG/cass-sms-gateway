# Cass SMS PC Console

电脑端局域网 Web 控制台，用来连接手机上的 Cass SMS Gateway，并把短信收/发记录实时备份到本地 CSV。支持直接运行 Node.js，也支持 Docker / Portainer 部署。

## 功能

- 显示手机 Gateway 在线 / 离线状态
- 读取并选择手机 SIM/eSIM
- 从电脑网页发送短信
- 查看手机 Gateway 保存的收/发短信记录
- 后台定时同步记录，并增量写入本地 CSV

## Docker / Portainer 部署

镜像：

```text
ghcr.io/yonggangg/cass-sms-pc-console:latest
```

### 1. 准备手机端

1. 手机安装并打开 Cass SMS Gateway。
2. 授权短信 / SIM / 通知权限。
3. 启动局域网服务。
4. 复制手机界面显示的网页地址，例如：

```text
http://192.168.1.23:8080/?token=abc123
```

记下两部分：

- 手机地址：`http://192.168.1.23:8080`
- token：`abc123`

### 2. Portainer Stack

在 Portainer 里新建 Stack，粘贴下面内容。把 `CASS_PHONE_BASE_URL` 和 `CASS_TOKEN` 改成手机实际值：

```yaml
services:
  cass-sms-pc-console:
    image: ghcr.io/yonggangg/cass-sms-pc-console:latest
    container_name: cass-sms-pc-console
    restart: unless-stopped
    ports:
      - "3000:3000"
    environment:
      CASS_PHONE_BASE_URL: "http://192.168.1.23:8080"
      CASS_TOKEN: "PASTE_PHONE_TOKEN_HERE"
      CASS_SYNC_INTERVAL_MS: "3000"
      CASS_CSV_PATH: "/data/sms-records.csv"
    volumes:
      - cass-sms-data:/data

volumes:
  cass-sms-data:
```

部署后打开：

```text
http://运行 Docker 的电脑IP:3000
```

CSV 保存在 Docker volume：`cass-sms-data` 里的 `/data/sms-records.csv`。

### 3. Docker CLI 部署

```bash
docker run -d \
  --name cass-sms-pc-console \
  --restart unless-stopped \
  -p 3000:3000 \
  -e CASS_PHONE_BASE_URL="http://192.168.1.23:8080" \
  -e CASS_TOKEN="abc123" \
  -e CASS_SYNC_INTERVAL_MS="3000" \
  -v cass-sms-data:/data \
  ghcr.io/yonggangg/cass-sms-pc-console:latest
```

## 本地 Node.js 部署

```bash
cd pc-console
cp config.example.json config.json
```

编辑 `config.json`：

```json
{
  "phoneBaseUrl": "http://192.168.1.23:8080",
  "token": "abc123",
  "host": "0.0.0.0",
  "port": 3000,
  "syncIntervalMs": 3000,
  "csvPath": "./data/sms-records.csv"
}
```

启动：

```bash
node server.js
```

然后打开：

```text
http://localhost:3000
```

## 环境变量

Docker 部署优先使用环境变量；环境变量会覆盖 `config.json`。

| 环境变量 | 说明 | 默认值 |
| --- | --- | --- |
| `CASS_PHONE_BASE_URL` | 手机 Gateway 地址，不含 token | `http://192.168.1.23:8080` |
| `CASS_TOKEN` | 手机 Gateway token | 空 |
| `CASS_PORT` | 控制台端口 | `3000` |
| `CASS_SYNC_INTERVAL_MS` | 同步间隔 | `3000` |
| `CASS_CSV_PATH` | CSV 备份路径 | Docker 内为 `/data/sms-records.csv` |

## CSV 备份

字段：

```csv
id,timestamp_iso,timestamp_ms,direction,phone,text,subscriptionId,status
```

服务运行时会每 `CASS_SYNC_INTERVAL_MS` 毫秒同步一次手机记录，发现新记录就追加到 CSV。

## 构建镜像

```bash
cd pc-console
docker build -t ghcr.io/yonggangg/cass-sms-pc-console:latest .
```

推送镜像需要先登录 GHCR：

```bash
docker login ghcr.io

docker push ghcr.io/yonggangg/cass-sms-pc-console:latest
```

## 安全提醒

- 只在可信局域网使用，不要把手机端 `8080` 或电脑端 `3000` 暴露到公网。
- `CASS_TOKEN` 是手机控制 token，不要公开。
- CSV 会保存短信内容，注意 Docker volume / 本机文件权限。
