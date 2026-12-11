package com.moneypilot.easyclicker;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private EditText pointsInput, intervalInput, limitInput, countdownInput;
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("clicker_settings", MODE_PRIVATE);
        buildUi();
    }

    private void buildUi() {
        int pad = dp(18);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(Color.rgb(247, 248, 250));

        TextView title = new TextView(this);
        title.setText("EasyTrader Clicker");
        title.setTextSize(25);
        title.setTextColor(Color.rgb(20, 35, 55));
        title.setGravity(Gravity.CENTER);
        root.addView(title, params());

        TextView info = new TextView(this);
        info.setText("کلیکر عمومی اندروید با پنل شناور، چند نقطه لمس و توقف اضطراری");
        info.setTextSize(14);
        info.setTextColor(Color.DKGRAY);
        info.setPadding(0, dp(10), 0, dp(16));
        root.addView(info, params());

        pointsInput = field("مختصات x,y؛ چند نقطه با ; جدا شوند", prefs.getString("points", "540,1200"));
        intervalInput = field("فاصله بین لمس‌ها (میلی‌ثانیه؛ حداقل ۱۰۰)", String.valueOf(prefs.getInt("interval", 250)));
        limitInput = field("تعداد کل لمس‌ها؛ صفر = بدون محدودیت", String.valueOf(prefs.getInt("limit", 20)));
        countdownInput = field("تأخیر شروع (ثانیه)", String.valueOf(prefs.getInt("countdown", 3)));
        root.addView(pointsInput, params());
        root.addView(intervalInput, params());
        root.addView(limitInput, params());
        root.addView(countdownInput, params());

        Button accessibility = button("۱) فعال‌سازی سرویس دسترس‌پذیری");
        accessibility.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(accessibility, params());

        Button overlay = button("۲) اجازه نمایش پنل شناور");
        overlay.setOnClickListener(v -> {
            if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } else Toast.makeText(this, "اجازه پنل شناور فعال است", Toast.LENGTH_SHORT).show();
        });
        root.addView(overlay, params());

        Button start = button("شروع کلیک");
        start.setBackgroundColor(Color.rgb(25, 130, 85));
        start.setTextColor(Color.WHITE);
        start.setOnClickListener(v -> startClicking());
        root.addView(start, params());

        Button stop = button("توقف اضطراری");
        stop.setBackgroundColor(Color.rgb(180, 45, 45));
        stop.setTextColor(Color.WHITE);
        stop.setOnClickListener(v -> {
            prefs.edit().putBoolean("running", false).putBoolean("counting_down", false).apply();
            Toast.makeText(this, "کلیک متوقف شد", Toast.LENGTH_SHORT).show();
        });
        root.addView(stop, params());

        TextView warning = new TextView(this);
        warning.setText("نحوه استفاده: مختصات را در برنامه‌ای بی‌خطر آزمایش کن؛ سرویس و پنل شناور را فعال کن؛ سپس شروع را بزن و به برنامه مقصد برو. پنل شناور برای توقف در دسترس می‌ماند. این ابزار سفارش بورسی ثبت نمی‌کند، قبل از زمان مجاز اقدامی نمی‌کند و صف یا محدودیت کارگزاری را دور نمی‌زند.");
        warning.setTextSize(12);
        warning.setTextColor(Color.rgb(130, 60, 35));
        warning.setPadding(0, dp(18), 0, dp(12));
        root.addView(warning, params());

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void startClicking() {
        try {
            String points = pointsInput.getText().toString().trim();
            int interval = Integer.parseInt(intervalInput.getText().toString().trim());
            int limit = Integer.parseInt(limitInput.getText().toString().trim());
            int countdown = Integer.parseInt(countdownInput.getText().toString().trim());
            validatePoints(points);
            if (interval < 100 || interval > 60000) throw new IllegalArgumentException("فاصله باید بین ۱۰۰ تا ۶۰۰۰۰ میلی‌ثانیه باشد.");
            if (limit < 0 || limit > 100000) throw new IllegalArgumentException("تعداد لمس باید بین صفر تا ۱۰۰۰۰۰ باشد.");
            if (countdown < 0 || countdown > 60) throw new IllegalArgumentException("تأخیر باید بین صفر تا ۶۰ ثانیه باشد.");
            if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this))
                throw new IllegalArgumentException("ابتدا اجازه پنل شناور را فعال کن.");
            prefs.edit().putString("points", points).putInt("interval", interval)
                .putInt("limit", limit).putInt("countdown", countdown)
                .putBoolean("running", false).putBoolean("counting_down", true)
                .putInt("done", 0).putLong("start_at", System.currentTimeMillis() + countdown * 1000L).apply();
            Toast.makeText(this, "آماده‌سازی انجام شد؛ شمارش معکوس آغاز می‌شود.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage() == null ? "تنظیمات نامعتبر است" : e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void validatePoints(String value) {
        if (value.isEmpty()) throw new IllegalArgumentException("مختصات را وارد کن.");
        for (String item : value.split(";")) {
            String[] xy = item.trim().split(",");
            if (xy.length != 2) throw new IllegalArgumentException("فرمت هر نقطه باید x,y باشد.");
            int x = Integer.parseInt(xy[0].trim());
            int y = Integer.parseInt(xy[1].trim());
            if (x < 0 || y < 0) throw new IllegalArgumentException("مختصات نمی‌تواند منفی باشد.");
        }
    }

    private EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setSingleLine(true); e.setText(value); e.setHint(hint); e.setTextSize(15);
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        return e;
    }
    private Button button(String text) { Button b = new Button(this); b.setText(text); return b; }
    private LinearLayout.LayoutParams params() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(9); return p;
    }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
}