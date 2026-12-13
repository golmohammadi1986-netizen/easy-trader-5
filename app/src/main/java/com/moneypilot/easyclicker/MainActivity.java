package com.moneypilot.easyclicker;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;

public class MainActivity extends Activity {
    private TextView status;
    private Button showButton;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));return d;}
    private TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private Button button(String s,int color){
        Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(16);b.setTextColor(Color.WHITE);
        b.setMinHeight(dp(54));b.setBackground(bg(color));return b;
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity( android.view.Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(22),dp(28),dp(22),dp(24));root.setBackgroundColor(Color.rgb(245,248,247));root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(label("کلیک‌یار",28,Color.rgb(24,49,43),true),new LinearLayout.LayoutParams(-1,-2));
        TextView desc=label("کمک‌لمس دستی با نشانگر شناور",15,Color.rgb(90,108,101),false);
        LinearLayout.LayoutParams d=new LinearLayout.LayoutParams(-1,-2);d.topMargin=dp(8);root.addView(desc,d);
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(18),dp(20),dp(18),dp(20));card.setBackground(bg(Color.WHITE));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(26);root.addView(card,cp);
        status=label("وضعیت: بررسی دسترسی",16,Color.rgb(24,49,43),true);card.addView(status);
        Button permission=button("فعال‌سازی دسترس‌پذیری",Color.rgb(65,94,111));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(54));p.topMargin=dp(16);card.addView(permission,p);
        permission.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        showButton=button("نمایش نشانگر و پنل شناور",Color.rgb(8,126,114));
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(58));sp.topMargin=dp(10);card.addView(showButton,sp);
        showButton.setOnClickListener(v->{
            if(!isEnabled()){status.setText("ابتدا دسترس‌پذیری کلیک‌یار را فعال کن.");return;}
            startService(new Intent(this,ManualTouchService.class).setAction(ManualTouchService.ACTION_SHOW));
            status.setText("پنل شناور فعال شد؛ نشانگر را روی محل دلخواه بکش.");
        });
        TextView info=label("روش استفاده: نشانگر را روی محل موردنظر بگذار، سپس هر بار که خودت دکمهٔ «یک لمس» را بزنی، فقط یک لمس ثبت می‌شود. هیچ کلیک تکراری یا شروع خودکاری وجود ندارد.",14,Color.rgb(86,105,98),false);
        info.setLineSpacing(dp(4),1.05f);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.topMargin=dp(22);card.addView(info,ip);
        TextView note=label("بدون اینترنت • بدون شمارش خودکار • بدون لمس خودکار پس از زمان‌بندی",12,Color.rgb(110,125,118),false);
        LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=dp(16);root.addView(note,np);
        setContentView(root);getWindow().setStatusBarColor(Color.rgb(245,248,247));getWindow().setNavigationBarColor(Color.rgb(245,248,247));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }
    private boolean isEnabled(){
        if(Settings.Secure.getInt(getContentResolver(),Settings.Secure.ACCESSIBILITY_ENABLED,0)!=1)return false;
        String s=Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if(TextUtils.isEmpty(s))return false;
        ComponentName c=new ComponentName(this,ManualTouchService.class);
        TextUtils.SimpleStringSplitter it=new TextUtils.SimpleStringSplitter(':');it.setString(s);
        for(String x:it)if(c.equals(ComponentName.unflattenFromString(x)))return true;
        return false;
    }
    @Override protected void onResume(){super.onResume();if(status!=null)status.setText(isEnabled()?"وضعیت: دسترسی فعال است":"وضعیت: دسترسی فعال نیست");}
}