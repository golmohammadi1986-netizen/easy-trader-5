package com.moneypilot.easyclicker;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.text.InputType;
import java.util.Locale;

public class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView clock, status, reaction;
    private EditText secondsInput;
    private Button start, pause, mark;
    private long deadline, remaining, alertAt;
    private boolean running, alerted, paused;
    private ToneGenerator tone;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!running || paused) return;
            long left = Math.max(0, deadline - SystemClock.elapsedRealtime());
            clock.setText(format(left));
            if (left == 0) {
                running = false;
                alerted = true;
                alertAt = SystemClock.elapsedRealtime();
                status.setText("زمان رسید — اقدام دستی");
                start.setText("شروع دوباره");
                pause.setEnabled(false);
                mark.setEnabled(true);
                signal();
                return;
            }
            handler.postDelayed(this, Math.min(30, Math.max(8, left % 1000 == 0 ? 30 : 16)));
        }
    };

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        tone = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90);
        build();
    }

    private void build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(24));
        root.setBackgroundColor(Color.rgb(244,248,246));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = text("زمان‌یار", 28, Color.rgb(22,45,40), true);
        root.addView(title, params(-1,-2));
        TextView sub = text("شمارش دقیق، هشدار فوری، ثبت زمان واکنش", 14, Color.rgb(94,112,106), false);
        LinearLayout.LayoutParams sp=params(-1,-2); sp.topMargin=dp(6); root.addView(sub,sp);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL); card.setGravity(Gravity.CENTER);
        card.setPadding(dp(18),dp(26),dp(18),dp(24));
        GradientDrawable bg=new GradientDrawable(); bg.setColor(Color.WHITE); bg.setCornerRadius(dp(22)); bg.setStroke(dp(1),Color.rgb(220,231,225)); card.setBackground(bg);
        LinearLayout.LayoutParams cp=params(-1,-2); cp.topMargin=dp(28); root.addView(card,cp);

        clock=text("00:05.000",48,Color.rgb(8,126,114),true);
        clock.setGravity(Gravity.CENTER); clock.setTextDirection(View.TEXT_DIRECTION_LTR);
        card.addView(clock,params(-1,-2));
        status=text("آماده",15,Color.rgb(94,112,106),true);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams st=params(-1,-2); st.topMargin=dp(12); card.addView(status,st);

        TextView label=text("زمان شمارش معکوس (ثانیه)",14,Color.rgb(30,52,47),true);
        LinearLayout.LayoutParams lp=params(-1,-2); lp.topMargin=dp(28); root.addView(label,lp);
        secondsInput=new EditText(this);
        secondsInput.setText("5"); secondsInput.setSingleLine(true); secondsInput.setTextSize(20);
        secondsInput.setGravity(Gravity.CENTER); secondsInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        secondsInput.setTextDirection(View.TEXT_DIRECTION_LTR);
        secondsInput.setPadding(dp(12),dp(10),dp(12),dp(10));
        GradientDrawable field=new GradientDrawable(); field.setColor(Color.WHITE); field.setCornerRadius(dp(12)); field.setStroke(dp(1),Color.rgb(205,220,212)); secondsInput.setBackground(field);
        LinearLayout.LayoutParams ep=params(-1,dp(54)); ep.topMargin=dp(8); root.addView(secondsInput,ep);

        LinearLayout quick=new LinearLayout(this); quick.setGravity(Gravity.CENTER); quick.setOrientation(LinearLayout.HORIZONTAL);
        int[] values={3,5,10,15,30};
        for(int v:values){ final int n=v; Button b=small(String.valueOf(v)); LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(42),1); bp.setMargins(dp(3),dp(10),dp(3),0); quick.addView(b,bp); b.setOnClickListener(x->secondsInput.setText(String.valueOf(n))); }
        root.addView(quick,params(-1,-2));

        start=button("شروع شمارش",Color.rgb(8,126,114));
        LinearLayout.LayoutParams bp=params(-1,dp(56)); bp.topMargin=dp(22); root.addView(start,bp);
        start.setOnClickListener(v->startTimer());
        pause=button("مکث",Color.rgb(65,94,111));
        LinearLayout.LayoutParams pp=params(-1,dp(50)); pp.topMargin=dp(9); root.addView(pause,pp);
        pause.setOnClickListener(v->togglePause()); pause.setEnabled(false);

        mark=button("ثبت واکنش من",Color.rgb(19,145,88));
        LinearLayout.LayoutParams mp=params(-1,dp(50)); mp.topMargin=dp(9); root.addView(mark,mp);
        mark.setEnabled(false); mark.setOnClickListener(v->recordReaction());

        reaction=text("زمان واکنش: —",16,Color.rgb(22,45,40),true);
        reaction.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rp=params(-1,-2); rp.topMargin=dp(22); root.addView(reaction,rp);
        TextView note=text("این برنامه فقط زمان‌سنج و هشداردهنده است؛ هیچ لمس خودکار یا کنترلی روی برنامه‌های دیگر انجام نمی‌دهد. زمان‌بندی اندروید ممکن است چند میلی‌ثانیه اختلاف داشته باشد.",12,Color.rgb(105,119,113),false);
        note.setGravity(Gravity.CENTER); note.setLineSpacing(dp(3),1.05f);
        LinearLayout.LayoutParams np=params(-1,-2); np.topMargin=dp(24); root.addView(note,np);

        setContentView(root);
        getWindow().setStatusBarColor(Color.rgb(244,248,246));
        getWindow().setNavigationBarColor(Color.rgb(244,248,246));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }

    private void startTimer() {
        long seconds;
        try { seconds=Long.parseLong(secondsInput.getText().toString().trim()); }
        catch(Exception e){ seconds=0; }
        if(seconds<1 || seconds>3600){ status.setText("عدد باید بین ۱ تا ۳۶۰۰ باشد"); return; }
        handler.removeCallbacks(ticker);
        remaining=seconds*1000L; deadline=SystemClock.elapsedRealtime()+remaining;
        running=true; paused=false; alerted=false;
        status.setText("شمارش در حال اجرا");
        start.setText("شروع دوباره"); pause.setText("مکث");
        pause.setEnabled(true); mark.setEnabled(false);
        reaction.setText("زمان واکنش: —");
        ticker.run();
    }

    private void togglePause() {
        if(!running && !paused) return;
        if(!paused){ remaining=Math.max(0,deadline-SystemClock.elapsedRealtime()); paused=true; handler.removeCallbacks(ticker); status.setText("مکث شده"); pause.setText("ادامه"); clock.setText(format(remaining)); }
        else { paused=false; deadline=SystemClock.elapsedRealtime()+remaining; status.setText("شمارش در حال اجرا"); pause.setText("مکث"); ticker.run(); }
    }

    private void recordReaction() {
        if(!alerted) return;
        long ms=SystemClock.elapsedRealtime()-alertAt;
        reaction.setText(String.format(Locale.US,"زمان واکنش: %.3f ثانیه",ms/1000.0));
        mark.setEnabled(false);
        status.setText("زمان واکنش ثبت شد");
    }

    private void signal() {
        try {
            Vibrator vibrator=(Vibrator)getSystemService(Context.VIBRATOR_SERVICE);
            if(vibrator!=null && vibrator.hasVibrator()){
                if(android.os.Build.VERSION.SDK_INT>=26) vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0,180,100,260,100,420},-1));
                else vibrator.vibrate(new long[]{0,180,100,260,100,420},-1);
            }
        } catch(Exception ignored){}
        try { tone.startTone(ToneGenerator.TONE_PROP_ACK,650); } catch(Exception ignored){}
    }

    private String format(long ms){ return String.format(Locale.US,"%02d:%02d.%03d",ms/60000,(ms/1000)%60,ms%1000); }
    private TextView text(String s,int size,int color,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t; }
    private LinearLayout.LayoutParams params(int w,int h){ return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h)); }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private Button button(String s,int c){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(16);b.setTextColor(Color.WHITE);b.setMinHeight(dp(48));GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(13));b.setBackground(d);return b;}
    private Button small(String s){Button b=button(s,Color.rgb(225,237,231));b.setTextColor(Color.rgb(22,45,40));b.setTextSize(14);return b;}
    @Override protected void onDestroy(){handler.removeCallbacks(ticker);if(tone!=null)tone.release();super.onDestroy();}
}