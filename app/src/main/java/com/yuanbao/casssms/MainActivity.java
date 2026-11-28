package com.yuanbao.casssms;

import android.Manifest;
import android.app.Activity;
import android.app.role.RoleManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Telephony;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.util.Collections;

public class MainActivity extends Activity {
    private static final String KEY_LANG = "ui_lang";
    private TextView info;
    private TextView linkView;
    private Button startButton;
    private Button stopButton;
    private String currentLink = "";
    private final android.os.Handler statusHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable statusRefresh = new Runnable() {
        @Override public void run() {
            refreshInfo();
            statusHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (GatewayService.isEnabled(this)) {
            startForegroundService(new Intent(this, GatewayService.class));
        }
        statusHandler.post(statusRefresh);
    }

    @Override protected void onPause() {
        statusHandler.removeCallbacks(statusRefresh);
        super.onPause();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Cass SMS Gateway");
        title.setTextSize(26);
        title.setTextColor(0xff111827);
        title.setTextIsSelectable(true);
        root.addView(title);

        Button lang = new Button(this);
        lang.setText(en() ? "中文界面" : "English UI");
        lang.setOnClickListener(v -> {
            SmsStore.prefs(this).edit().putString(KEY_LANG, en() ? "zh" : "en").apply();
            buildUi();
        });
        root.addView(lang);

        TextView desc = new TextView(this);
        desc.setText(en()
                ? "Pixel 6a / 7 LAN SMS gateway. When enabled, a PC can open the phone web page to send/view SMS. Use only on trusted Wi‑Fi. If Android blocks SMS permissions, temporarily set this app as the default SMS app first. If the system shows denied access, allow restricted settings from App info, or install with ADB."
                : "Pixel 6a / 7 局域网短信网关。开启后，PC 可访问手机网页发送/查看短信。请只在可信 Wi‑Fi 内使用。Android 如果禁止 SMS 权限，请先把本应用临时设为默认短信应用；如果系统弹出 denied access，通常需要从 App info 允许受限设置，或改用 ADB 安装。");
        desc.setTextSize(16);
        desc.setPadding(0, dp(10), 0, dp(16));
        desc.setTextIsSelectable(true);
        root.addView(desc);

        Button defaultSms = new Button(this);
        defaultSms.setText(en() ? "Set as default SMS app (unlock SMS permissions)" : "设为默认短信应用（解除 SMS 权限限制）");
        defaultSms.setOnClickListener(v -> requestDefaultSmsRole());
        root.addView(defaultSms);

        Button perm = new Button(this);
        perm.setText(en() ? "Grant SMS / SIM / notification permissions" : "授权短信 / SIM / 通知权限");
        perm.setOnClickListener(v -> requestNeededPermissions());
        root.addView(perm);

        Button settings = new Button(this);
        settings.setText(en() ? "Open this app's system settings (restricted settings / permissions)" : "打开本应用系统设置（受限设置/权限）");
        settings.setOnClickListener(v -> openAppSettings());
        root.addView(settings);

        Button battery = new Button(this);
        battery.setText(en() ? "Allow continuous background operation" : "允许持续后台运行（电池优化豁免）");
        battery.setOnClickListener(v -> {
            android.os.PowerManager pm = getSystemService(android.os.PowerManager.class);
            if (pm.isIgnoringBatteryOptimizations(getPackageName())) {
                Toast.makeText(this, en() ? "Already allowed" : "已允许", Toast.LENGTH_SHORT).show();
            } else {
                try {
                    startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            android.net.Uri.parse("package:" + getPackageName())));
                } catch (android.content.ActivityNotFoundException e) { openAppSettings(); }
            }
        });
        root.addView(battery);

        TextView reliability = new TextView(this);
        reliability.setText(en()
                ? "Start enables automatic recovery and reboot restore. Stop disables both. Allow background operation above; keep Wi-Fi on and preferably use a charger. Force stop requires reopening the app."
                : "启动后自动恢复监听并在重启后恢复；停止会关闭自动恢复。请允许后台运行，保持 Wi-Fi 连接，建议插电。系统强行停止后需要重新打开应用。");
        root.addView(reliability);

        startButton = new Button(this);
        startButton.setText(en() ? "Start LAN service" : "启动局域网服务");
        startButton.setOnClickListener(v -> {
            GatewayService.setEnabled(this, true);
            startForegroundService(new Intent(this, GatewayService.class));
            refreshInfo();
        });
        root.addView(startButton);

        stopButton = new Button(this);
        stopButton.setText(en() ? "Stop service" : "停止服务");
        stopButton.setOnClickListener(v -> {
            GatewayService.setEnabled(this, false);
            stopService(new Intent(this, GatewayService.class));
            refreshInfo();
        });
        root.addView(stopButton);

        linkView = new TextView(this);
        linkView.setTextSize(16);
        linkView.setTextColor(0xff1d4ed8);
        linkView.setPadding(0, dp(16), 0, dp(8));
        linkView.setTextIsSelectable(true);
        root.addView(linkView);

        Button copy = new Button(this);
        copy.setText(en() ? "Copy web address" : "复制网页地址");
        copy.setOnClickListener(v -> copyLink());
        root.addView(copy);

        info = new TextView(this);
        info.setTextSize(15);
        info.setTextColor(0xff374151);
        info.setPadding(0, dp(16), 0, 0);
        info.setTextIsSelectable(true);
        root.addView(info);

        setContentView(scroll);
        refreshInfo();
    }

    private boolean en() {
        return "en".equals(SmsStore.prefs(this).getString(KEY_LANG, "zh"));
    }

    private void requestDefaultSmsRole() {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            RoleManager roleManager = getSystemService(RoleManager.class);
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_SMS) && !roleManager.isRoleHeld(RoleManager.ROLE_SMS)) {
                startActivityForResult(roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS), 20);
                return;
            }
        }
        Intent intent = new Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT);
        intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, getPackageName());
        startActivity(intent);
    }

    private void requestNeededPermissions() {
        String[] perms = new String[] {
                Manifest.permission.SEND_SMS,
                Manifest.permission.RECEIVE_SMS,
                Manifest.permission.READ_SMS,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.POST_NOTIFICATIONS
        };
        requestPermissions(perms, 10);
    }

    private void copyLink() {
        ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cb.setPrimaryClip(ClipData.newPlainText("Cass SMS Gateway URL", currentLink));
        Toast.makeText(this, en() ? "Web address copied" : "网页地址已复制", Toast.LENGTH_SHORT).show();
    }

    private void openAppSettings() {
        Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(android.net.Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private void refreshInfo() {
        String ip = localIp();
        String token = SmsStore.token(this);
        currentLink = "http://" + ip + ":8080/?token=" + token;
        boolean english = en();
        linkView.setText((english ? "Web address (long-press to select, or use the copy button):" : "网页地址（可长按选择，也可点下面复制）：") + "\n" + currentLink);

        boolean running = GatewayService.isRunning();
        startButton.setText(english ? (running ? "LAN service: running" : "Start LAN service") : (running ? "局域网服务：已启动" : "启动局域网服务"));
        stopButton.setText(english ? (running ? "Stop service" : "LAN service: stopped") : (running ? "停止服务" : "局域网服务：已停止"));
        startButton.setEnabled(!running);
        boolean enabled = GatewayService.isEnabled(this);
        stopButton.setEnabled(enabled || running);
        if (enabled && !running) {
            stopButton.setText(english ? "Stop service" : "停止服务");
        }

        StringBuilder sb = new StringBuilder();
        if (english) {
            sb.append("Service status: ").append(running ? "running" : (enabled ? "starting / recovering" : "stopped")).append("\n");
            sb.append("Battery exemption: ").append(getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()) ? "allowed" : "not allowed (tap button above)").append("\n");
            sb.append("Default SMS app: ").append(isDefaultSmsApp() ? "yes" : "no (if SMS permissions are blocked, set as default first)").append("\n\n");
            sb.append("If Android rejects default SMS app setup:\n");
            sb.append("1. Tap \"Open this app's system settings\";\n");
            sb.append("2. Open the top-right menu and allow restricted settings;\n");
            sb.append("3. Return here and tap \"Set as default SMS app\" again.\n");
            sb.append("If it still fails, install the new APK with ADB and retry.\n\n");
            sb.append("API example:\nPOST ").append("http://").append(ip).append(":8080/api/send?token=").append(token).append("\n");
            sb.append("JSON: {\"to\":\"+1...\",\"text\":\"hello\",\"subscriptionId\":1}\n\n");
            sb.append("Permission status:\n");
        } else {
            sb.append("服务状态：").append(running ? "已启动" : (enabled ? "启动中 / 自动恢复中" : "已停止")).append("\n");
            sb.append("电池优化豁免：").append(getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()) ? "已允许" : "未允许（请点上方按钮）").append("\n");
            sb.append("默认短信应用：").append(isDefaultSmsApp() ? "是" : "否（如 SMS 权限不可开，请先设为默认）").append("\n\n");
            sb.append("如果设为默认短信应用被系统拒绝：\n");
            sb.append("1. 点“打开本应用系统设置”；\n");
            sb.append("2. 右上角菜单找“允许受限设置 / Allow restricted settings”；\n");
            sb.append("3. 回到本应用再点“设为默认短信应用”。\n");
            sb.append("如果仍失败，请用 ADB 安装新版 APK 后再试。\n\n");
            sb.append("API 示例：\nPOST ").append("http://").append(ip).append(":8080/api/send?token=").append(token).append("\n");
            sb.append("JSON: {\"to\":\"+1...\",\"text\":\"hello\",\"subscriptionId\":1}\n\n");
            sb.append("权限状态：\n");
        }
        appendPerm(sb, Manifest.permission.SEND_SMS);
        appendPerm(sb, Manifest.permission.RECEIVE_SMS);
        appendPerm(sb, Manifest.permission.READ_SMS);
        appendPerm(sb, Manifest.permission.READ_PHONE_STATE);
        info.setText(sb.toString());
    }

    private boolean isDefaultSmsApp() {
        String pkg = Telephony.Sms.getDefaultSmsPackage(this);
        return getPackageName().equals(pkg);
    }

    private void appendPerm(StringBuilder sb, String perm) {
        sb.append(perm.substring(perm.lastIndexOf('.') + 1)).append(": ")
                .append(checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED ? "OK" : (en() ? "not granted" : "未授权"))
                .append("\n");
    }

    private static String localIp() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (java.net.InetAddress addr : Collections.list(ni.getInetAddresses())) {
                    if (!addr.isLoopbackAddress() && addr instanceof Inet4Address) return addr.getHostAddress();
                }
            }
        } catch (Exception ignored) {}
        return "phone-ip";
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
}
