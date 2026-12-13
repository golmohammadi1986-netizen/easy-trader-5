package com.moneypilot.easyclicker;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {
    private static final int ROUNDS = 5;
    private static final int IDLE = 0, WAITING = 1, READY = 2, FINISHED = 3;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final List<Long> results = new ArrayList<>();
    private TextView status, progress, stats, history;
    private Button action;
    private ToneGenerator tone;
    private int state = IDLE, round = 0, falseStarts = 0;
    private long cueAt;
    private final Runnable cue = new Runnable() {
        @Override public void run() {
            if (state != WAITING) return;
            state = READY;
            cueAt = SystemClock.elapsedRealtime();
            status.setText("همین حالا لمس کن!");
            status.setTextColor(Color.rgb(15, 125, 75));
            action.setText("لمس کن");
            action.setBackground(makeBg(Color.rgb(15, 145, 88), 20));
            signal();
        }
    };

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        tone = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90);
        build();
    }

    private void build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(22));
        root.setBackgroundColor(Color.rgb(244, 248, 246));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = text("واکنش‌یار", 28, Color.rgb(22,45,40), true);
        root.addView(title, params(-1, -2));
        TextView subtitle = text("تمرین سرعت واکنش و لمس دستی", 14, Color.rgb(94,112,106), false);
        LinearLayout.LayoutParams subp = params(-1,-2); subp.topMargin=dp(6); root.addView(subtitle,subp);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(18),dp(25),dp(18),dp(24));
        card.setBackground(makeBg(Color.WHITE,22));
        LinearLayout.LayoutParams cp=params(-1,0); cp.weight=1; cp.topMargin=dp(26); cp.bottomMargin=dp(16); root.addView(card,cp);

        progress=text("آماده‌ای؟",17,Color.rgb(94,112,106),true);
        progress.setGravity(Gravity.CENTER);
        card.addView(progress,params(-1,-2));

        status=text("برای شروع، دکمه را لمس کن",22,Color.rgb(22,45,40),true);
        status.setGravity(Gravity.CENTER);
        status.setMinHeight(dp(105));
        status.setPadding(dp(8),dp(18),dp(8),dp(18));
        LinearLayout.LayoutParams st=params(-1,-2); st.topMargin=dp(18); card.addView(status,st);

        action=button("شروع تمرین",Color.rgb(8,126,114));
        LinearLayout.LayoutParams ap=params(-1,dp(82)); ap.topMargin=dp(16); card.addView(action,ap);
        action.setOnClickListener(v -> onAction());

        stats=text("میانگین واکنش: —",18,Color.rgb(22,45,40),true);
        stats.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp=params(-1,-2); sp.topMargin=dp(22); card.addView(stats,sp);

        history=text("۵ مرحله در هر تمرین",14,Color.rgb(94,112,106),false);
        history.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp=params(-1,-2); hp.topMargin=dp(12); card.addView(history,hp);

        TextView note=text("روش تمرین: پس از شروع، منتظر علامت سبز بمان و فقط بعد از آن دکمه را لمس کن. لمس زودهنگام خطا محسوب می‌شود.",13,Color.rgb(105,119,113),false);
        note.setGravity(Gravity.CENTER);
        note.setLineSpacing(dp(3),1.05f);
        root.addView(note,params(-1,-2));

        TextView privacy=text("بدون اینترنت، بدون دسترسی شناور و بدون لمس خودکار در برنامه‌های دیگر",12,Color.rgb(105,119,113),false);
        privacy.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams pp=params(-1,-2); pp.topMargin=dp(10); root.addView(privacy,pp);

        setContentView(root);
        getWindow().setStatusBarColor(Color.rgb(244,248,246));
        getWindow().setNavigationBarColor(Color.rgb(244,248,246));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }

    private void onAction() {
        if (state == IDLE || state == FINISHED) { startSession(); return; }
        if (state == WAITING) {
            handler.removeCallbacks(cue);
            falseStarts++;
            status.setText("زود لمس کردی؛ دوباره منتظر علامت سبز بمان");
            status.setTextColor(Color.rgb(180,95,20));
            action.setText("منتظرم");
            handler.postDelayed(() -> scheduleCue(), 650);
            return;
        }
        if (state == READY) {
            long ms = Math.max(0, SystemClock.elapsedRealtime() - cueAt);
            results.add(ms);
            if (round < ROUNDS) round++;
            updateStats(ms);
            if (round >= ROUNDS) finishSession();
            else {
                state = WAITING;
                status.setText(String.format(Locale.US,"ثبت شد: %d میلی‌ثانیه",ms));
                status.setTextColor(Color.rgb(22,45,40));
                action.setText("مرحله بعد");
                action.setBackground(makeBg(Color.rgb(65,94,111),20));
                handler.postDelayed(() -> scheduleCue(), 850);
            }
        }
    }

    private void startSession() {
        handler.removeCallbacks(cue);
        results.clear(); round=1; falseStarts=0; state=WAITING;
        stats.setText("میانگین واکنش: —");
        history.setText("خطای لمس زودهنگام: ۰");
        progress.setText("مرحله ۱ از " + ROUNDS);
        status.setText("منتظر علامت سبز بمان...");
        status.setTextColor(Color.rgb(94,112,106));
        action.setText("منتظرم");
        action.setBackground(makeBg(Color.rgb(65,94,111),20));
        scheduleCue();
    }

    private void scheduleCue() {
        if (state != WAITING) state=WAITING;
        status.setText("منتظر علامت سبز بمان...");
        action.setText("منتظرم");
        action.setBackground(makeBg(Color.rgb(65,94,111),20));
        handler.postDelayed(cue, 1200 + random.nextInt(2301));
    }

    private void updateStats(long latest) {
        long sum=0; for(long v:results) sum+=v;
        long avg=sum/results.size();
        stats.setText(String.format(Locale.US,"آخرین واکنش: %d ms\nمیانگین: %d ms",latest,avg));
        progress.setText("مرحله " + round + " از " + ROUNDS);
        history.setText("ثبت‌شده: " + results.size() + "  |  لمس زودهنگام: " + falseStarts);
    }

    private void finishSession() {
        state=FINISHED;
        long sum=0; for(long v:results) sum+=v;
        long avg=sum/results.size();
        status.setText("تمرین تمام شد");
        status.setTextColor(Color.rgb(15,125,75));
        progress.setText("نتیجه ۵ مرحله");
        stats.setText(String.format(Locale.US,"میانگین واکنش: %d ms",avg));
        history.setText("خطای لمس زودهنگام: " + falseStarts);
        action.setText("تمرین دوباره");
        action.setBackground(makeBg(Color.rgb(8,126,114),20));
    }

    private void signal() {
        try {
            Vibrator v=(Vibrator)getSystemService(Context.VIBRATOR_SERVICE);
            if(v!=null && v.hasVibrator()) {
                if(Build.VERSION.SDK_INT>=26) v.vibrate(VibrationEffect.createOneShot(90,VibrationEffect.DEFAULT_AMPLITUDE));
                else v.vibrate(90);
            }
        } catch(Exception ignored) {}
        try { tone.startTone(ToneGenerator.TONE_PROP_BEEP,140); } catch(Exception ignored) {}
    }

    private GradientDrawable makeBg(int color,int radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private TextView text(String s,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private LinearLayout.LayoutParams params(int w,int h) {
        return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));
    }
    private int dp(int n) { return (int)(n*getResources().getDisplayMetrics().density+0.5f); }
    private Button button(String s,int c) {
        Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(20);
        b.setTextColor(Color.WHITE); b.setMinHeight(dp(64)); b.setBackground(makeBg(c,20)); return b;
    }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null); if(tone!=null)tone.release(); super.onDestroy();
    }
}
