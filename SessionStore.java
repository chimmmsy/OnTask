package com.ontask.focus;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;
import java.util.*;

final class SessionStore {
    static final String PREFS = "ontask";
    private final Context context;
    private final SharedPreferences p;
    SessionStore(Context c) { context=c.getApplicationContext(); p=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE); }
    SharedPreferences prefs(){return p;}
    private int boot(){return Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
    long remaining(){
        long until=p.getLong("endWall",0); if(until==0)return 0;
        long left=until-System.currentTimeMillis();
        if(p.getInt("boot",-2)==boot() && boot()!=-1)left=p.getLong("endElapsed",0)-SystemClock.elapsedRealtime();
        return Math.max(0,Math.min(left,12L*60*60*1000));
    }
    boolean active(){return remaining()>0;}
    boolean blocks(String pkg){return active() && p.getStringSet("blocked",Collections.emptySet()).contains(pkg);}
    Set<String> blocked(){return new HashSet<>(p.getStringSet("blocked",Collections.emptySet()));}
    String sessionMode(){return p.getString("sessionMode","work");}
    int sessionMinutes(){return p.getInt("sessionMinutes",25);}
    boolean start(String mode,int mins,Set<String> pkgs){
        if(active()||mins<1||mins>720||pkgs.isEmpty())return false;
        long duration=mins*60000L;
        return p.edit().putString("sessionMode",mode).putInt("sessionMinutes",mins)
            .putStringSet("blocked",new HashSet<>(pkgs)).putLong("endWall",System.currentTimeMillis()+duration)
            .putLong("endElapsed",SystemClock.elapsedRealtime()+duration).putInt("boot",boot()).commit();
    }
    void finish(){p.edit().remove("endWall").remove("endElapsed").remove("blocked").apply();}
    static String format(long millis){long s=(Math.max(0,millis)+999)/1000;return s>=3600?String.format(Locale.US,"%d:%02d:%02d",s/3600,s/60%60,s%60):String.format(Locale.US,"%02d:%02d",s/60,s%60);}
}
