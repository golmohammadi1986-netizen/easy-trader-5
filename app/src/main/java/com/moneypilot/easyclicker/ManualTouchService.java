package com.moneypilot.easyclicker;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class ManualTouchService extends AccessibilityService {\n    private static volatile ManualTouchService instance;\n    public static boolean showFromActivity(){ManualTouchService s=instance;if(s==null)return false;s.show();return s.marker!=null&&s.panel!=null;}
    public static final String ACTION_SHOW="com.moneypilot.easyclicker.SHOW";
    private WindowManager wm;
    private TextView marker;
    private LinearLayout panel;
    private WindowManager.LayoutParams markerLp,panelLp;
    private int x=-1,y=-1;
    private final Handler h=new Handler(Looper.getMainLooper());
    private boolean busy=false;
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private Button makeButton(String s,int color){
        Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(13);b.setTextColor(Color.WHITE);b.setMinHeight(dp(44));b.setBackground(shape(color,12));return b;
    }
    @Override public void onServiceConnected(){super.onServiceConnected();instance=this;wm=(WindowManager)getSystemService(WINDOW_SERVICE);}
    @Override public void onAccessibilityEvent(AccessibilityEvent e){}
    @Override public void onInterrupt(){}
    @Override public int onStartCommand(Intent intent,int flags,int id){return super.onStartCommand(intent,flags,id);}
    @Override public boolean onUnbind(Intent intent){removeAll();return super.onUnbind(intent);}
    @Override public void onDestroy(){removeAll();if(instance==this)instance=null;super.onDestroy();}
    @Override public void onStart(Intent intent,int startId){super.onStart(intent,startId);if(intent!=null&&ACTION_SHOW.equals(intent.getAction()))show();}
    @Override public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);}
    private void show(){
        if(wm==null)wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        if(marker==null) addMarker();
        if(panel==null) addPanel();
    }
    private WindowManager.LayoutParams lp(int w,int ht,int gravity){
        return new WindowManager.LayoutParams(w,ht,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
    }
    private void addMarker(){
        Point p=new Point();wm.getDefaultDisplay().getRealSize(p);
        if(x<0)x=p.x/2;if(y<0)y=p.y/2;
        marker=new TextView(this);marker.setText("✥");marker.setTextSize(30);marker.setGravity(Gravity.CENTER);marker.setTextColor(Color.WHITE);
        marker.setBackground(shape(Color.rgb(8,126,114),50));marker.setElevation(dp(5));
        markerLp=lp(dp(58),dp(58),Gravity.TOP|Gravity.LEFT);markerLp.x=Math.max(0,x-dp(29));markerLp.y=Math.max(0,y-dp(29));
        marker.setOnTouchListener(new View.OnTouchListener(){
            float sx,sy;int ox,oy;boolean moved;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN){sx=e.getRawX();sy=e.getRawY();ox=markerLp.x;oy=markerLp.y;moved=false;return true;}
                if(e.getAction()==MotionEvent.ACTION_MOVE){int dx=(int)(e.getRawX()-sx),dy=(int)(e.getRawY()-sy);if(Math.abs(dx)+Math.abs(dy)>4)moved=true;
                    markerLp.x=Math.max(0,ox+dx);markerLp.y=Math.max(0,oy+dy);try{wm.updateViewLayout(marker,markerLp);}catch(Exception ignored){}return true;}
                if(e.getAction()==MotionEvent.ACTION_UP){x=markerLp.x+dp(29);y=markerLp.y+dp(29);return true;}return true;
            }
        });
        try{wm.addView(marker,markerLp);}catch(Exception e){marker=null;}
    }
    private void addPanel(){
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.HORIZONTAL);panel.setGravity(Gravity.CENTER);panel.setPadding(dp(6),dp(5),dp(6),dp(5));
        panel.setBackground(shape(Color.rgb(26,42,39),16));
        TextView grip=new TextView(this);grip.setText("⠿");grip.setTextColor(Color.WHITE);grip.setTextSize(22);grip.setGravity(Gravity.CENTER);
        panel.addView(grip,new LinearLayout.LayoutParams(dp(36),dp(44)));
        Button tap=makeButton("یک لمس",Color.rgb(8,145,88));panel.addView(tap,new LinearLayout.LayoutParams(dp(100),dp(44)));
        tap.setOnClickListener(v->tapOnce());
        Button close=makeButton("×",Color.rgb(85,92,90));LinearLayout.LayoutParams c=new LinearLayout.LayoutParams(dp(42),dp(44));c.leftMargin=dp(5);panel.addView(close,c);
        close.setOnClickListener(v->removeAll());
        panelLp=lp(-2,-2,Gravity.TOP|Gravity.RIGHT);panelLp.x=dp(12);panelLp.y=dp(230);
        grip.setOnTouchListener(new View.OnTouchListener(){float sx,sy;int ox,oy;
            public boolean onTouch(View v,MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){sx=e.getRawX();sy=e.getRawY();ox=panelLp.x;oy=panelLp.y;return true;}
                if(e.getAction()==MotionEvent.ACTION_MOVE){panelLp.x=Math.max(0,ox-(int)(e.getRawX()-sx));panelLp.y=Math.max(0,oy+(int)(e.getRawY()-sy));try{wm.updateViewLayout(panel,panelLp);}catch(Exception ignored){}return true;}return e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL;}
        });
        try{wm.addView(panel,panelLp);}catch(Exception e){panel=null;}
    }
    private void tapOnce(){
        if(busy||marker==null){Toast.makeText(this,"نشانگر آماده نیست",Toast.LENGTH_SHORT).show();return;}
        busy=true;marker.setVisibility(View.INVISIBLE);Path path=new Path();path.moveTo(x,y);
        GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,45)).build();
        boolean ok=dispatchGesture(g,new GestureResultCallback(){
            @Override public void onCompleted(GestureDescription d){busy=false;if(marker!=null)marker.setVisibility(View.VISIBLE);}
            @Override public void onCancelled(GestureDescription d){busy=false;if(marker!=null)marker.setVisibility(View.VISIBLE);Toast.makeText(ManualTouchService.this,"لمس توسط سیستم لغو شد",Toast.LENGTH_SHORT).show();}
        },h);
        if(!ok){busy=false;if(marker!=null)marker.setVisibility(View.VISIBLE);Toast.makeText(this,"سیستم لمس را نپذیرفت",Toast.LENGTH_SHORT).show();}
    }
    private void removeAll(){
        try{if(marker!=null)wm.removeView(marker);}catch(Exception ignored){}marker=null;
        try{if(panel!=null)wm.removeView(panel);}catch(Exception ignored){}panel=null;
    }
}