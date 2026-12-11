package com.moneypilot.easyclicker;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;

public class TapAccessibilityService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int pointIndex = 0;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!prefs().getBoolean("running", false)) {
                handler.postDelayed(this, 350);
                return;
            }
            String[] points = prefs().getString("points", "540,1200").split(";");
            try {
                String[] xy = points[pointIndex % points.length].trim().split(",");
                float x = Float.parseFloat(xy[0].trim());
                float y = Float.parseFloat(xy[1].trim());
                Path path = new Path(); path.moveTo(x, y);
                GestureDescription gesture = new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(path, 0, 45)).build();
                boolean accepted = dispatchGesture(gesture, null, null);
                if (!accepted) { stopRun(); return; }
                pointIndex++;
                int done = prefs().getInt("done", 0) + 1;
                int limit = prefs().getInt("limit", 20);
                prefs().edit().putInt("done", done).apply();
                if (limit > 0 && done >= limit) { stopRun(); return; }
            } catch (Exception e) { stopRun(); return; }
            handler.postDelayed(this, Math.max(100, prefs().getInt("interval", 250)));
        }
    };
    private android.content.SharedPreferences prefs() {
        return getSharedPreferences("clicker_settings", MODE_PRIVATE);
    }
    private void stopRun() { prefs().edit().putBoolean("running", false).apply(); }
    @Override protected void onServiceConnected() { super.onServiceConnected(); handler.post(ticker); }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { stopRun(); }
    @Override public void onDestroy() { handler.removeCallbacks(ticker); stopRun(); super.onDestroy(); }
}
