package com.smshub.forwarder;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

public class MainActivity extends Activity {
    private boolean pairingInProgress;
    private TextView headerStatusBadge;
    private TextView serverUrlView;
    private TextView deviceTokenView;
    private TextView connStatusView;
    private TextView batteryStatusView;
    private TextView smsPermStatusView;
    private TextView lastActivityView;
    private Button batteryFixBtn;
    private View emptyStateBox;
    private View activeConfigBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#F1F5F9"));

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);

        // --- 1. HEADER ---
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setPadding(dp(20), dp(36), dp(20), dp(20));
        header.setGravity(Gravity.CENTER_VERTICAL);

        GradientDrawable headerBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#1E3A8A"), Color.parseColor("#2563EB")}
        );
        header.setBackground(headerBg);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        titleBox.setLayoutParams(titleParams);

        TextView title = new TextView(this);
        title.setText("SMS Hub Gateway");
        title.setTextSize(22);
        title.setTextColor(Color.WHITE);
        title.setTypeface(null, Typeface.BOLD);
        titleBox.addView(title);

        TextView subTitle = new TextView(this);
        subTitle.setText("অটো ফরোয়ার্ডার ও ব্যাকগ্রাউন্ড সিঙ্ক");
        subTitle.setTextSize(12);
        subTitle.setTextColor(Color.parseColor("#BFDBFE"));
        subTitle.setPadding(0, dp(4), 0, 0);
        titleBox.addView(subTitle);

        header.addView(titleBox);

        headerStatusBadge = new TextView(this);
        headerStatusBadge.setText("Offline");
        headerStatusBadge.setTextSize(12);
        headerStatusBadge.setTextColor(Color.WHITE);
        headerStatusBadge.setTypeface(null, Typeface.BOLD);
        headerStatusBadge.setPadding(dp(12), dp(6), dp(12), dp(6));
        headerStatusBadge.setBackground(pillDrawable("#EF4444", 50));
        header.addView(headerStatusBadge);

        mainLayout.addView(header);

        // --- 2. SCROLLABLE BODY ---
        ScrollView sv = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(100)); // bottom padding for FAB

        // Card 1: Forwarder Server Card
        content.addView(buildForwarderCard());

        // Card 2: Battery Optimization Card
        content.addView(buildBatteryCard());

        // Card 3: SMS & Offline Safety Card
        content.addView(buildSafetyCard());

        // Card 4: Last Activity Card
        content.addView(buildActivityCard());

        sv.addView(content);
        mainLayout.addView(sv);
        root.addView(mainLayout);

        // --- 3. CIRCULAR FLOATING ACTION BUTTON (FAB) ---
        FrameLayout.LayoutParams fabParams = new FrameLayout.LayoutParams(dp(62), dp(62));
        fabParams.gravity = Gravity.BOTTOM | Gravity.END;
        fabParams.setMargins(0, 0, dp(20), dp(24));

        Button fab = new Button(this);
        fab.setText("+");
        fab.setTextSize(28);
        fab.setTextColor(Color.WHITE);
        fab.setTypeface(null, Typeface.BOLD);
        fab.setLayoutParams(fabParams);

        GradientDrawable fabBg = new GradientDrawable();
        fabBg.setShape(GradientDrawable.OVAL);
        fabBg.setColor(Color.parseColor("#2563EB"));
        fab.setBackground(fabBg);
        if (Build.VERSION.SDK_INT >= 21) {
            fab.setElevation(dp(8));
        }
        fab.setContentDescription("ফরোয়ার্ডার যুক্ত করুন");
        fab.setOnClickListener(v -> showAddOptions());

        root.addView(fab);

        setContentView(root);

        // Permissions & Scheduling
        if (checkSelfPermission(Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS}, 1);
        }
        PingWorker.schedule(this);

        refreshUI();
    }

    private View buildForwarderCard() {
        LinearLayout card = cardContainer();

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView t = cardTitle("📡 সার্ভার সংযোগ তথ্য");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        t.setLayoutParams(lp);
        titleRow.addView(t);

        Button editBtn = new Button(this);
        editBtn.setText("এডিট / পরিবর্তন");
        editBtn.setTextSize(12);
        editBtn.setTextColor(Color.parseColor("#2563EB"));
        editBtn.setBackground(pillDrawable("#EFF6FF", dp(8)));
        editBtn.setPadding(dp(12), dp(6), dp(12), dp(6));
        editBtn.setOnClickListener(v -> showConfigDialog());
        titleRow.addView(editBtn);

        card.addView(titleRow);

        // Empty state box
        emptyStateBox = new LinearLayout(this);
        ((LinearLayout) emptyStateBox).setOrientation(LinearLayout.VERTICAL);
        emptyStateBox.setPadding(0, dp(14), 0, 0);

        TextView emptyMsg = new TextView(this);
        emptyMsg.setText("⚠️ কোনো প্যানেল এখনও যুক্ত করা হয়নি!");
        emptyMsg.setTextSize(14);
        emptyMsg.setTextColor(Color.parseColor("#DC2626"));
        emptyMsg.setTypeface(null, Typeface.BOLD);
        ((LinearLayout) emptyStateBox).addView(emptyMsg);

        TextView emptySub = new TextView(this);
        emptySub.setText("নিচের নীল (+) বাটনে ক্লিক করে প্যানেলের QR কোড স্ক্যান করুন, অথবা হাতে তথ্য বসান।");
        emptySub.setTextSize(13);
        emptySub.setTextColor(Color.parseColor("#64748B"));
        emptySub.setPadding(0, dp(4), 0, dp(12));
        ((LinearLayout) emptyStateBox).addView(emptySub);

        Button addNowBtn = new Button(this);
        addNowBtn.setText("➕ ফরোয়ার্ডার যুক্ত করুন");
        addNowBtn.setTextColor(Color.WHITE);
        addNowBtn.setBackground(pillDrawable("#2563EB", dp(10)));
        addNowBtn.setOnClickListener(v -> showAddOptions());
        ((LinearLayout) emptyStateBox).addView(addNowBtn);

        card.addView(emptyStateBox);

        // Active state box
        activeConfigBox = new LinearLayout(this);
        ((LinearLayout) activeConfigBox).setOrientation(LinearLayout.VERTICAL);
        activeConfigBox.setPadding(0, dp(12), 0, 0);

        // URL row
        ((LinearLayout) activeConfigBox).addView(infoLabel("প্যানেল URL (Server):"));
        serverUrlView = new TextView(this);
        serverUrlView.setTextSize(14);
        serverUrlView.setTextColor(Color.parseColor("#0F172A"));
        serverUrlView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        serverUrlView.setPadding(dp(12), dp(10), dp(12), dp(10));
        serverUrlView.setBackground(pillDrawable("#F8FAFC", dp(8)));
        ((LinearLayout) activeConfigBox).addView(serverUrlView);

        // Token row
        ((LinearLayout) activeConfigBox).addView(infoLabel("ডিভাইস টোকেন:"));
        deviceTokenView = new TextView(this);
        deviceTokenView.setTextSize(14);
        deviceTokenView.setTextColor(Color.parseColor("#334155"));
        deviceTokenView.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        deviceTokenView.setPadding(dp(12), dp(10), dp(12), dp(10));
        deviceTokenView.setBackground(pillDrawable("#F8FAFC", dp(8)));
        ((LinearLayout) activeConfigBox).addView(deviceTokenView);

        // Status row
        ((LinearLayout) activeConfigBox).addView(infoLabel("সংযোগ অবস্থা:"));
        connStatusView = new TextView(this);
        connStatusView.setTextSize(13);
        connStatusView.setPadding(0, dp(2), 0, dp(8));
        ((LinearLayout) activeConfigBox).addView(connStatusView);

        // Test connection button
        Button testBtn = new Button(this);
        testBtn.setText("🔄 সংযোগ পরীক্ষা করুন (Test Ping)");
        testBtn.setTextColor(Color.WHITE);
        testBtn.setBackground(pillDrawable("#0EA5E9", dp(8)));
        testBtn.setOnClickListener(v -> testConnection());
        ((LinearLayout) activeConfigBox).addView(testBtn);

        card.addView(activeConfigBox);
        return card;
    }

    private View buildBatteryCard() {
        LinearLayout card = cardContainer();
        card.addView(cardTitle("⚡ ব্যাকগ্রাউন্ড চালু রাখার সেটিংস"));

        batteryStatusView = new TextView(this);
        batteryStatusView.setTextSize(13);
        batteryStatusView.setPadding(0, dp(6), 0, dp(8));
        card.addView(batteryStatusView);

        batteryFixBtn = new Button(this);
        batteryFixBtn.setText("⚙️ Battery Optimization বন্ধ করুন (Unrestricted)");
        batteryFixBtn.setTextColor(Color.WHITE);
        batteryFixBtn.setBackground(pillDrawable("#F59E0B", dp(8)));
        batteryFixBtn.setOnClickListener(v -> askBattery());
        card.addView(batteryFixBtn);

        TextView note = new TextView(this);
        note.setText("টিপস: এটি চালু থাকলে ফোন স্ক্রিন লক থাকলেও SMS প্যানেলে আসা মিস হবে না।");
        note.setTextSize(11);
        note.setTextColor(Color.parseColor("#94A3B8"));
        note.setPadding(0, dp(6), 0, 0);
        card.addView(note);

        return card;
    }

    private View buildSafetyCard() {
        LinearLayout card = cardContainer();
        card.addView(cardTitle("🔒 এসএমএস ও অফলাইন সুরক্ষা"));

        smsPermStatusView = new TextView(this);
        smsPermStatusView.setTextSize(13);
        smsPermStatusView.setPadding(0, dp(6), 0, dp(4));
        card.addView(smsPermStatusView);

        TextView queueInfo = new TextView(this);
        queueInfo.setText("📶 অফলাইন কিউ সক্রিয়: ফোনে ইন্টারনেট না থাকলেও কোনো SMS হারাবে না। নেট কানেক্ট হওয়ামাত্র স্বয়ংক্রিয়ভাবে জমা হবে।");
        queueInfo.setTextSize(12);
        queueInfo.setTextColor(Color.parseColor("#475569"));
        queueInfo.setPadding(0, dp(4), 0, 0);
        card.addView(queueInfo);

        return card;
    }

    private View buildActivityCard() {
        LinearLayout card = cardContainer();
        card.addView(cardTitle("🕒 সর্বশেষ কার্যক্রম"));

        lastActivityView = new TextView(this);
        lastActivityView.setTextSize(13);
        lastActivityView.setTextColor(Color.parseColor("#334155"));
        lastActivityView.setPadding(0, dp(6), 0, 0);
        card.addView(lastActivityView);

        return card;
    }

    private void showAddOptions() {
        new AlertDialog.Builder(this)
            .setTitle("ফরোয়ার্ডার যুক্ত করুন")
            .setItems(new String[]{"📷 QR কোড স্ক্যান করুন", "✍️ হাতে URL ও টোকেন বসান"}, (dialog, which) -> {
                if (which == 0) startQrScan(); else showConfigDialog();
            })
            .setNegativeButton("বাতিল", null).show();
    }

    private void startQrScan() {
        if (pairingInProgress) return;
        IntentIntegrator scanner = new IntentIntegrator(this);
        scanner.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
        scanner.setPrompt("প্যানেলের ডিভাইস QR কোড স্ক্যান করুন");
        scanner.setBeepEnabled(false);
        scanner.setBarcodeImageEnabled(false);
        scanner.setOrientationLocked(false);
        try {
            scanner.initiateScan();
        } catch (Exception e) {
            Toast.makeText(this, "ক্যামেরা চালু করা যায়নি। অনুমতি দিন অথবা হাতে তথ্য বসান।", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result == null) {
            super.onActivityResult(requestCode, resultCode, data);
            return;
        }
        if (result.getContents() == null) {
            Toast.makeText(this, "স্ক্যান বাতিল হয়েছে অথবা ক্যামেরার অনুমতি নেই।", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            PairingConfig config = PairingConfig.parse(result.getContents());
            // Always show the destination before sending a private device token.
            new AlertDialog.Builder(this)
                .setTitle("এই প্যানেলে যুক্ত করবেন?")
                .setMessage(config.url + "\n\nসংযোগ পরীক্ষা সফল হলেই তথ্য সংরক্ষণ হবে।")
                .setPositiveButton("সংযোগ করুন", (dialog, which) -> connectScanned(config))
                .setNegativeButton("বাতিল", null).show();
        } catch (Exception e) {
            new AlertDialog.Builder(this).setTitle("QR কোড গ্রহণ করা যায়নি")
                .setMessage("SMS Hub-এর সঠিক QR কোড ব্যবহার করুন। HTTPS প্যানেল URL ও ডিভাইস টোকেন থাকতে হবে।")
                .setPositiveButton("ঠিক আছে", null).show();
        }
    }

    private void connectScanned(PairingConfig config) {
        if (pairingInProgress) return;
        pairingInProgress = true;
        headerStatusBadge.setText("Checking");
        headerStatusBadge.setBackground(pillDrawable("#F59E0B", 50));
        new Thread(() -> {
            StringBuilder response = new StringBuilder();
            int code = Api.postTo(config.url, config.token, "ping.php", "{}", response);
            final boolean connected = PairingConfig.acceptsResponse(code, response.toString());
            runOnUiThread(() -> {
                pairingInProgress = false;
                if (isFinishing() || isDestroyed()) return;
                if (connected) {
                    Api.prefs(this).edit().putString("url", config.url).putString("token", config.token)
                        .putString("conn", "🟢 Connected! সার্ভারের সাথে সফলভাবে যুক্ত আছে।").apply();
                    PingWorker.schedule(this);
                    Toast.makeText(this, "QR স্ক্যান করে সংযোগ সফল হয়েছে!", Toast.LENGTH_LONG).show();
                } else {
                    new AlertDialog.Builder(this).setTitle("সংযোগ হয়নি")
                        .setMessage(code == 401 ? "ডিভাইস টোকেনটি গ্রহণ করা হয়নি। প্যানেলে নতুন QR দেখুন।"
                            : "ইন্টারনেট, প্যানেলের ঠিকানা এবং ডিভাইস পরীক্ষা করে আবার স্ক্যান করুন। আগের সংযোগ বদলানো হয়নি।")
                        .setPositiveButton("ঠিক আছে", null).show();
                }
                refreshUI();
            });
        }).start();
    }

    private void showConfigDialog() {
        if (pairingInProgress) {
            Toast.makeText(this, "সংযোগ পরীক্ষা শেষ হওয়া পর্যন্ত অপেক্ষা করুন।", Toast.LENGTH_SHORT).show();
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("প্যানেল ফরোয়ার্ডার কনফিগারেশন");

        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(12), dp(20), dp(12));

        TextView tip = new TextView(this);
        tip.setText("প্যানেলের Mobile Connect মেনু থেকে Server URL এবং Device Token কপি করে বসান:");
        tip.setTextSize(13);
        tip.setTextColor(Color.parseColor("#475569"));
        l.addView(tip);

        TextView urlLbl = infoLabel("সার্ভার URL:");
        urlLbl.setPadding(0, dp(12), 0, dp(4));
        l.addView(urlLbl);

        EditText urlInput = new EditText(this);
        urlInput.setHint("যেমন: https://sms.yourdomain.com");
        urlInput.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setText(Api.prefs(this).getString("url", ""));
        l.addView(urlInput);

        TextView tokLbl = infoLabel("ডিভাইস টোকেন:");
        tokLbl.setPadding(0, dp(12), 0, dp(4));
        l.addView(tokLbl);

        EditText tokInput = new EditText(this);
        tokInput.setHint("টোকেন পেস্ট করুন");
        tokInput.setText(Api.prefs(this).getString("token", ""));
        l.addView(tokInput);

        b.setView(l);

        b.setPositiveButton("সংরক্ষণ ও সংযোগ", (d, w) -> {
            String u = urlInput.getText().toString().trim();
            String tok = tokInput.getText().toString().trim();
            Api.prefs(this).edit().putString("url", u).putString("token", tok).apply();
            Toast.makeText(this, "সেটিংস সংরক্ষিত হয়েছে!", Toast.LENGTH_SHORT).show();
            testConnection();
        });

        b.setNegativeButton("বাতিল", null);
        b.show();
    }

    private void testConnection() {
        String u = Api.prefs(this).getString("url", "").trim();
        String tok = Api.prefs(this).getString("token", "").trim();
        if (u.isEmpty() || tok.isEmpty()) {
            Toast.makeText(this, "আগে URL ও টোকেন সেট করুন", Toast.LENGTH_SHORT).show();
            return;
        }

        connStatusView.setText("🔄 সার্ভারে সংযোগ পরীক্ষা করা হচ্ছে...");
        headerStatusBadge.setText("Checking");
        headerStatusBadge.setBackground(pillDrawable("#F59E0B", 50));

        new Thread(() -> {
            StringBuilder out = new StringBuilder();
            int code = Api.post(this, "ping.php", "{}", out);
            String msg = code == 200 ? "🟢 Connected! সার্ভারের সাথে সফলভাবে যুক্ত আছে।"
                : code == 401 ? "🔴 Token ভুল। প্যানেল থেকে সঠিক টোকেন কপি করুন।"
                : code == -1 ? "🔴 ইন্টারনেট বা ডোমেইন সমস্যা: " + out
                : "🔴 সমস্যা (" + code + ")";
            Api.prefs(this).edit().putString("conn", msg).apply();
            runOnUiThread(this::refreshUI);
        }).start();
    }

    private void askBattery() {
        if (Build.VERSION.SDK_INT >= 23) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm.isIgnoringBatteryOptimizations(getPackageName())) {
                Toast.makeText(this, "আগেই বন্ধ করা আছে ✅", Toast.LENGTH_SHORT).show();
                return;
            }
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
        }
    }

    private void refreshUI() {
        String u = Api.prefs(this).getString("url", "").trim();
        String tok = Api.prefs(this).getString("token", "").trim();
        boolean hasConfig = !u.isEmpty() && !tok.isEmpty();

        emptyStateBox.setVisibility(hasConfig ? View.GONE : View.VISIBLE);
        activeConfigBox.setVisibility(hasConfig ? View.VISIBLE : View.GONE);

        if (hasConfig) {
            serverUrlView.setText(u);
            if (tok.length() > 8) {
                deviceTokenView.setText(tok.substring(0, 4) + "••••••••" + tok.substring(tok.length() - 4));
            } else {
                deviceTokenView.setText(tok);
            }
        }

        String conn = Api.prefs(this).getString("conn", "এখনও সংযোগ পরীক্ষা করা হয়নি");
        connStatusView.setText(conn);

        if (conn.contains("Connected")) {
            headerStatusBadge.setText("Online 🟢");
            headerStatusBadge.setBackground(pillDrawable("#10B981", 50));
        } else if (conn.contains("টোকেন ভুল") || conn.contains("সমস্যা")) {
            headerStatusBadge.setText("Error 🔴");
            headerStatusBadge.setBackground(pillDrawable("#EF4444", 50));
        } else {
            headerStatusBadge.setText("Offline ⚪");
            headerStatusBadge.setBackground(pillDrawable("#64748B", 50));
        }

        // Battery Check
        boolean isBatteryIgnored = false;
        if (Build.VERSION.SDK_INT >= 23) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            isBatteryIgnored = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        }
        if (isBatteryIgnored) {
            batteryStatusView.setText("✅ ব্যাটারি অপ্টিমাইজেশন বন্ধ আছে (Unrestricted)");
            batteryStatusView.setTextColor(Color.parseColor("#059669"));
            batteryFixBtn.setVisibility(View.GONE);
        } else {
            batteryStatusView.setText("⚠️ ব্যাটারি অপ্টিমাইজেশন বন্ধ করতে হবে (অন্যথায় লক স্ক্রিনে লেট হতে পারে)");
            batteryStatusView.setTextColor(Color.parseColor("#D97706"));
            batteryFixBtn.setVisibility(View.VISIBLE);
        }

        // SMS Permission Check
        boolean perm = checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
        smsPermStatusView.setText(perm ? "✅ SMS রিসিভ পারমিশন সক্রিয়" : "❌ SMS পারমিশন দেওয়া হয়নি (অনুমতি দিন)");
        smsPermStatusView.setTextColor(Color.parseColor(perm ? "#059669" : "#DC2626"));

        // Last activity
        String last = Api.prefs(this).getString("last", "এখনও কোনো SMS পাঠানো হয়নি");
        lastActivityView.setText(last);
    }

    private LinearLayout cardContainer() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 0, 0, dp(14));
        l.setLayoutParams(p);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), Color.parseColor("#E2E8F0"));
        l.setBackground(bg);
        return l;
    }

    private TextView cardTitle(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(15);
        t.setTextColor(Color.parseColor("#0F172A"));
        t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private TextView infoLabel(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(12);
        t.setTextColor(Color.parseColor("#64748B"));
        t.setPadding(0, dp(8), 0, dp(2));
        return t;
    }

    private GradientDrawable pillDrawable(String hexColor, int cornerRadius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor(hexColor));
        d.setCornerRadius(cornerRadius);
        return d;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        refreshUI();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUI();
    }
}
