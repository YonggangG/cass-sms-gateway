package com.yuanbao.casssms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class GatewayRestoreReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) return;
        if (!GatewayService.isEnabled(context)) return;
        try {
            // No START action: re-check saved intent rather than overriding a manual stop.
            context.startForegroundService(new Intent(context, GatewayService.class));
        } catch (RuntimeException e) {
            Log.w("CassLan", "Android blocked restore; reopen app to resume", e);
        }
    }
}
