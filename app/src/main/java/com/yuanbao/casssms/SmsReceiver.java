package com.yuanbao.casssms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Telephony;
import android.telephony.SmsMessage;

import org.json.JSONException;
import org.json.JSONObject;

public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())
                && !Telephony.Sms.Intents.SMS_DELIVER_ACTION.equals(intent.getAction())) return;
        SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (messages == null || messages.length == 0) return;

        StringBuilder body = new StringBuilder();
        String from = messages[0].getDisplayOriginatingAddress();
        for (SmsMessage message : messages) {
            body.append(message.getMessageBody());
        }

        int subId = -1;
        Bundle extras = intent.getExtras();
        if (extras != null) {
            subId = extras.getInt("subscription", extras.getInt("android.telephony.extra.SUBSCRIPTION_INDEX", -1));
        }

        try {
            JSONObject msg = SmsStore.message("in", from, body.toString(), subId, "received");
            SmsStore.addMessage(context, msg);
        } catch (JSONException ignored) {
        }
    }
}
