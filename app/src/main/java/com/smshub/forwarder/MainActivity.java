package com.smshub.forwarder;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    EditText url, token; TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(48, 64, 48, 48);
        TextView title = new TextView(this); title.setText("SMS Hub Forwarder"); title.setTextSize(24); title.setTextColor(Color.parseColor("#1d4ed8")); title.setGravity(Gravity.CENTER);
        l.addView(title);
        l.addView(label("Panel URL (যেমন https://sms.yourdomain.com)"));
        url = new EditText(this); url.setInputType(InputType.TYPE_TEXT_VARIATION_URI); l.addView(url);
        l.addView(label("Device Token (প্যানেলের Mobile Connect থেকে)"));
        token = new EditText(this); l.addView(token);
        Button save = new Button(this); save.setText("Save & Connect"); l.addView(save);
        Button battery = new Button(this); battery.setText("Battery Optimization বন্ধ করুন"); l.addView(battery);
        status = new TextView(this); status.setPadding(0, 32, 0, 0); status.setTextSize(15); l.addView(status);
        ScrollView sv = new ScrollView(this); sv.addView(l); setContentView(sv);

        url.setText(Api.prefs(this).getString("url", ""));
        token.setText(Api.prefs(this).getString("token", ""));
        save.setOnClickListener(v -> connect());
        battery.setOnClickListener(v -> askBattery());

        if (checkSelfPermission(Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS}, 1);
        PingWorker.schedule(this);
        refresh("");
    }

    TextView label(String s) { TextView t = new TextView(this); t.setText(s); t.setPadding(0, 32, 0, 4); return t; }

    void connect() {
        Api.prefs(this).edit().putString("url", url.getText().toString().trim()).putString("token", token.getText().toString().trim()).apply();
        status.setText("কানেক্ট হচ্ছে...");
        new Thread(() -> {
            StringBuilder out = new StringBuilder();
            int code = Api.post(this, "ping.php", "{}", out);
            String msg = code == 200 ? "🟢 Connected! এখন SMS অটো প্যানেলে যাবে।"
                : code == 401 ? "🔴 Token ভুল। প্যানেল থেকে আবার কপি করুন।"
                : code == -1 ? "🔴 ইন্টারনেট/URL সমস্যা: " + out
                : "🔴 সমস্যা (" + code + ")";
            Api.prefs(this).edit().putString("conn", msg).apply();
            runOnUiThread(() -> refresh(""));
        }).start();
    }

    void askBattery() {
        if (Build.VERSION.SDK_INT >= 23) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm.isIgnoringBatteryOptimizations(getPackageName())) { Toast.makeText(this, "আগেই বন্ধ আছে ✅", Toast.LENGTH_SHORT).show(); return; }
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
        }
    }

    void refresh(String extra) {
        boolean perm = checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
        status.setText((perm ? "✅ SMS permission আছে" : "❌ SMS permission দিন") + "\n\n"
            + Api.prefs(this).getString("conn", "এখনো কানেক্ট করা হয়নি") + "\n\n"
            + Api.prefs(this).getString("last", "") + extra);
    }

    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) { refresh(""); }
    @Override protected void onResume() { super.onResume(); refresh(""); }
}
