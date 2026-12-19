package com.ontask.focus;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import java.util.*;

final class InstalledApps {
    static final class App {
        final String pkg,label; final android.graphics.drawable.Drawable icon;
        App(String pkg,String label,android.graphics.drawable.Drawable icon){this.pkg=pkg;this.label=label;this.icon=icon;}
    }
    static Set<String> protectedApps(Context c){
        Set<String> out=new HashSet<>(Arrays.asList(c.getPackageName(),"android","com.android.systemui","com.android.settings","com.android.phone","com.android.server.telecom","com.android.contacts","com.google.android.dialer","com.samsung.android.dialer","com.samsung.android.contacts","com.samsung.android.emergency","com.android.emergency","com.samsung.android.emergencymode.service","com.google.android.permissioncontroller","com.android.permissioncontroller","com.android.packageinstaller","com.google.android.packageinstaller"));
        PackageManager pm=c.getPackageManager();
        for(Intent i:Arrays.asList(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),new Intent(Intent.ACTION_DIAL,Uri.parse("tel:")),new Intent(Settings.ACTION_SETTINGS))){
            for(ResolveInfo ri:pm.queryIntentActivities(i,0))if(ri.activityInfo!=null)out.add(ri.activityInfo.packageName);
        }
        return out;
    }
    static List<App> list(Context c){
        PackageManager pm=c.getPackageManager(); Set<String> safe=protectedApps(c),seen=new HashSet<>(); List<App> result=new ArrayList<>();
        for(ResolveInfo ri:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
            if(ri.activityInfo==null)continue;
            String pkg=ri.activityInfo.packageName;
            if(safe.contains(pkg)||!seen.add(pkg))continue;
            result.add(new App(pkg,ri.loadLabel(pm).toString(),ri.loadIcon(pm)));
        }
        Collections.sort(result,(a,b)->a.label.compareToIgnoreCase(b.label));return result;
    }
}
