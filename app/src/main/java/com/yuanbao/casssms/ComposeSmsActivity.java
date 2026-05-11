package com.yuanbao.casssms;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class ComposeSmsActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView view = new TextView(this);
        view.setPadding(32, 32, 32, 32);
        view.setTextSize(18);
        view.setText("Cass SMS Gateway 主要通过局域网页面/API 发送短信。\n如需使用系统短信撰写，请先切回 Google Messages 等常用短信应用。\n\nCass SMS Gateway mainly sends SMS through the LAN web page/API.\nTo compose SMS with the system app, switch back to Google Messages or your regular SMS app first.");
        view.setTextIsSelectable(true);
        setContentView(view);
    }
}
