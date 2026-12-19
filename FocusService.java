package com.ontask.focus;
import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import java.util.*;

public final class FocusService extends AccessibilityService {
    private SessionStore store; private WindowManager windows; private View overlay; private TextView remaining; private String foreground=""; private Set<String> safe=Collections.emptySet();
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable poll=new Runnable(){public void run(){if(store!=null){if(!store.prefs().getBoolean("consented",false)||!store.active()||!store.blocks(foreground)||safe.contains(foreground)){removeOverlay();}else if(overlay!=null&&remaining!=null){remaining.setText(SessionStore.format(store.remaining()));}}handler.postDelayed(this,500);}};
    @Override protected void onServiceConnected(){super.onServiceConnected();store=new SessionStore(this);windows=(WindowManager)getSystemService(WINDOW_SERVICE);safe=InstalledApps.protectedApps(this);handler.removeCallbacks(poll);handler.post(poll);}
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(store==null||event==null||event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||event.getPackageName()==null)return;
        String pkg=event.getPackageName().toString();
        // The overlay itself can emit a window-state event. Do not dismiss it for its own view.
        if(overlay!=null&&pkg.equals(getPackageName())&&!MainActivity.class.getName().contentEquals(event.getClassName()==null?"":event.getClassName()))return;
        foreground=pkg;
        if(!store.prefs().getBoolean("consented",false)||!store.blocks(pkg)||safe.contains(pkg)){removeOverlay();return;}showOverlay();
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void showOverlay(){
        if(overlay!=null){if(remaining!=null)remaining.setText(SessionStore.format(store.remaining()));return;}
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);root.setPadding(dp(26),dp(24),dp(26),dp(24));root.setBackgroundColor(0xff101211);
        TextView brand=text("ontask.",26,0xffc4fa60,true);root.addView(brand);
        TextView heading=text("Stay on task.",34,0xfff4f6f3,true);LinearLayout.LayoutParams h=new LinearLayout.LayoutParams(-1,-2);h.topMargin=dp(24);root.addView(heading,h);
        TextView desc=text("This app is on your focus block list.",16,0xff9ba69e,false);root.addView(desc);
        remaining=text(SessionStore.format(store.remaining()),50,0xffc4fa60,true);LinearLayout.LayoutParams timer=new LinearLayout.LayoutParams(-1,-2);timer.topMargin=dp(25);timer.bottomMargin=dp(25);root.addView(remaining,timer);
        Button back=new Button(this);back.setText("Return home");back.setAllCaps(false);back.setOnClickListener(v->{performGlobalAction(GLOBAL_ACTION_HOME);foreground="";removeOverlay();});root.addView(back,new LinearLayout.LayoutParams(-1,dp(52)));
        Button focus=new Button(this);focus.setText("Open OnTask");focus.setAllCaps(false);focus.setOnClickListener(v->{try{Intent i=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);startActivity(i);}catch(Exception ignored){performGlobalAction(GLOBAL_ACTION_HOME);}foreground="";removeOverlay();});root.addView(focus,new LinearLayout.LayoutParams(-1,dp(52)));
        TextView help=text("Phone and emergency controls remain available.",13,0xff9ba69e,false);root.addView(help);
        // Non-focusable overlay keeps the Android system navigation and notification shade usable.
        WindowManager.LayoutParams params=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.OPAQUE);
        params.gravity=Gravity.CENTER;
        try{windows.addView(root,params);overlay=root;}catch(RuntimeException ignored){remaining=null;}
    }
    private void removeOverlay(){if(overlay!=null&&windows!=null){try{windows.removeView(overlay);}catch(RuntimeException ignored){}}overlay=null;remaining=null;}
    @Override public void onInterrupt(){removeOverlay();}
    @Override public boolean onUnbind(Intent i){handler.removeCallbacks(poll);removeOverlay();return super.onUnbind(i);}
    @Override public void onDestroy(){handler.removeCallbacks(poll);removeOverlay();super.onDestroy();}
}
