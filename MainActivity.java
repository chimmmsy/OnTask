package com.ontask.focus;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.widget.*;
import java.util.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff101211,PANEL=0xff191c1a,LINE=0xff303830,GREEN=0xffc4fa60,WHITE=0xfff4f6f3,MUTED=0xff9ba69e;
    private final String[] modeKeys={"work","gym","custom"};
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Random random=new Random();
    private static final int DISARM_QUESTIONS=10;
    private final Set<String> usedQuestions=new HashSet<>();
    private SessionStore store;
    private String mode="work";
    private List<InstalledApps.App> apps=Collections.emptyList();
    private Set<String> selected=new HashSet<>();
    private int minutes=60;
    private boolean settings=false,displayedActive=false;
    private TextView clock,status,selectedCount;
    private Button start;
    private LinearLayout appList;
    private EditText search;
    private AlertDialog challengeDialog;
    private int correct,answer;
    private long cooldown;
    private TextView question,questionProgress,challengeMessage;
    private EditText inputAnswer;
    private final Runnable ticker=new Runnable(){public void run(){
        if(store!=null&&!settings){boolean active=store.active();if(displayedActive!=active){if(!active){store.finish();dismissChallenge();loadMode();}render();}else if(clock!=null)clock.setText(SessionStore.format(active?store.remaining():minutes*60000L));}
        if(challengeDialog!=null&&challengeDialog.isShowing())updateChallengeWait();
        handler.postDelayed(this,250);
    }};
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved); store=new SessionStore(this);
        mode=store.prefs().getString("mode","work");if(store.active())mode=store.sessionMode();
        if(!Arrays.asList(modeKeys).contains(mode))mode="work";
        if(Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(false);}
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
    }
    @Override protected void onResume(){super.onResume();apps=InstalledApps.list(this);loadMode();render();handler.removeCallbacks(ticker);handler.post(ticker);}
    @Override protected void onPause(){handler.removeCallbacks(ticker);dismissChallenge();super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacks(ticker);dismissChallenge();super.onDestroy();}
    private Set<String> defaults(String key){
        String[] p={"com.instagram.android","com.zhiliaoapp.musically","com.ss.android.ugc.trill","com.facebook.katana","com.facebook.orca","com.snapchat.android","com.reddit.frontpage","com.twitter.android","com.netflix.mediaclient","com.discord"};
        Set<String> result=new HashSet<>(Arrays.asList(p));
        if("work".equals(key))result.add("com.google.android.youtube");
        if("custom".equals(key))result.clear();return result;
    }
    private String name(String key){if("work".equals(key))return "Work mode";if("gym".equals(key))return "Gym mode";return store.prefs().getString("customName","Custom mode");}
    private int defaultMinutes(String key){return "work".equals(key)?60:"gym".equals(key)?90:25;}
    private Set<String> installedPackages(){Set<String> p=new HashSet<>();for(InstalledApps.App a:apps)p.add(a.pkg);return p;}
    private Set<String> allowedSelection(String k){Set<String> s=new HashSet<>(store.prefs().getStringSet("apps."+k,defaults(k)));s.retainAll(installedPackages());return s;}
    private void loadMode(){if(store.active()){mode=store.sessionMode();minutes=store.sessionMinutes();selected=store.blocked();return;}minutes=store.prefs().getInt("minutes."+mode,defaultMinutes(mode));selected=allowedSelection(mode);}
    private void persist(){if(!store.active())store.prefs().edit().putString("mode",mode).putInt("minutes."+mode,minutes).putStringSet("apps."+mode,new HashSet<>(selected)).apply();}
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private GradientDrawable rounded(int bg,int outline,int radius){GradientDrawable g=new GradientDrawable();g.setColor(bg);g.setCornerRadius(dp(radius));if(outline!=0)g.setStroke(dp(1),outline);return g;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void add(LinearLayout l,View v,int margin){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(margin);l.addView(v,p);}
    private Button button(String s,boolean prime){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setTextColor(prime?BG:WHITE);b.setBackground(rounded(prime?GREEN:0xff252b25,prime?0:LINE,12));b.setPadding(dp(12),dp(12),dp(12),dp(12));b.setMinHeight(dp(48));return b;}
    private LinearLayout panel(){LinearLayout l=col();l.setPadding(dp(17),dp(17),dp(17),dp(17));l.setBackground(rounded(PANEL,LINE,18));return l;}
    private EditText field(String value,String placeholder,boolean number){EditText e=new EditText(this);e.setSingleLine(true);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setTextSize(16);e.setBackground(rounded(BG,LINE,10));e.setPadding(dp(13),dp(11),dp(13),dp(11));if(number)e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);e.setHint(placeholder);e.setText(value);return e;}
    private void watch(EditText e,java.util.function.Consumer<String> fn){e.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){fn.accept(s.toString());}public void afterTextChanged(Editable s){}});}
    private boolean enabled(){
        if(!store.prefs().getBoolean("consented",false))return false;
        AccessibilityManager manager=(AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);
        if(manager==null)return false;
        for(AccessibilityServiceInfo info:manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
            if(info.getResolveInfo()!=null&&info.getResolveInfo().serviceInfo!=null&&getPackageName().equals(info.getResolveInfo().serviceInfo.packageName)&&FocusService.class.getName().equals(info.getResolveInfo().serviceInfo.name))return true;
        }return false;
    }
    private void permission(){
        new AlertDialog.Builder(this).setTitle("Enable app blocking")
          .setMessage("OnTask uses Android Accessibility to detect the package name of the foreground app. During a focus session, it shows an OnTask screen over apps you selected. It does not read messages, screen content, passwords, or keyboard input, and does not send app data anywhere. The permission is optional and can always be revoked in Android Settings. Phone, launcher and system settings are excluded.")
          .setNegativeButton("Not now",null).setPositiveButton("I agree · Open settings",(d,w)->{
              store.prefs().edit().putBoolean("consented",true).apply();
              try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(Exception ex){Toast.makeText(this,"Open Android Settings → Accessibility manually.",Toast.LENGTH_LONG).show();}
          }).show();
    }
    private void render(){
        displayedActive=store.active();boolean active=displayedActive;
        LinearLayout outer=col();outer.setBackgroundColor(BG);
        if(Build.VERSION.SDK_INT>=30){outer.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});}
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);outer.addView(scroll,new LinearLayout.LayoutParams(-1,-1));
        LinearLayout page=col();page.setPadding(dp(19),dp(12),dp(19),dp(28));scroll.addView(page,new ScrollView.LayoutParams(-1,-2));
        LinearLayout header=row();ImageView logo=new ImageView(this);logo.setImageResource(com.ontask.focus.R.drawable.ic_ontask);header.addView(logo,new LinearLayout.LayoutParams(dp(40),dp(40)));
        TextView brand=text("ontask.",29,WHITE,true);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1);bp.leftMargin=dp(10);header.addView(brand,bp);
        Button nav=button(settings?"Focus":"Settings",false);nav.setOnClickListener(v->{settings=!settings;loadMode();render();});header.addView(nav,new LinearLayout.LayoutParams(-2,dp(43)));add(page,header,0);
        if(settings){add(page,text("Settings.",36,WHITE,true),26);LinearLayout p=panel();add(p,text("Device permissions",20,WHITE,true),0);add(p,text(enabled()?"App-blocking service enabled.":"App-blocking service not enabled.",15,enabled()?GREEN:MUTED,false),6);Button perm=button("Accessibility settings",false);perm.setOnClickListener(v->permission());add(p,perm,15);add(p,text("Disarm protection",20,WHITE,true),24);add(p,text("10 consecutive correct addition or subtraction answers and a 15-second cooldown. Android settings always remain available.",15,MUTED,false),6);add(p,text("Privacy",20,WHITE,true),24);add(p,text("Modes and selected package names stay on this phone. No account or internet access is required.",15,MUTED,false),6);add(page,p,18);setContentView(outer);outer.requestApplyInsets();return;}
        add(page,text("Lock in.",38,WHITE,true),24);add(page,text("Discipline over distraction.",16,MUTED,false),2);
        status=text(enabled()?(active?"Focus in progress":"App blocking ready"):"Enable Android app blocking",15,enabled()?GREEN:MUTED,true);add(page,status,15);
        if(!enabled()){Button grant=button("Enable app blocking",true);grant.setOnClickListener(v->permission());add(page,grant,8);}
        add(page,text("Choose your mode",19,WHITE,true),25);
        LinearLayout modes=row();for(String key:modeKeys){
            Button b=button(name(key)+"\n"+store.prefs().getInt("minutes."+key,defaultMinutes(key))+" min",false);
            b.setTextColor(key.equals(mode)?GREEN:WHITE);b.setBackground(rounded(key.equals(mode)?0xff26331f:PANEL,key.equals(mode)?GREEN:LINE,12));b.setTextSize(13);b.setEnabled(!active);
            b.setOnClickListener(v->{if(store.active())return;mode=key;store.prefs().edit().putString("mode",key).apply();loadMode();render();});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(72),1);lp.rightMargin=dp(5);modes.addView(b,lp);
        }add(page,modes,8);
        if("custom".equals(mode)&&!active){EditText custom=field(name(mode),"Mode name",false);custom.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});watch(custom,s->{if(!s.trim().isEmpty())store.prefs().edit().putString("customName",s.trim()).apply();});add(page,custom,9);}
        LinearLayout timer=panel();add(timer,text(name(mode),19,WHITE,true),0);
        clock=text(SessionStore.format(active?store.remaining():minutes*60000L),60,GREEN,true);clock.setGravity(Gravity.CENTER);clock.setPadding(0,dp(26),0,dp(25));add(timer,clock,0);
        TextView caption=text(active?"FOCUS REMAINING":"SET YOUR FOCUS",13,MUTED,true);caption.setGravity(Gravity.CENTER);add(timer,caption,0);
        if(!active){LinearLayout presets=row();for(int m:new int[]{15,25,45,60,90}){Button b=button(m+"m",false);b.setTextSize(13);b.setPadding(dp(3),dp(4),dp(3),dp(4));if(m==minutes)b.setTextColor(GREEN);b.setOnClickListener(v->{minutes=m;persist();render();});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);lp.rightMargin=dp(4);presets.addView(b,lp);}add(timer,presets,20);
            add(timer,text("Custom minutes (1–720)",14,MUTED,false),13);EditText dur=field(Integer.toString(minutes),"Minutes",true);dur.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});watch(dur,s->{try{int m=Integer.parseInt(s);if(m<1||m>720){dur.setError("Enter 1–720 minutes");return;}minutes=m;persist();if(clock!=null)clock.setText(SessionStore.format(minutes*60000L));}catch(NumberFormatException ex){dur.setError("Enter minutes");}});add(timer,dur,5);
            start=button("Start focus session",true);start.setEnabled(!selected.isEmpty());start.setOnClickListener(v->{if(!enabled()){permission();return;}try{int m=Integer.parseInt(dur.getText().toString());if(m<1||m>720){dur.setError("Enter 1–720 minutes");return;}minutes=m;}catch(NumberFormatException e){dur.setError("Enter minutes");return;}selected.retainAll(installedPackages());if(selected.isEmpty()){Toast.makeText(this,"Choose at least one app.",Toast.LENGTH_SHORT).show();return;}persist();if(store.start(mode,minutes,selected)){hideKeyboard();render();}else Toast.makeText(this,"Could not start session.",Toast.LENGTH_SHORT).show();});add(timer,start,15);
        }else{Button disarm=button("Disarm session",false);disarm.setOnClickListener(v->showChallenge());add(timer,disarm,20);}
        add(page,timer,17);
        LinearLayout block=panel();LinearLayout label=row();TextView title=text("Block list",20,WHITE,true);label.addView(title,new LinearLayout.LayoutParams(0,-2,1));selectedCount=text(selected.size()+" selected",14,GREEN,true);label.addView(selectedCount);add(block,label,0);add(block,text(active?"Locked until the session ends.":"Select installed apps to block.",14,MUTED,false),6);
        search=field("","Search installed apps",false);add(block,search,12);appList=col();add(block,appList,5);watch(search,s->renderAppList(s));renderAppList("");add(page,block,16);
        add(page,text("Phone, emergency, launcher and device settings remain available. OnTask is voluntary focus assistance; disabling the Android service stops blocking.",13,MUTED,false),15);
        setContentView(outer);outer.requestApplyInsets();
    }
    private void renderAppList(String q){
        if(appList==null)return;appList.removeAllViews();boolean active=store.active();String term=q.toLowerCase(Locale.ROOT);
        for(InstalledApps.App a:apps){
            if(!a.label.toLowerCase(Locale.ROOT).contains(term)&&!a.pkg.toLowerCase(Locale.ROOT).contains(term))continue;
            LinearLayout item=row();item.setPadding(0,dp(11),0,dp(11));ImageView image=new ImageView(this);image.setImageDrawable(a.icon);item.addView(image,new LinearLayout.LayoutParams(dp(36),dp(36)));
            LinearLayout info=col();TextView label=text(a.label,15,WHITE,true);info.addView(label);TextView pkg=text(a.pkg,11,MUTED,false);pkg.setSingleLine(true);pkg.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(pkg);LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(0,-2,1);il.leftMargin=dp(12);item.addView(info,il);
            CheckBox box=new CheckBox(this);box.setButtonTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{GREEN,MUTED}));box.setContentDescription("Block "+a.label);box.setChecked(selected.contains(a.pkg));box.setEnabled(!active);
            box.setOnCheckedChangeListener((v,c)->{if(store.active())return;if(c)selected.add(a.pkg);else selected.remove(a.pkg);persist();selectedCount.setText(selected.size()+" selected");if(start!=null)start.setEnabled(!selected.isEmpty());});item.addView(box);item.setOnClickListener(v->{if(!store.active())box.setChecked(!box.isChecked());});appList.addView(item,new LinearLayout.LayoutParams(-1,-2));
        }
        if(appList.getChildCount()==0)add(appList,text("No matching installed apps.",14,MUTED,false),14);
    }
    private void hideKeyboard(){View v=getCurrentFocus();if(v!=null){InputMethodManager im=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(im!=null)im.hideSoftInputFromWindow(v.getWindowToken(),0);v.clearFocus();}}
    private void showChallenge(){
        if(!store.active()||challengeDialog!=null)return;correct=0;cooldown=0;usedQuestions.clear();
        LinearLayout body=col();body.setPadding(dp(22),dp(12),dp(22),dp(12));challengeMessage=text("Solve 10 random easy addition or subtraction questions. A wrong answer restarts at question one.",15,MUTED,false);add(body,challengeMessage,0);questionProgress=text("",14,GREEN,true);add(body,questionProgress,16);question=text("",32,WHITE,true);question.setGravity(Gravity.CENTER);add(body,question,13);inputAnswer=field("","Your answer",true);add(body,inputAnswer,12);
        challengeDialog=new AlertDialog.Builder(this).setTitle("Disarm session").setView(body).setNegativeButton("Keep focusing",null).setPositiveButton("Submit answer",null).create();
        challengeDialog.setOnDismissListener(d->{challengeDialog=null;cooldown=0;});challengeDialog.show();challengeDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->submitAnswer());nextQuestion();
    }
    private void nextQuestion(){
        String equation;
        do {
            boolean add=random.nextBoolean();
            int a=1+random.nextInt(20), b=1+random.nextInt(10);
            if(add){equation=a+" + "+b;answer=a+b;}
            else{if(b>a){int swap=a;a=b;b=swap;}equation=a+" − "+b;answer=a-b;}
        } while(!usedQuestions.add(equation));
        question.setText(equation);
        questionProgress.setText("Question "+(correct+1)+" of "+DISARM_QUESTIONS);
        inputAnswer.setText("");
    }
    private void submitAnswer(){
        if(!store.active()){dismissChallenge();return;}if(cooldown>0){if(SystemClock.elapsedRealtime()>=cooldown){store.finish();dismissChallenge();loadMode();render();}return;}
        int v;try{v=Integer.parseInt(inputAnswer.getText().toString());}catch(NumberFormatException e){inputAnswer.setError("Enter an answer");return;}
        if(v!=answer){correct=0;usedQuestions.clear();challengeMessage.setText("Incorrect. Back to question one.");nextQuestion();return;}
        if(++correct<DISARM_QUESTIONS){challengeMessage.setText("Correct. Keep going.");nextQuestion();return;}
        cooldown=SystemClock.elapsedRealtime()+15000;questionProgress.setText("Challenge complete");challengeMessage.setText("Take 15 seconds to decide whether you need to end your session.");inputAnswer.setVisibility(View.GONE);hideKeyboard();updateChallengeWait();
    }
    private void updateChallengeWait(){if(cooldown<=0||challengeDialog==null)return;long left=Math.max(0,cooldown-SystemClock.elapsedRealtime());question.setText(left>0?((left+999)/1000)+"s":"Ready");Button b=challengeDialog.getButton(AlertDialog.BUTTON_POSITIVE);b.setText(left>0?"Please wait":"Disarm now");b.setEnabled(left==0);}
    private void dismissChallenge(){if(challengeDialog!=null){AlertDialog d=challengeDialog;challengeDialog=null;d.dismiss();}cooldown=0;}
}
