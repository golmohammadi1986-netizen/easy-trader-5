package com.moneypilot.easyclicker;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class TapAccessibilityService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windowManager;
    private View floatingPanel;
    private TextView statusText;
    private int pointIndex = 0;
    private long lastTapAt = 0;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            try {
                if (prefs().getBoolean("counting_down", false)) {
                    long remaining = prefs().getLong("start_at", 0) - System.currentTimeMillis();
                    if (remaining <= 0) {
                        prefs().edit().putBoolean("counting_down", false).putBoolean("running", true).apply();
                        updateStatus("در حال اجرا");
                    } else {
                        updateStatus("شروع تا " + ((remaining + 999) / 1000) + " ثانیه");
                    }
                }
                if (!prefs().getBoolean("running", false)) {
                    if (!prefs().getBoolean("counting_down", false)) updateStatus("متوقف");
                    handler.postDelayed(this, 150);
                    return;
                }

                int interval = Math.max(100, prefs().getInt("interval", 250));
                long wait = interval - (System.currentTimeMillis() - lastTapAt);
                if (lastTapAt > 0 && wait > 0) {
                    handler.postDelayed(this, Math.min(wait, 100));
                    return;
                }

                String[] points = prefs().getString("points", "540,1200").split(";");
                String[] xy = points[pointIndex % points.length].trim().split(",");
                float x = Float.parseFloat(xy[0].trim());
                float y = Float.parseFloat(xy[1].trim());
                Path path = new Path();
                path.moveTo(x, y);
                GestureDescription gesture = new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(path, 0, 45)).build();
                boolean accepted = dispatchGesture(gesture, null, null);
                if (!accepted) { stopRun("اجرای لمس ناموفق"); return; }
                lastTapAt = System.currentTimeMillis();
                pointIndex++;
                int done = prefs().getInt("done", 0) + 1;
                int limit = prefs().getInt("limit", 20);
                prefs().edit().putInt("done", done).apply();
                updateStatus("لمس " + done + (limit > 0 ? " از " + limit : ""));
                if (limit > 0 && done >= limit) { stopRun("تعداد لمس کامل شد"); return; }
            } catch (Exception e) {
                stopRun("خطا؛ متوقف شد");
                return;
            }
            handler.postDelayed(this, 40);
        }
    };

    private android.content.SharedPreferences prefs() {
        return getSharedPreferences("clicker_settings", MODE_PRIVATE);
    }

    private void stopRun(String message) {
        prefs().edit().putBoolean("running", false).putBoolean("counting_down", false).apply();
        updateStatus(message);
    }

    private void updateStatus(String value) {
        if (statusText != null) statusText.post(() -> statusText.setText(value));
    }

    private void createFloatingPanel() {
        if (floatingPanel != null || (Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this))) return;
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(12, 4, 12, 4);
        panel.setBackgroundColor(Color.rgb(25, 35, 50));

        statusText = new TextView(this);
        statusText.setText("آماده");
        statusText.setTextColor(Color.WHITE);
        statusText.setTextSize(12);
        statusText.setTypeface(null, Typeface.BOLD);
        panel.addView(statusText, new LinearLayout.LayoutParams(0, -2, 1));

        Button stop = new Button(this);
        stop.setText("توقف");
        stop.setTextSize(12);
        stop.setOnClickListener(v -> stopRun("متوقف توسط کاربر"));
        panel.addView(stop, new LinearLayout.LayoutParams(-2, -2));

        Button close = new Button(this);
        close.setText("×");
        close.setTextSize(14);
        close.setOnClickListener(v -> removeFloatingPanel());
        panel.addView(close, new LinearLayout.LayoutParams(-2, -2));

        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.x = 12; lp.y = 140;
        try {
            windowManager.addView(panel, lp);
            floatingPanel = panel;
        } catch (Exception ignored) { }
    }

    private void removeFloatingPanel() {
        if (floatingPanel != null && windowManager != null) {
            try { windowManager.removeView(floatingPanel); } catch (Exception ignored) { }
        }
        floatingPanel = null;
        statusText = null;
    }

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        createFloatingPanel();
        handler.post(ticker);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override public void onInterrupt() {
        stopRun("سرویس قطع شد");
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(ticker);
        stopRun("سرویس غیرفعال شد");
        removeFloatingPanel();
        super.onDestroy();
    }
}