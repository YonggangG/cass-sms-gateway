package com.yuanbao.casssms;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

final class SmsStore {
    private static final String PREF = "cass_sms_gateway";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_MESSAGES = "messages";
    private static final int MAX_MESSAGES = 200;

    private SmsStore() {}

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    static String token(Context context) {
        SharedPreferences p = prefs(context);
        String token = p.getString(KEY_TOKEN, null);
        if (token == null || token.length() < 12) {
            token = UUID.randomUUID().toString().replace("-", "");
            p.edit().putString(KEY_TOKEN, token).apply();
        }
        return token;
    }

    static synchronized void addMessage(Context context, JSONObject msg) {
        try {
            JSONArray old = messages(context);
            JSONArray next = new JSONArray();
            next.put(msg);
            for (int i = 0; i < old.length() && next.length() < MAX_MESSAGES; i++) {
                next.put(old.getJSONObject(i));
            }
            prefs(context).edit().putString(KEY_MESSAGES, next.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    static synchronized JSONArray messages(Context context) {
        String raw = prefs(context).getString(KEY_MESSAGES, "[]");
        try {
            return new JSONArray(raw);
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    static JSONObject message(String direction, String phone, String text, int subscriptionId, String status) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", UUID.randomUUID().toString());
        o.put("direction", direction);
        o.put("phone", phone == null ? "" : phone);
        o.put("text", text == null ? "" : text);
        o.put("subscriptionId", subscriptionId);
        o.put("status", status);
        o.put("timestamp", System.currentTimeMillis());
        return o;
    }
}
