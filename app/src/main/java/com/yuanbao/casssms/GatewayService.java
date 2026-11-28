package com.yuanbao.casssms;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.IBinder;
import android.telephony.SmsManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import android.os.PowerManager;
import android.util.Log;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class GatewayService extends Service {
    private static final int PORT = 8080;
    private static volatile LanServer activeServer;
    private LanServer server;
    private PowerManager.WakeLock wakeLock;
    private static final String KEY_ENABLED = "lan_enabled";

    public static boolean isEnabled(android.content.Context context) {
        return SmsStore.prefs(context).getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(android.content.Context context, boolean enabled) {
        // Persist before stopping so a process death cannot resurrect a manual stop.
        SmsStore.prefs(context).edit().putBoolean(KEY_ENABLED, enabled).commit();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Read durable intent, including for queued starts after a manual stop.
        if (!isEnabled(this)) {
            stopServer();
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return START_NOT_STICKY;
        }
        startForeground(42, notification());
        if (server == null) {
            PowerManager pm = getSystemService(PowerManager.class);
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "casssms:lan");
            wakeLock.acquire(); // User-enabled dedicated gateway; released on stop/destroy.
            server = new LanServer(PORT, 5000, this::handle,
                    e -> Log.w("CassLan", "LAN failure; listener retries in 5 seconds", e));
            activeServer = server;
            server.start();
        }
        return START_STICKY;
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    public static boolean isRunning() {
        LanServer current = activeServer;
        return current != null && current.isListening();
    }

    private void stopServer() {
        if (server != null) {
            server.close();
            if (activeServer == server) activeServer = null;
            server = null;
        }
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        wakeLock = null;
    }

    @Override public void onDestroy() {
        stopServer();
        super.onDestroy();
    }

    private Notification notification() {
        String channelId = "cass_sms_gateway";
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(channelId, "Cass SMS Gateway", NotificationManager.IMPORTANCE_LOW));
        }
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 1, open, PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, channelId)
                .setContentTitle("Cass SMS Gateway 正在运行 / Running")
                .setContentText("局域网端口 8080 / LAN port 8080，点击查看地址和 token / tap for URL and token")
                .setSmallIcon(android.R.drawable.stat_sys_upload_done)
                .setOngoing(true)
                .setContentIntent(pi)
                .build();
    }

    private void handle(Socket socket) {
        try (Socket s = socket) {
            BufferedReader br = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            String request = br.readLine();
            if (request == null) return;
            String[] parts = request.split(" ");
            String method = parts.length > 0 ? parts[0] : "GET";
            String fullPath = parts.length > 1 ? parts[1] : "/";
            int contentLength = 0;
            String line;
            while ((line = br.readLine()) != null && line.length() > 0) {
                String lower = line.toLowerCase();
                if (lower.startsWith("content-length:")) {
                    contentLength = Integer.parseInt(line.substring(15).trim());
                }
            }
            if (contentLength < 0 || contentLength > 65536) {
                respond(s, 413, "application/json", "{\"error\":\"body_too_large\"}");
                return;
            }
            char[] bodyChars = new char[contentLength];
            int read = 0;
            while (read < contentLength) {
                int n = br.read(bodyChars, read, contentLength - read);
                if (n < 0) break;
                read += n;
            }
            String body = new String(bodyChars, 0, read);

            if (!authorized(fullPath)) {
                respond(s, 401, "application/json", "{\"error\":\"unauthorized\"}");
                return;
            }

            String path = fullPath.split("\\?", 2)[0];
            if ("GET".equals(method) && "/".equals(path)) {
                respond(s, 200, "text/html; charset=utf-8", html());
            } else if ("GET".equals(method) && "/api/status".equals(path)) {
                respond(s, 200, "application/json", status().toString());
            } else if ("GET".equals(method) && "/api/messages".equals(path)) {
                JSONObject o = new JSONObject();
                o.put("messages", SmsStore.messages(this));
                respond(s, 200, "application/json", o.toString());
            } else if ("POST".equals(method) && "/api/send".equals(path)) {
                respond(s, 200, "application/json", sendSms(body).toString());
            } else {
                respond(s, 404, "application/json", "{\"error\":\"not_found\"}");
            }
        } catch (Exception ignored) {
        }
    }

    private boolean authorized(String fullPath) {
        String token = SmsStore.token(this);
        return fullPath.contains("token=" + token);
    }

    private JSONObject sendSms(String raw) throws JSONException {
        JSONObject req = new JSONObject(raw);
        String to = req.optString("to", "").trim();
        String text = req.optString("text", "");
        int subId = req.optInt("subscriptionId", SubscriptionManager.getDefaultSmsSubscriptionId());
        JSONObject result = new JSONObject();
        if (to.isEmpty() || text.isEmpty()) {
            result.put("ok", false).put("error", "to/text required");
            return result;
        }
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            result.put("ok", false).put("error", "SEND_SMS permission missing");
            return result;
        }
        SmsManager manager = SmsManager.getSmsManagerForSubscriptionId(subId);
        ArrayList<String> parts = manager.divideMessage(text);
        manager.sendMultipartTextMessage(to, null, parts, null, null);
        SmsStore.addMessage(this, SmsStore.message("out", to, text, subId, "sent_requested"));
        result.put("ok", true).put("to", to).put("subscriptionId", subId).put("parts", parts.size());
        return result;
    }

    private JSONObject status() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("name", "Cass SMS Gateway");
        o.put("port", PORT);
        o.put("sims", sims());
        o.put("messageCount", SmsStore.messages(this).length());
        return o;
    }

    private JSONArray sims() throws JSONException {
        JSONArray arr = new JSONArray();
        if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return arr;
        SubscriptionManager sm = getSystemService(SubscriptionManager.class);
        List<SubscriptionInfo> list = sm.getActiveSubscriptionInfoList();
        if (list == null) return arr;
        for (SubscriptionInfo si : list) {
            JSONObject s = new JSONObject();
            s.put("subscriptionId", si.getSubscriptionId());
            s.put("simSlotIndex", si.getSimSlotIndex());
            s.put("displayName", String.valueOf(si.getDisplayName()));
            s.put("carrierName", String.valueOf(si.getCarrierName()));
            arr.put(s);
        }
        return arr;
    }

    private String html() {
        String token = SmsStore.token(this);
        return "<!doctype html><html><head><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'>" +
                "<title>Cass SMS Gateway</title><style>body{font-family:system-ui,-apple-system,sans-serif;margin:24px;max-width:880px;color:#111827}input,textarea,select,button{font:inherit;padding:10px;margin:6px 0;width:100%;box-sizing:border-box}button{background:#2563eb;color:white;border:0;border-radius:8px;cursor:pointer}.lang{background:#111827;width:auto;padding:8px 14px}.card{border:1px solid #ddd;border-radius:12px;padding:16px;margin:12px 0}.msg{white-space:pre-wrap;border-top:1px solid #eee;padding:10px 0}.muted{color:#666}label{display:block;font-weight:600;margin-top:8px}</style></head><body>" +
                "<h1>Cass SMS Gateway</h1><button class=lang onclick=toggleLang() id=langBtn></button><p class=muted id=intro></p>" +
                "<div class=card><h2 id=sendTitle></h2><label id=simLabel></label><select id=sim></select><label id=toLabel></label><input id=to placeholder='+1...'><label id=textLabel></label><textarea id=text rows=5></textarea><button onclick=send() id=sendBtn></button><pre id=result></pre></div>" +
                "<div class=card><h2 id=recentTitle></h2><button onclick=loadAll() id=refreshBtn></button><div id=messages></div></div>" +
                "<script>const token='" + token + "';const I18N={zh:{switch:'English UI',intro:'局域网短信收发面板。Token 已放在当前链接里，请不要转发给不可信设备。',sendTitle:'发送短信',sim:'SIM/eSIM',to:'号码',text:'内容',send:'发送',recent:'最近短信',refresh:'刷新',defaultSim:'默认 SIM（未授权或未读到）'},en:{switch:'中文界面',intro:'LAN SMS send/receive panel. The token is already in this link. Do not share it with untrusted devices.',sendTitle:'Send SMS',sim:'SIM/eSIM',to:'Phone number',text:'Message',send:'Send',recent:'Recent messages',refresh:'Refresh',defaultSim:'Default SIM (not authorized or not detected)'}};let lang=localStorage.getItem('cass_lang')||((navigator.language||'').startsWith('zh')?'zh':'en');function tr(k){return I18N[lang][k]}function renderText(){langBtn.textContent=tr('switch');intro.textContent=tr('intro');sendTitle.textContent=tr('sendTitle');simLabel.textContent=tr('sim');toLabel.textContent=tr('to');textLabel.textContent=tr('text');sendBtn.textContent=tr('send');recentTitle.textContent=tr('recent');refreshBtn.textContent=tr('refresh')}function toggleLang(){lang=lang==='zh'?'en':'zh';localStorage.setItem('cass_lang',lang);renderText();init()}async function api(p,o){let r=await fetch(p+(p.includes('?')?'&':'?')+'token='+token,o);return await r.json()}async function init(){renderText();let s=await api('/api/status');let el=document.getElementById('sim');el.innerHTML='';s.sims.forEach(x=>{let o=document.createElement('option');o.value=x.subscriptionId;o.textContent=x.displayName+' / '+x.carrierName+' (#'+x.subscriptionId+')';el.appendChild(o)});if(!s.sims.length)el.innerHTML='<option value=-1>'+tr('defaultSim')+'</option>';loadAll()}async function send(){let body={to:to.value,text:text.value,subscriptionId:parseInt(sim.value)};result.textContent=JSON.stringify(await api('/api/send',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)}),null,2);loadAll()}async function loadAll(){let d=await api('/api/messages');messages.innerHTML=d.messages.map(m=>'<div class=msg><b>'+m.direction+'</b> '+new Date(m.timestamp).toLocaleString()+'<br>'+m.phone+' / SIM '+m.subscriptionId+' / '+m.status+'<br>'+esc(m.text)+'</div>').join('')}function esc(s){return String(s).replace(/[&<>]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;'}[c]))}init();setInterval(loadAll,5000)</script></body></html>";
    }

    private void respond(Socket s, int code, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String reason = code == 200 ? "OK" : code == 401 ? "Unauthorized" : "Error";
        OutputStream out = s.getOutputStream();
        out.write(("HTTP/1.1 " + code + " " + reason + "\r\nContent-Type: " + type + "\r\nContent-Length: " + bytes.length + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(bytes);
        out.flush();
    }
}
