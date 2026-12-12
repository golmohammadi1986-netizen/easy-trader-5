package com.moneypilot.easyclicker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.AlarmManager;
import android.app.TimePickerDialog;
import android.app.PendingIntent;
import android.Manifest;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Point;
import android.net.Uri;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.Date;
import java.text.DateFormat;

import java.util.List;

public class MainActivity extends Activity {
    private static final String PREFS = "clicker_settings";
    private static final int INK = Color.rgb(24, 42, 40);
    private static final int MUTED = Color.rgb(94, 112, 107);
    private static final int TEAL = Color.rgb(8, 126, 114);
    private static final int RED = Color.rgb(184, 55, 60);
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    private SharedPreferences prefs;
    private EditText intervalInput, limitInput, countdownInput;
    private TextView pointStatus;
    private Button choosePointButton;
    private TextView serviceStatus, runStatus, screenStatus;
    private Button acceptButton, startButton, enableButton, pauseButton, reminderButton;
    private TextView reminderStatus;
    private boolean consentAccepted;

    private final Runnable refreshRunnable = new Runnable() {
        @Override public void run() {
            refreshStatus();
            uiHandler.postDelayed(this, 500);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!prefs.contains("points")) {
            int[] initialSize = screenSize();
            prefs.edit().putString("points", (initialSize[0] / 2) + "," + (initialSize[1] / 2)).apply();
        }
        consentAccepted = prefs.getBoolean("consent_accepted", false);
        // Never resume an old run after a process restart.
        if (prefs.getBoolean("running", false) || prefs.getBoolean("counting_down", false)) {
            prefs.edit().putBoolean("running", false).putBoolean("counting_down", false)
                    .putBoolean("paused", false).putString("status_message", "اجرای قبلی برای ایمنی متوقف شد").apply();
        }
        buildUi();
        applyConsentState();
        refreshStatus();
    }

    @Override protected void onResume() {
        super.onResume();
        if (pointStatus != null) updatePointStatus();
        refreshStatus();
        uiHandler.removeCallbacks(refreshRunnable);
        uiHandler.post(refreshRunnable);
    }

    @Override protected void onPause() {
        uiHandler.removeCallbacks(refreshRunnable);
        super.onPause();
    }

    private void buildUi() {
        final int pad = dp(18);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(243, 247, 245));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(pad, pad, pad, dp(28));
        scroll.addView(root);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int left = 0, top = 0, right = 0, bottom = 0;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                left = bars.left; top = bars.top; right = bars.right; bottom = bars.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            view.setPadding(pad + left, pad + top, pad + right, dp(28) + bottom);
            return insets;
        });

        TextView title = new TextView(this);
        title.setText("کلیک‌یار");
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(INK);
        root.addView(title, matchWrap());

        TextView subtitle = body("ابزار عمومی لمس خودکار اندروید · سازگار با همراه اول و سایر اپراتورها");
        subtitle.setPadding(0, dp(3), 0, dp(16));
        root.addView(subtitle, matchWrap());

        LinearLayout disclosure = card();
        addSectionTitle(disclosure, "شفافیت و اجازه استفاده");
        disclosure.addView(body("این برنامه فقط لمس‌هایی را اجرا می‌کند که خودت با نشانگر و تنظیمات مشخص می‌کنی. "
                + "برای اجرای لمس از سرویس دسترس‌پذیری اندروید استفاده می‌شود؛ محتوای صفحه، متن‌ها، رمزها "
                + "یا اطلاعات برنامه‌های دیگر خوانده یا ضبط نمی‌شوند. هیچ داده‌ای از گوشی ارسال نمی‌شود "
                + "و برنامه مجوز اینترنت ندارد. سرویس را هر زمان بخواهی می‌توانی از تنظیمات اندروید خاموش کنی. "
                + "فقط در برنامه‌ها و موقعیت‌هایی استفاده کن که لمس خودکار در آن‌ها مجاز است."), matchWrap());
        acceptButton = button(consentAccepted ? "اجازه استفاده تأیید شده است" : "متوجه شدم و می‌پذیرم", TEAL);
        acceptButton.setOnClickListener(v -> {
            prefs.edit().putBoolean("consent_accepted", true).apply();
            consentAccepted = true;
            applyConsentState();
            refreshStatus();
        });
        LinearLayout.LayoutParams acceptParams = matchWrap();
        acceptParams.topMargin = dp(10);
        disclosure.addView(acceptButton, acceptParams);
        root.addView(disclosure, sectionParams());

        LinearLayout statusCard = card();
        addSectionTitle(statusCard, "وضعیت دستگاه");
        serviceStatus = body("وضعیت سرویس: در حال بررسی");
        runStatus = body("وضعیت اجرا: متوقف");
        screenStatus = body("ابعاد نمایشگر: —");
        statusCard.addView(serviceStatus, matchWrap());
        statusCard.addView(runStatus, matchWrap());
        statusCard.addView(screenStatus, matchWrap());
        root.addView(statusCard, sectionParams());

        LinearLayout settingsCard = card();
        addSectionTitle(settingsCard, "تنظیمات لمس");
        pointStatus = body("محل لمس هنوز انتخاب نشده است.");
        settingsCard.addView(pointStatus, matchWrap());
        choosePointButton = button("✥ انتخاب محل لمس با نشانگر", TEAL);
        choosePointButton.setOnClickListener(v -> {
            if (!consentAccepted || !isAccessibilityServiceEnabled()) {
                toast("ابتدا سرویس دسترس‌پذیری را فعال کن.");
            } else if (!TapAccessibilityService.showTargetMarkerFromUi()) {
                toast("سرویس آماده نیست یا اجرا فعال است؛ ابتدا اجرا را متوقف کن.");
            } else {
                toast("نشانگر را روی محل دلخواه بکش و رها کن.");
            }
        });
        LinearLayout.LayoutParams choosePointParams = matchWrap();
        choosePointParams.topMargin = dp(8);
        settingsCard.addView(choosePointButton, choosePointParams);

        intervalInput = numberField(settingsCard, "فاصله بین لمس‌ها (۱ تا ۶۰۰۰ میلی‌ثانیه)", String.valueOf(prefs.getInt("interval", 250)));
        limitInput = numberField(settingsCard, "تعداد لمس (۰ = بدون محدودیت)", String.valueOf(prefs.getInt("limit", 20)));
        countdownInput = numberField(settingsCard, "شمارش معکوس شروع (۰ تا ۶۰ ثانیه)", String.valueOf(prefs.getInt("countdown", 3)));

        TextView hint = body("محل لمس را فقط با نشانگر شناور انتخاب کن؛ نشانگر را بکش و روی نقطه دلخواه رها کن. "
                + "فاصله ۱ تا ۶۰۰۰ میلی‌ثانیه قابل تنظیم است؛ به‌دلیل محدودیت زمان اجرای لمس اندروید، این مقدار هدف زمان‌بندی است؛ اندروید و سخت‌افزار ممکن است به‌دلیل زمان تزریق لمس و زمان‌بندی سیستم فاصله واقعی بیشتری ایجاد کنند و ۱ میلی‌ثانیه تضمین‌شده نیست. "
                + "اجرای لمس روی خود گوشی انجام می‌شود و به اینترنت یا اپراتور سیم‌کارت وابسته نیست؛ همراه اول فقط بر سرعت پاسخ‌گویی برنامه‌های آنلاین اثر می‌گذارد.");
        hint.setPadding(0, dp(10), 0, 0);
        settingsCard.addView(hint, matchWrap());
        root.addView(settingsCard, sectionParams());

        LinearLayout reminderCard = card();
        addSectionTitle(reminderCard, "یادآور زمان شروع");
        reminderStatus = body("یادآوری فعالی تنظیم نشده است. در زمان انتخاب‌شده فقط اعلان دریافت می‌کنی؛ شروع لمس همچنان باید با زدن دکمه شروع توسط خودت انجام شود.");
        reminderCard.addView(reminderStatus, matchWrap());
        reminderButton = button("تنظیم یادآور", TEAL);
        reminderButton.setOnClickListener(v -> showReminderPicker());
        LinearLayout.LayoutParams reminderParams = matchWrap();
        reminderParams.topMargin = dp(8);
        reminderCard.addView(reminderButton, reminderParams);
        Button cancelReminderButton = button("لغو یادآور", Color.rgb(231, 239, 235));
        cancelReminderButton.setTextColor(INK);
        cancelReminderButton.setOnClickListener(v -> cancelReminder());
        LinearLayout.LayoutParams cancelReminderParams = matchWrap();
        cancelReminderParams.topMargin = dp(6);
        reminderCard.addView(cancelReminderButton, cancelReminderParams);
        root.addView(reminderCard, sectionParams());
        updateReminderStatus();

        LinearLayout permissionCard = card();
        addSectionTitle(permissionCard, "فعال‌سازی سرویس");
        TextView permissionHint = body("برای اجرای لمس، اندروید باید سرویس این برنامه را به‌صورت دستی و از تنظیمات خودش فعال کند. "
                + "این برنامه نمی‌تواند این اجازه را به‌جای تو فعال کند. اگر اندروید ۱۳ یا بالاتر به‌دلیل نصب مستقیم APK دسترسی را قفل کرد، "
                + "ابتدا تلاش کن سرویس را فعال کنی؛ سپس در اطلاعات برنامه از منوی ⋮ گزینه Allow restricted settings را انتخاب کن. "
                + "این اجازه حساس است؛ فقط وقتی ادامه بده که به منبع و سازنده برنامه اعتماد داری.");
        permissionCard.addView(permissionHint, matchWrap());
        enableButton = button("باز کردن تنظیمات دسترس‌پذیری", TEAL);
        enableButton.setOnClickListener(v -> openAccessibilitySettings());
        LinearLayout.LayoutParams buttonParams = matchWrap();
        buttonParams.topMargin = dp(10);
        permissionCard.addView(enableButton, buttonParams);
        Button appInfoButton = button("اطلاعات برنامه و اجازه‌های محدود", Color.rgb(65, 94, 111));
        appInfoButton.setOnClickListener(v -> {
            Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(details);
        });
        LinearLayout.LayoutParams appInfoParams = matchWrap();
        appInfoParams.topMargin = dp(8);
        permissionCard.addView(appInfoButton, appInfoParams);
        root.addView(permissionCard, sectionParams());

        LinearLayout actions = card();
        addSectionTitle(actions, "کنترل اجرا");
        startButton = button("شروع با شمارش معکوس", TEAL);
        startButton.setOnClickListener(v -> beginStart());
        actions.addView(startButton, matchWrap());

        pauseButton = button("مکث / ادامه", Color.rgb(65, 94, 111));
        pauseButton.setOnClickListener(v -> togglePause());
        LinearLayout.LayoutParams actionParams = matchWrap();
        actionParams.topMargin = dp(8);
        actions.addView(pauseButton, actionParams);

        Button stopButton = button("توقف اضطراری", RED);
        stopButton.setOnClickListener(v -> stopNow("توقف اضطراری توسط کاربر"));
        LinearLayout.LayoutParams stopParams = matchWrap();
        stopParams.topMargin = dp(8);
        actions.addView(stopButton, stopParams);

        Button panelButton = button("نمایش دوباره پنل شناور", Color.rgb(65, 94, 111));
        panelButton.setOnClickListener(v -> {
            if (!consentAccepted || !isAccessibilityServiceEnabled()) toast("ابتدا اجازه استفاده و سرویس دسترس‌پذیری را فعال کن.");
            else if (!TapAccessibilityService.showPanelFromUi()) toast("سرویس هنوز آماده نیست؛ یک‌بار آن را خاموش و روشن کن.");
        });
        LinearLayout.LayoutParams panelParams = matchWrap();
        panelParams.topMargin = dp(8);
        actions.addView(panelButton, panelParams);

        Button saveButton = button("ذخیره تنظیمات", Color.rgb(231, 239, 235));
        saveButton.setTextColor(INK);
        saveButton.setOnClickListener(v -> saveSettings());
        LinearLayout.LayoutParams saveParams = matchWrap();
        saveParams.topMargin = dp(8);
        actions.addView(saveButton, saveParams);
        root.addView(actions, sectionParams());

        TextView footer = body("نکته ایمنی: ابتدا مختصات را در یک برنامه بی‌خطر آزمایش کن. "
                + "این ابزار سفارش ثبت نمی‌کند، زمان مجاز برنامه‌های دیگر را دور نمی‌زند و برای جلو افتادن از صف یا دور زدن محدودیت‌ها طراحی نشده است.");
        footer.setTextColor(Color.rgb(139, 76, 43));
        footer.setPadding(dp(4), dp(4), dp(4), dp(14));
        root.addView(footer, matchWrap());

        setContentView(scroll);
        getWindow().setStatusBarColor(Color.rgb(243, 247, 245));
        getWindow().setNavigationBarColor(Color.rgb(243, 247, 245));
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        } else if (android.os.Build.VERSION.SDK_INT >= 23) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(15), dp(14), dp(15), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), Color.rgb(218, 229, 224));
        box.setBackground(bg);
        return box;
    }

    private void addSectionTitle(LinearLayout parent, String value) {
        TextView title = new TextView(this);
        title.setText(value);
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(INK);
        title.setPadding(0, 0, 0, dp(8));
        parent.addView(title, matchWrap());
    }

    private TextView body(String value) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(13);
        text.setTextColor(MUTED);
        text.setLineSpacing(dp(2), 1.05f);
        return text;
    }

    private TextView label(String value) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(13);
        text.setTextColor(INK);
        text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }

    private EditText numberField(LinearLayout parent, String title, String value) {
        parent.addView(label(title), matchWrap());
        EditText input = new EditText(this);
        input.setText(value);
        input.setSingleLine(true);
        input.setTextSize(16);
        input.setTextColor(INK);
        input.setTextDirection(View.TEXT_DIRECTION_LTR);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setPadding(dp(12), dp(8), dp(12), dp(8));
        input.setBackground(tintBox());
        LinearLayout.LayoutParams p = matchWrap();
        p.topMargin = dp(4);
        p.bottomMargin = dp(10);
        parent.addView(input, p);
        return input;
    }

    private GradientDrawable tintBox() {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(247, 250, 248));
        bg.setCornerRadius(dp(10));
        bg.setStroke(dp(1), Color.rgb(211, 224, 218));
        return bg;
    }

    private Button button(String text, int color) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTextColor(color == Color.rgb(231, 239, 235) ? INK : Color.WHITE);
        b.setMinHeight(dp(48));
        b.setBackground(round(color));
        return b;
    }

    private GradientDrawable round(int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(12));
        return bg;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams sectionParams() {
        LinearLayout.LayoutParams p = matchWrap();
        p.bottomMargin = dp(12);
        return p;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int[] screenSize() {
        Point point = new Point();
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (wm != null && wm.getDefaultDisplay() != null) wm.getDefaultDisplay().getRealSize(point);
        return new int[]{point.x, point.y};
    }

    private void updatePointStatus() {
        if (pointStatus == null || prefs == null) return;
        int[] size = screenSize();
        try {
            List<TapPoint> selected = TapPoint.parse(prefs.getString("points", ""), size[0], size[1]);
            TapPoint p = selected.get(0);
            pointStatus.setText("محل لمس انتخاب‌شده: " + p.x + "، " + p.y);
        } catch (Exception e) {
            pointStatus.setText("محل لمس انتخاب نشده؛ دکمه انتخاب محل لمس را بزن.");
        }
    }

    private void applyConsentState() {
        acceptButton.setEnabled(!consentAccepted);
        acceptButton.setAlpha(consentAccepted ? 0.55f : 1f);
        boolean enabled = consentAccepted;
        enableButton.setEnabled(enabled);
        startButton.setEnabled(enabled);
        pauseButton.setEnabled(enabled);
        if (choosePointButton != null) choosePointButton.setEnabled(enabled);
        intervalInput.setEnabled(enabled);
        limitInput.setEnabled(enabled);
        countdownInput.setEnabled(enabled);
        if (reminderButton != null) reminderButton.setEnabled(enabled);
    }

    private boolean isAccessibilityServiceEnabled() {
        if (Settings.Secure.getInt(getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 0) != 1) return false;
        String enabledServices = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (TextUtils.isEmpty(enabledServices)) return false;
        ComponentName expected = new ComponentName(this, TapAccessibilityService.class);
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString(enabledServices);
        for (String item : splitter) {
            ComponentName component = ComponentName.unflattenFromString(item);
            if (expected.equals(component)) return true;
        }
        return false;
    }

    private void openAccessibilitySettings() {
        if (!consentAccepted) {
            toast("ابتدا متن شفافیت را بپذیر.");
            return;
        }
        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
    }

    private void beginStart() {
        if (!consentAccepted) {
            toast("ابتدا متن شفافیت را بپذیر.");
            return;
        }
        if (prefs.getBoolean("running", false) || prefs.getBoolean("counting_down", false)) {
            toast("یک اجرا فعال است؛ ابتدا آن را متوقف کن.");
            return;
        }
        if (!isAccessibilityServiceEnabled()) {
            toast("ابتدا سرویس دسترس‌پذیری را در تنظیمات اندروید فعال کن.");
            return;
        }
        if (!TapAccessibilityService.isConnected()) {
            toast("سرویس هنوز آماده نشده است؛ چند ثانیه صبر کن یا آن را یک‌بار خاموش و روشن کن.");
            return;
        }

        final int[] size = screenSize();
        final List<TapPoint> points;
        final int interval, limit, countdown;
        try {
            points = TapPoint.parse(prefs.getString("points", ""), size[0], size[1]);
            interval = parseInt(intervalInput, "فاصله");
            limit = parseInt(limitInput, "تعداد");
            countdown = parseInt(countdownInput, "شمارش معکوس");
            if (interval < 1 || interval > 6000) throw new IllegalArgumentException("فاصله باید بین ۱ تا ۶۰۰۰ میلی‌ثانیه باشد.");
            if (limit < 0 || limit > 10000) throw new IllegalArgumentException("تعداد باید بین صفر تا ۱۰۰۰۰ باشد.");
            if (countdown < 0 || countdown > 60) throw new IllegalArgumentException("شمارش معکوس باید بین صفر تا ۶۰ ثانیه باشد.");
        } catch (Exception e) {
            toast(e.getMessage() == null ? "تنظیمات معتبر نیست." : e.getMessage());
            return;
        }

        Runnable begin = () -> {
            long token = prefs.getLong("run_token", 0L) + 1L;
            prefs.edit().putInt("interval", interval).putInt("limit", limit).putInt("countdown", countdown)
                    .putInt("done", 0).putInt("point_index", 0).putLong("run_token", token)
                    .putLong("start_at_elapsed", SystemClock.elapsedRealtime() + countdown * 1000L)
                    .putBoolean("running", false).putBoolean("counting_down", true).putBoolean("paused", false)
                    .putString("status_message", countdown == 0 ? "در حال آماده‌سازی" : "شمارش معکوس آغاز شد")
                    .apply();
            TapAccessibilityService.notifySettingsChanged();
            toast("شروع زمان‌بندی شد؛ برای توقف از پنل شناور استفاده کن.");
            refreshStatus();
        };

        if (limit == 0) {
            new AlertDialog.Builder(this).setTitle("اجرای بدون محدودیت")
                    .setMessage("تعداد لمس‌ها محدود نمی‌شود و فقط با توقف دستی پایان می‌یابد. مطمئن شو پنل توقف در دسترس است.")
                    .setNegativeButton("انصراف", null)
                    .setPositiveButton("تأیید و شروع", (dialog, which) -> begin.run()).show();
        } else begin.run();
    }

    private void showReminderPicker() {
        if (!consentAccepted) { toast("ابتدا متن شفافیت را بپذیر."); return; }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7302);
            toast("اجازه اعلان را بده و دوباره روی تنظیم یادآور بزن.");
            return;
        }
        Calendar now = Calendar.getInstance();
        new TimePickerDialog(this, (view, hour, minute) -> {
            Calendar target = Calendar.getInstance();
            target.set(Calendar.HOUR_OF_DAY, hour);
            target.set(Calendar.MINUTE, minute);
            target.set(Calendar.SECOND, 0);
            target.set(Calendar.MILLISECOND, 0);
            if (target.getTimeInMillis() <= System.currentTimeMillis()) target.add(Calendar.DAY_OF_YEAR, 1);
            scheduleReminder(target.getTimeInMillis());
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show();
    }

    private void scheduleReminder(long triggerAtMillis) {
        AlarmManager alarms = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (alarms == null) { toast("زمان‌بندی یادآور در این دستگاه در دسترس نیست."); return; }
        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pending = PendingIntent.getBroadcast(this, 7301, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending);
        prefs.edit().putLong("reminder_at", triggerAtMillis).apply();
        updateReminderStatus();
        toast("یادآور ثبت شد؛ در آن زمان فقط اعلان می‌آید و شروع دستی است.");
    }

    private void cancelReminder() {
        AlarmManager alarms = (AlarmManager) getSystemService(ALARM_SERVICE);
        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pending = PendingIntent.getBroadcast(this, 7301, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (alarms != null) alarms.cancel(pending);
        pending.cancel();
        prefs.edit().remove("reminder_at").apply();
        updateReminderStatus();
        toast("یادآور لغو شد.");
    }

    private void updateReminderStatus() {
        if (reminderStatus == null || prefs == null) return;
        long at = prefs.getLong("reminder_at", 0L);
        if (at <= System.currentTimeMillis()) {
            reminderStatus.setText("یادآوری فعالی تنظیم نشده است. در زمان انتخاب‌شده فقط اعلان دریافت می‌کنی؛ شروع لمس همچنان باید با زدن دکمه شروع توسط خودت انجام شود.");
        } else {
            reminderStatus.setText("یادآور بعدی: " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(at))
                    + "\nاین اعلان فقط برنامه را باز می‌کند؛ هیچ لمسی خودکار شروع نمی‌شود.");
        }
    }

    private int parseInt(EditText input, String name) {
        String value = TapPoint.normalizeDigits(input.getText().toString().trim());
        if (value.isEmpty()) throw new IllegalArgumentException(name + " را وارد کن.");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " باید عدد صحیح باشد.");
        }
    }

    private void saveSettings() {
        if (!consentAccepted) {
            toast("ابتدا متن شفافیت را بپذیر.");
            return;
        }
        if (prefs.getBoolean("running", false) || prefs.getBoolean("counting_down", false)) {
            toast("برای تغییر تنظیمات، ابتدا اجرا را متوقف کن.");
            return;
        }
        int[] size = screenSize();
        try {
            TapPoint.parse(prefs.getString("points", ""), size[0], size[1]);
            int interval = parseInt(intervalInput, "فاصله");
            int limit = parseInt(limitInput, "تعداد");
            int countdown = parseInt(countdownInput, "شمارش معکوس");
            if (interval < 1 || interval > 6000 || limit < 0 || limit > 10000 || countdown < 0 || countdown > 60) {
                throw new IllegalArgumentException("مقادیر خارج از محدوده مجاز هستند.");
            }
            prefs.edit().putInt("interval", interval).putInt("limit", limit).putInt("countdown", countdown).apply();
            toast("تنظیمات ذخیره شد.");
        } catch (Exception e) {
            toast(e.getMessage() == null ? "تنظیمات معتبر نیست." : e.getMessage());
        }
    }

    private void togglePause() {
        if (!prefs.getBoolean("running", false)) {
            toast("پس از شروع اجرا می‌توانی مکث کنی.");
            return;
        }
        boolean paused = !prefs.getBoolean("paused", false);
        prefs.edit().putBoolean("paused", paused).putString("status_message", paused ? "مکث شد" : "ادامه اجرا").apply();
        TapAccessibilityService.notifySettingsChanged();
        refreshStatus();
    }

    private void stopNow(String message) {
        prefs.edit().putBoolean("running", false).putBoolean("counting_down", false)
                .putBoolean("paused", false).putString("status_message", message).apply();
        TapAccessibilityService.stopFromUi(message);
        refreshStatus();
        toast(message);
    }

    private void refreshStatus() {
        if (serviceStatus == null) return;
        boolean enabled = isAccessibilityServiceEnabled();
        boolean connected = TapAccessibilityService.isConnected();
        serviceStatus.setText("سرویس دسترس‌پذیری: " + (enabled ? (connected ? "فعال و آماده" : "فعال؛ در حال اتصال") : "غیرفعال"));
        int[] size = screenSize();
        updatePointStatus();
        screenStatus.setText("ابعاد نمایشگر: " + size[0] + " × " + size[1] + " پیکسل");
        String status = prefs.getString("status_message", "متوقف");
        int done = prefs.getInt("done", 0);
        boolean active = prefs.getBoolean("running", false) || prefs.getBoolean("counting_down", false);
        runStatus.setText("وضعیت اجرا: " + status + "  |  لمس موفق: " + done);
        if (startButton != null) startButton.setEnabled(consentAccepted && enabled && connected && !active);
        if (enableButton != null) enableButton.setEnabled(consentAccepted);
        if (pauseButton != null) pauseButton.setEnabled(consentAccepted && prefs.getBoolean("running", false));
        if (choosePointButton != null) choosePointButton.setEnabled(consentAccepted && !active);
        if (intervalInput != null) intervalInput.setEnabled(consentAccepted && !active);
        if (limitInput != null) limitInput.setEnabled(consentAccepted && !active);
        if (countdownInput != null) countdownInput.setEnabled(consentAccepted && !active);
    }

    private void toast(String value) {
        Toast.makeText(this, value, Toast.LENGTH_LONG).show();
    }
}
