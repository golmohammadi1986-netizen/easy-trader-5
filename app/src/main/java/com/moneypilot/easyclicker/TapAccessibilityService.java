package com.moneypilot.easyclicker;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.accessibilityservice.GestureDescription;
import android.graphics.Color;
import android.graphics.Point;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.List;

public class TapAccessibilityService extends AccessibilityService {
    private static volatile TapAccessibilityService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windowManager;
    private LinearLayout floatingPanel;
    private TextView statusText;
    private Button pauseButton;
    private Button startButton;
    private TextView markerSizeLabel;
    private SeekBar markerSizeSeek;
    private WindowManager.LayoutParams panelParams;
    private View targetMarker;
    private WindowManager.LayoutParams markerParams;
    private TextView markerButton;
    private boolean gestureInFlight = false;
    private boolean destroyed = false;
    private boolean screenOffReceiverRegistered = false;
    private final BroadcastReceiver screenOffReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) stopRun("نمایشگر خاموش شد؛ اجرا متوقف شد");
        }
    };
    private long activeRunToken = -1L;
    private long lastDispatchElapsed = 0L;
    private long lastPanelUpdateElapsed = 0L;
    private int activePointIndex = 0;
    private int activeScreenWidth = 0;
    private int activeScreenHeight = 0;
    private List<TapPoint> activePoints;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (destroyed) return;
            try {
                SharedState state = readState();
                if (state.countingDown) {
                    long remaining = state.startAtElapsed - SystemClock.elapsedRealtime();
                    if (remaining > 0) {
                        updatePanel("شروع تا " + ((remaining + 999) / 1000) + " ثانیه", false);
                        handler.postDelayed(this, 100);
                        return;
                    }
                    beginRun(state.runToken);
                    state = readState();
                }
                if (!state.running) {
                    updatePanel(state.status, false);
                    handler.postDelayed(this, 400);
                    return;
                }
                if (state.paused) {
                    updatePanel("مکث · " + state.done + " لمس", true);
                    handler.postDelayed(this, 200);
                    return;
                }
                PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
                if (power != null && !power.isInteractive()) {
                    stopRun("نمایشگر خاموش شد؛ اجرا متوقف شد");
                    return;
                }
                if (gestureInFlight) return;
                if (state.runToken != activeRunToken || activePoints == null) {
                    beginRun(state.runToken);
                    state = readState();
                    if (!state.running) return;
                }
                int[] size = screenSize();
                if (size[0] != activeScreenWidth || size[1] != activeScreenHeight) {
                    stopRun("ابعاد یا جهت نمایشگر تغییر کرد؛ اجرا متوقف شد");
                    return;
                }
                if (activePoints.isEmpty()) {
                    stopRun("مختصات معتبر نیست");
                    return;
                }
                long interval = Math.max(1, Math.min(6000, state.interval));
                long elapsed = SystemClock.elapsedRealtime() - lastDispatchElapsed;
                long wait = lastDispatchElapsed == 0L ? 0L : interval - elapsed;
                if (wait > 0L) {
                    handler.postDelayed(this, Math.min(wait, 100L));
                    return;
                }
                TapPoint point = activePoints.get(activePointIndex % activePoints.size());
                dispatchTap(point, state.runToken, interval);
            } catch (Exception e) {
                stopRun("خطای اجرا؛ متوقف شد");
            }
        }
    };

    private static final class SharedState {
        boolean running, countingDown, paused;
        int interval, limit, done;
        long startAtElapsed, runToken;
        String status;
    }

    private android.content.SharedPreferences prefs() {
        return getSharedPreferences("clicker_settings", MODE_PRIVATE);
    }

    private SharedState readState() {
        android.content.SharedPreferences p = prefs();
        SharedState s = new SharedState();
        s.running = p.getBoolean("running", false);
        s.countingDown = p.getBoolean("counting_down", false);
        s.paused = p.getBoolean("paused", false);
        s.interval = p.getInt("interval", 250);
        s.limit = p.getInt("limit", 20);
        s.done = p.getInt("done", 0);
        s.startAtElapsed = p.getLong("start_at_elapsed", 0L);
        s.runToken = p.getLong("run_token", 0L);
        s.status = p.getString("status_message", "متوقف");
        return s;
    }

    private int[] screenSize() {
        Point point = new Point();
        if (windowManager != null && windowManager.getDefaultDisplay() != null) windowManager.getDefaultDisplay().getRealSize(point);
        return new int[]{point.x, point.y};
    }

    private void beginRun(long token) {
        int[] size = screenSize();
        try {
            activePoints = TapPoint.parse(prefs().getString("points", ""), size[0], size[1]);
        } catch (Exception e) {
            stopRun(e.getMessage() == null ? "مختصات نامعتبر است" : e.getMessage());
            return;
        }
        activeRunToken = token;
        activePointIndex = 0;
        lastDispatchElapsed = 0L;
        lastPanelUpdateElapsed = 0L;
        gestureInFlight = false;
        activeScreenWidth = size[0];
        activeScreenHeight = size[1];
        prefs().edit().putBoolean("counting_down", false).putBoolean("running", true)
                .putBoolean("paused", false).putString("status_message", "در حال اجرا").apply();
        updatePanel("در حال اجرا", false);
    }

    private void dispatchTap(TapPoint point, long token, long interval) {
        Path path = new Path();
        path.moveTo(point.x, point.y);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 1)).build();
        gestureInFlight = true;
        lastDispatchElapsed = SystemClock.elapsedRealtime();

        boolean accepted = dispatchGesture(gesture, new GestureResultCallback() {
            @Override public void onCompleted(GestureDescription description) {
                gestureInFlight = false;
                SharedState current = readState();
                if (!current.running || current.runToken != token || activeRunToken != token) return;
                int done = current.done + 1;
                prefs().edit().putInt("done", done)
                        .putInt("point_index", (activePointIndex + 1) % activePoints.size())
                        .putString("status_message", "در حال اجرا").apply();
                activePointIndex = (activePointIndex + 1) % activePoints.size();
                long panelNow = SystemClock.elapsedRealtime();
                if (done == 1 || done % 10 == 0 || panelNow - lastPanelUpdateElapsed >= 100L) {
                    updatePanel("در حال اجرا · " + done + " لمس", current.paused);
                    lastPanelUpdateElapsed = panelNow;
                }
                if (current.limit > 0 && done >= current.limit) {
                    stopRun("تعداد لمس کامل شد");
                    return;
                }
                if (current.paused) handler.postDelayed(ticker, 200);
                else {
                    long spent = SystemClock.elapsedRealtime() - lastDispatchElapsed;
                    handler.postDelayed(ticker, Math.max(0L, interval - spent));
                }
            }

            @Override public void onCancelled(GestureDescription description) {
                gestureInFlight = false;
                SharedState current = readState();
                if (current.running && current.runToken == token) stopRun("لمس توسط سیستم لغو شد؛ اجرا متوقف شد");
            }
        }, handler);

        if (!accepted) {
            gestureInFlight = false;
            stopRun("سیستم لمس را نپذیرفت؛ اجرا متوقف شد");
        }
    }

    private void stopRun(String message) {
        prefs().edit().putBoolean("running", false).putBoolean("counting_down", false)
                .putBoolean("paused", false).putString("status_message", message).apply();
        activeRunToken = -1L;
        handler.removeCallbacks(ticker);
        updatePanel(message, false);
        if (!destroyed) handler.postDelayed(ticker, 400);
    }

    private void updatePanel(String value, boolean paused) {
        if (statusText != null) statusText.setText(value);
        if (pauseButton != null) pauseButton.setText(paused ? "ادامه" : "مکث");
        if (startButton != null) startButton.setEnabled(!prefs().getBoolean("running", false) && !prefs().getBoolean("counting_down", false));
        if (pauseButton != null) pauseButton.setEnabled(prefs().getBoolean("running", false));
    }

    public static boolean isConnected() {
        return instance != null && !instance.destroyed;
    }

    public static void notifySettingsChanged() {
        TapAccessibilityService service = instance;
        if (service != null && !service.destroyed) {
            service.handler.removeCallbacks(service.ticker);
            service.handler.post(service.ticker);
            service.updatePanel(service.prefs().getString("status_message", "آماده"),
                    service.prefs().getBoolean("paused", false));
        }
    }

    public static void stopFromUi(String message) {
        TapAccessibilityService service = instance;
        if (service != null && !service.destroyed) service.stopRun(message);
    }

    public static boolean showTargetMarkerFromUi() {
        TapAccessibilityService service = instance;
        if (service == null || service.destroyed
                || service.prefs().getBoolean("running", false)
                || service.prefs().getBoolean("counting_down", false)) return false;
        service.ensureFloatingPanel();
        service.toggleTargetMarker();
        return service.targetMarker != null;
    }

    public static boolean showPanelFromUi() {
        TapAccessibilityService service = instance;
        if (service == null || service.destroyed) return false;
        service.ensureFloatingPanel();
        return service.floatingPanel != null;
    }

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        destroyed = false;
        instance = this;
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (!screenOffReceiverRegistered) {
            IntentFilter screenFilter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenOffReceiver, screenFilter, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(screenOffReceiver, screenFilter);
            screenOffReceiverRegistered = true;
        }
        SharedState previous = readState();
        if (previous.running || previous.countingDown) {
            prefs().edit().putBoolean("running", false).putBoolean("counting_down", false)
                    .putBoolean("paused", false).putString("status_message", "اتصال مجدد سرویس؛ اجرای قبلی متوقف شد").apply();
        }
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
            info.notificationTimeout = 100;
            info.flags = 0;
            setServiceInfo(info);
        }
        ensureFloatingPanel();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        // Intentionally do not inspect window content or event text.
    }

    @Override public void onInterrupt() {
        stopRun("سرویس توسط اندروید قطع شد");
    }

    @Override public void onDestroy() {
        destroyed = true;
        handler.removeCallbacks(ticker);
        if (screenOffReceiverRegistered) {
            try { unregisterReceiver(screenOffReceiver); } catch (Exception ignored) { }
            screenOffReceiverRegistered = false;
        }
        prefs().edit().putBoolean("running", false).putBoolean("counting_down", false)
                .putBoolean("paused", false).putString("status_message", "سرویس غیرفعال شد").apply();
        activeRunToken = -1L;
        removeTargetMarker();
        removeFloatingPanel();
        if (instance == this) instance = null;
        super.onDestroy();
    }

    private void ensureFloatingPanel() {
        if (floatingPanel != null || windowManager == null) return;
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        panel.setPadding(dp(10), dp(8), dp(10), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(22, 39, 37));
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), Color.rgb(61, 100, 92));
        panel.setBackground(bg);

        TextView dragHandle = new TextView(this);
        dragHandle.setText("⠿  کلیک‌یار · برای جابه‌جایی بکش");
        dragHandle.setTextColor(Color.WHITE);
        dragHandle.setTextSize(12);
        dragHandle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        dragHandle.setPadding(dp(6), dp(4), dp(6), dp(6));
        panel.addView(dragHandle, new LinearLayout.LayoutParams(dp(250), -2));

        statusText = new TextView(this);
        statusText.setTextColor(Color.rgb(220, 239, 233));
        statusText.setTextSize(12);
        statusText.setPadding(dp(6), dp(4), dp(6), dp(8));
        panel.addView(statusText, new LinearLayout.LayoutParams(dp(250), -2));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        startButton = panelButton("شروع", Color.rgb(19, 145, 88));
        startButton.setOnClickListener(v -> startManualFromPanel());
        row.addView(startButton, new LinearLayout.LayoutParams(0, dp(42), 1));

        pauseButton = panelButton("مکث", Color.rgb(72, 111, 124));
        pauseButton.setOnClickListener(v -> {
            SharedState s = readState();
            if (!s.running) return;
            boolean paused = !s.paused;
            prefs().edit().putBoolean("paused", paused)
                    .putString("status_message", paused ? "مکث شد" : "در حال اجرا").apply();
            notifySettingsChanged();
        });
        row.addView(pauseButton, new LinearLayout.LayoutParams(0, dp(42), 1));

        Button stop = panelButton("توقف", Color.rgb(184, 55, 60));
        stop.setOnClickListener(v -> stopRun("توقف اضطراری توسط کاربر"));
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(0, dp(42), 1);
        stopParams.leftMargin = dp(5);
        stopParams.rightMargin = dp(5);
        row.addView(stop, stopParams);

        Button close = panelButton("×", Color.rgb(65, 77, 75));
        close.setOnClickListener(v -> removeFloatingPanel());
        row.addView(close, new LinearLayout.LayoutParams(dp(42), dp(42)));
        panel.addView(row, new LinearLayout.LayoutParams(-1, -2));

        markerButton = panelButton("✥  تعیین محل لمس", Color.rgb(8, 126, 114));
        markerButton.setOnClickListener(v -> toggleTargetMarker());
        LinearLayout.LayoutParams markerButtonParams = new LinearLayout.LayoutParams(-1, dp(42));
        markerButtonParams.topMargin = dp(6);
        panel.addView(markerButton, markerButtonParams);

        markerSizeLabel = new TextView(this);
        markerSizeLabel.setTextColor(Color.rgb(220, 239, 233));
        markerSizeLabel.setTextSize(11);
        markerSizeLabel.setPadding(dp(4), dp(8), dp(4), 0);
        markerSizeSeek = new SeekBar(this);
        markerSizeSeek.setMax(64);
        int savedMarkerSize = Math.max(30, Math.min(94, prefs().getInt("marker_size_dp", 58)));
        markerSizeSeek.setProgress(savedMarkerSize - 30);
        updateMarkerSizeLabel(savedMarkerSize);
        markerSizeSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int value = 30 + progress;
                updateMarkerSizeLabel(value);
                if (fromUser) {
                    prefs().edit().putInt("marker_size_dp", value).apply();
                    resizeVisibleMarker(value);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        panel.addView(markerSizeLabel, new LinearLayout.LayoutParams(-1, -2));
        panel.addView(markerSizeSeek, new LinearLayout.LayoutParams(-1, dp(36)));

        panelParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.TOP | Gravity.END;
        panelParams.x = dp(12);
        panelParams.y = dp(150);

        dragHandle.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private int startX, startY;
            @Override public boolean onTouch(View v, MotionEvent event) {
                if (panelParams == null || floatingPanel == null) return false;
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX(); downY = event.getRawY();
                        startX = panelParams.x; startY = panelParams.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        panelParams.x = Math.max(0, startX - (int) (event.getRawX() - downX));
                        panelParams.y = Math.max(0, startY + (int) (event.getRawY() - downY));
                        try { windowManager.updateViewLayout(floatingPanel, panelParams); } catch (Exception ignored) { }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                }
                return false;
            }
        });

        try {
            windowManager.addView(panel, panelParams);
            floatingPanel = panel;
            updatePanel(prefs().getString("status_message", "آماده"), prefs().getBoolean("paused", false));
        } catch (Exception e) {
            floatingPanel = null;
            statusText = null;
            pauseButton = null;
            panelParams = null;
        }
    }

    private void toggleTargetMarker() {
        if (targetMarker != null) {
            removeTargetMarker();
            return;
        }
        if (prefs().getBoolean("running", false) || prefs().getBoolean("counting_down", false)) {
            updatePanel("برای جابه‌جایی نشانگر ابتدا اجرا را متوقف کن", prefs().getBoolean("paused", false));
            return;
        }
        int[] size = screenSize();
        List<TapPoint> points;
        try {
            points = TapPoint.parse(prefs().getString("points", ""), size[0], size[1]);
        } catch (Exception e) {
            points = java.util.Collections.singletonList(new TapPoint(size[0] / 2, size[1] / 2));
        }
        TapPoint current = points.get(0);
        FrameLayout marker = new FrameLayout(this);
        GradientDrawable markerOuter = new GradientDrawable();
        markerOuter.setShape(GradientDrawable.OVAL);
        markerOuter.setColor(Color.argb(72, 20, 184, 166));
        markerOuter.setStroke(dp(3), Color.WHITE);
        marker.setBackground(markerOuter);
        marker.setElevation(dp(12));
        marker.setContentDescription("نشانگر هدف؛ برای جابه‌جایی بکش و رها کن");

        int innerDiameter = Math.max(dp(22), (int) (dp(Math.max(30, Math.min(94,
                prefs().getInt("marker_size_dp", 58)))) * 0.66f));
        TextView targetGlyph = new TextView(this);
        targetGlyph.setText("⌖");
        targetGlyph.setTextColor(Color.WHITE);
        targetGlyph.setTextSize(30);
        targetGlyph.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        targetGlyph.setGravity(Gravity.CENTER);
        GradientDrawable markerInner = new GradientDrawable();
        markerInner.setShape(GradientDrawable.OVAL);
        markerInner.setColor(Color.rgb(8, 126, 114));
        markerInner.setStroke(dp(1), Color.rgb(173, 255, 242));
        targetGlyph.setBackground(markerInner);
        marker.addView(targetGlyph, new FrameLayout.LayoutParams(
                innerDiameter, innerDiameter, Gravity.CENTER));
        int markerSize = Math.max(30, Math.min(94, prefs().getInt("marker_size_dp", 58)));
        int diameter = dp(markerSize);
        markerParams = new WindowManager.LayoutParams(diameter, diameter,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        markerParams.gravity = Gravity.TOP | Gravity.LEFT;
        markerParams.x = Math.max(0, Math.min(size[0] - diameter, current.x - diameter / 2));
        markerParams.y = Math.max(0, Math.min(size[1] - diameter, current.y - diameter / 2));
        marker.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private int startX, startY;
            @Override public boolean onTouch(View v, MotionEvent event) {
                if (markerParams == null || targetMarker == null) return false;
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        startX = markerParams.x;
                        startY = markerParams.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        markerParams.x = Math.max(0, Math.min(size[0] - diameter,
                                startX + (int) (event.getRawX() - downX)));
                        markerParams.y = Math.max(0, Math.min(size[1] - diameter,
                                startY + (int) (event.getRawY() - downY)));
                        try { windowManager.updateViewLayout(targetMarker, markerParams); }
                        catch (Exception ignored) { }
                        return true;
                    case MotionEvent.ACTION_UP:
                        int x = Math.max(0, Math.min(size[0] - 1, markerParams.x + diameter / 2));
                        int y = Math.max(0, Math.min(size[1] - 1, markerParams.y + diameter / 2));
                        prefs().edit().putString("points", x + "," + y).apply();
                        removeTargetMarker();
                        updatePanel("محل لمس ذخیره شد: " + x + "," + y, false);
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        removeTargetMarker();
                        return true;
                }
                return false;
            }
        });
        try {
            windowManager.addView(marker, markerParams);
            targetMarker = marker;
            updatePanel("نشانگر را روی محل دلخواه بکش و رها کن", false);
        } catch (Exception e) {
            targetMarker = null;
            markerParams = null;
            updatePanel("نمایش نشانگر ممکن نشد؛ سرویس را بررسی کن", false);
        }
    }

    private void updateMarkerSizeLabel(int value) {
        if (markerSizeLabel != null) markerSizeLabel.setText("اندازه نشانگر: " + value + " dp");
    }

    private void resizeVisibleMarker(int value) {
        if (targetMarker == null || markerParams == null || windowManager == null) return;
        int oldSize = markerParams.width;
        int newSize = dp(value);
        int centerX = markerParams.x + oldSize / 2;
        int centerY = markerParams.y + oldSize / 2;
        markerParams.width = newSize;
        markerParams.height = newSize;
        markerParams.x = Math.max(0, Math.min(screenSize()[0] - newSize, centerX - newSize / 2));
        markerParams.y = Math.max(0, Math.min(screenSize()[1] - newSize, centerY - newSize / 2));
        try { windowManager.updateViewLayout(targetMarker, markerParams); } catch (Exception ignored) { }
    }

    private void startManualFromPanel() {
        SharedState current = readState();
        if (current.running || current.countingDown) {
            updatePanel("اجرا از قبل فعال است", current.paused);
            return;
        }
        int[] size = screenSize();
        try {
            List<TapPoint> points = TapPoint.parse(prefs().getString("points", ""), size[0], size[1]);
            if (points.isEmpty()) throw new IllegalArgumentException("ابتدا محل لمس را تعیین کن");
        } catch (Exception e) {
            updatePanel(e.getMessage() == null ? "محل لمس معتبر نیست" : e.getMessage(), false);
            return;
        }
        int interval = Math.max(1, Math.min(6000, prefs().getInt("interval", 250)));
        int limit = prefs().getInt("limit", 20);
        if (limit <= 0) {
            updatePanel("برای شروع از پنل، تعداد لمس محدود و بیشتر از صفر تنظیم کن", false);
            return;
        }
        long token = prefs().getLong("run_token", 0L) + 1L;
        prefs().edit().putInt("interval", interval).putInt("done", 0).putInt("point_index", 0)
                .putLong("run_token", token).putLong("start_at_elapsed", 0L)
                .putBoolean("running", true).putBoolean("counting_down", false)
                .putBoolean("paused", false).putString("status_message", "در حال اجرا").apply();
        updatePanel("در حال اجرا", false);
        notifySettingsChanged();
    }

    private void removeTargetMarker() {
        if (targetMarker != null && windowManager != null) {
            try { windowManager.removeView(targetMarker); } catch (Exception ignored) { }
        }
        targetMarker = null;
        markerParams = null;
    }

    private Button panelButton(String text, int color) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setMinHeight(dp(40));
        button.setPadding(dp(4), 0, dp(4), 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(9));
        button.setBackground(bg);
        return button;
    }

    private void removeFloatingPanel() {
        if (floatingPanel != null && windowManager != null) {
            try { windowManager.removeView(floatingPanel); } catch (Exception ignored) { }
        }
        floatingPanel = null;
        statusText = null;
        pauseButton = null;
        markerButton = null;
        startButton = null;
        markerSizeLabel = null;
        markerSizeSeek = null;
        panelParams = null;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
