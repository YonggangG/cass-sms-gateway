package com.yuanbao.casssms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class MmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // Placeholder required for Android default SMS app role eligibility.
        // Cass SMS Gateway MVP does not process MMS content yet.
    }
}
