package pl.priyomplus;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import android.view.*;
import android.text.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Insets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.io.*;
import java.net.*;
import java.util.regex.*;

public class MainActivity extends Activity {
 LinearLayout rows; TextView clock,localClock,status,updated,notice,refreshButton,filterButton; EditText search;
 static final int BG=0xff071018,PANEL=0xff101f2a,ALT=0xff0d1a24,ACTIVE=0xff07313a,CYAN=0xff00e0e9,TEXT=0xfff0f5f8,MUTED=0xffb3c5d0,EDGE=0xff486170;
 String fStation="",fCountry="",fMode="",fMin="",fMax="",fFrom="",fTo="";int fAlarm=0;
 final Handler h=new Handler(Looper.getMainLooper());
 List<Store.Event> events=new ArrayList<>();
 final Map<Store.Event,TextView> countdowns=new LinkedHashMap<>();
 boolean busy=false,active=false,destroyed=false; String failure="";
 Map<String,String> countries=new HashMap<>(); int refreshGeneration=0;
 final ZoneId utc=ZoneOffset.UTC;
 final DateTimeFormatter hhmm=DateTimeFormatter.ofPattern("HH:mm");
 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}

 String t(String key){return Lang.get(this,key);}
 GradientDrawable surface(int fill,int edge,float radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));if(edge!=0)d.setStroke(dp(1),edge);return d;}
 TextView label(String s){TextView v=new TextView(this);v.setText(s);v.setTextColor(TEXT);v.setTextSize(13);v.setPadding(dp(3),dp(4),dp(3),dp(4));v.setIncludeFontPadding(false);return v;}
 void fit(TextView v,int max,int min){v.setSingleLine(true);v.setAutoSizeTextTypeUniformWithConfiguration(min,max,1,TypedValue.COMPLEX_UNIT_SP);}
 TextView control(String s,Runnable action){TextView v=label(s);v.setGravity(Gravity.CENTER);v.setTypeface(null,Typeface.BOLD);v.setPadding(dp(5),dp(3),dp(5),dp(3));v.setBackground(surface(0xdd0a202b,CYAN,7));v.setOnClickListener(w->action.run());return v;}
 LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void col(LinearLayout line,TextView v,float weight){line.addView(v,new LinearLayout.LayoutParams(0,-2,weight));}
 void weight(LinearLayout line,View v,float weight,int height){line.addView(v,new LinearLayout.LayoutParams(0,height,weight));}
 void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException ex){Toast.makeText(this,t("browser"),Toast.LENGTH_SHORT).show();}}
 void icon(TextView v,int id,int color,int size){Drawable d=getDrawable(id).mutate();d.setTint(color);d.setBounds(0,0,dp(size),dp(size));v.setCompoundDrawables(d,null,null,null);}
 public void onCreate(Bundle b){
  super.onCreate(b);
  countries=StationInfo.cached(this);events=Store.events(this);
  buildUi("");refresh();
 }
 void buildUi(String query){
  LinearLayout root=vertical();root.setBackgroundColor(BG);root.setPadding(dp(5),dp(5),dp(5),dp(5));
  if(Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(false);root.setOnApplyWindowInsetsListener((v,insets)->{Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());Insets ime=insets.getInsets(WindowInsets.Type.ime());v.setPadding(dp(5)+bars.left,dp(5)+bars.top,dp(5)+bars.right,dp(5)+Math.max(bars.bottom,ime.bottom));return insets;});}
  getWindow().getDecorView().setSystemUiVisibility(0);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
  root.setFocusableInTouchMode(true);setContentView(root);root.requestApplyInsets();
  LinearLayout top=horizontal();top.setPadding(0,dp(2),0,dp(5));
  LinearLayout clocks=vertical();clock=label("");localClock=label("");fit(clock,14,9);fit(localClock,14,9);clocks.addView(clock,new LinearLayout.LayoutParams(-1,dp(20)));clocks.addView(localClock,new LinearLayout.LayoutParams(-1,dp(20)));weight(top,clocks,1.08f,-2);
  TextView language=control(Lang.NAMES[Lang.index(this)]+" ⌄",()->{});fit(language,13,9);language.setBackground(surface(0xff102433,0xff75a9e3,7));language.setContentDescription(t("language"));language.setOnClickListener(v->{PopupMenu menu=new PopupMenu(this,language);int[] order={1,2,5,3,4,0};for(int i:order)menu.getMenu().add(0,i,0,Lang.NAMES[i]);menu.setOnMenuItemClickListener(item->{Store.prefs(this).edit().putString("language",Lang.IDS[item.getItemId()]).apply();String q=search.getText().toString();buildUi(q);Store.schedule(this);return true;});menu.show();});weight(top,language,0.88f,dp(34));
  LinearLayout stats=vertical();status=label("");updated=label("");status.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);updated.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);fit(status,13,8);fit(updated,12,8);stats.addView(status,new LinearLayout.LayoutParams(-1,dp(20)));stats.addView(updated,new LinearLayout.LayoutParams(-1,dp(20)));weight(top,stats,1.25f,-2);root.addView(top);
  FrameLayout banner=new FrameLayout(this);ImageView image=new ImageView(this);image.setImageResource(R.drawable.priyom_banner);image.setScaleType(ImageView.ScaleType.CENTER_CROP);banner.addView(image,new FrameLayout.LayoutParams(-1,-1));image.setContentDescription("PRIYOM.ORG");image.setOnClickListener(v->open("https://priyom.org/"));
  LinearLayout buttons=horizontal();TextView schedule=control(t("schedule"),()->open("https://priyom.org/number-stations/station-schedule"));fit(schedule,13,8);
  refreshButton=control(t("refresh"),()->refresh());fit(refreshButton,13,8);refreshButton.setEnabled(!busy);
  weight(buttons,schedule,0.25f,dp(34));View center=new View(this);weight(buttons,center,0.50f,dp(34));weight(buttons,refreshButton,0.25f,dp(34));buttons.setPadding(dp(4),0,dp(4),0);
  banner.addView(buttons,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL));
  int bh=Math.max(58,Math.min(116,(int)((getResources().getConfiguration().screenWidthDp-10)/6.7f)));root.addView(banner,new LinearLayout.LayoutParams(-1,dp(bh)));
  notice=label("");notice.setTextColor(MUTED);notice.setTextSize(11);notice.setVisibility(View.GONE);root.addView(notice);
  LinearLayout find=horizontal();find.setPadding(0,dp(5),0,dp(4));
  search=new EditText(this);search.setSingleLine();search.setTextColor(TEXT);search.setHintTextColor(MUTED);search.setTextSize(13);search.setPadding(dp(9),0,dp(7),0);search.setCompoundDrawablePadding(dp(7));icon(search,R.drawable.ic_search,MUTED,19);search.setHint(t("search"));search.setBackground(surface(PANEL,EDGE,8));search.setText(query);weight(find,search,1,dp(42));
  filterButton=control("",()->filters());filterButton.setContentDescription(t("filters"));icon(filterButton,R.drawable.ic_filters,CYAN,23);filterButton.setPadding(dp(10),0,0,0);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(dp(43),dp(42));fp.leftMargin=dp(5);find.addView(filterButton,fp);root.addView(find);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){render();}public void afterTextChanged(Editable e){}});
  LinearLayout header=horizontal();header.setPadding(dp(3),0,dp(3),0);
  tableHeader(header,t("station"),0.84f);tableHeader(header,"QTH",1.14f);tableHeader(header,"kHz / "+t("mode"),1.28f);tableHeader(header,"UTC",0.98f);tableHeader(header,t("countdown"),1.16f);
  TextView bell=label("");icon(bell,R.drawable.ic_bell,MUTED,20);bell.setPadding(dp(12),0,0,0);header.addView(bell,new LinearLayout.LayoutParams(dp(44),dp(34)));root.addView(header);
  View rule=new View(this);rule.setBackgroundColor(CYAN);root.addView(rule,new LinearLayout.LayoutParams(-1,dp(2)));
  ScrollView sc=new ScrollView(this);rows=vertical();sc.addView(rows);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));root.requestFocus();updateClock(Instant.now());render();
 }
 void updateClock(Instant now){DateTimeFormatter fmt=DateTimeFormatter.ofPattern("HH:mm:ss",Locale.ROOT);clock.setText("UTC "+fmt.withZone(utc).format(now));localClock.setText("LOCAL "+fmt.withZone(ZoneId.systemDefault()).format(now));}
 final Runnable tick=new Runnable(){public void run(){
  if(!active)return;Instant now=Instant.now();updateClock(now);
  boolean expired=false;
  for(Map.Entry<Store.Event,TextView> item:countdowns.entrySet()){item.getValue().setText(countdown(item.getKey(),now));if(item.getKey().time.plusSeconds(60).isBefore(now))expired=true;}
  if(expired)render();h.postDelayed(this,1000);
 }};
 protected void onStart(){super.onStart();active=true;h.post(tick);}
 protected void onStop(){active=false;h.removeCallbacks(tick);super.onStop();}
 protected void onDestroy(){destroyed=true;super.onDestroy();}
 protected void onResume(){super.onResume();Store.schedule(this);if(notice!=null)updateNotice();}
 @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){super.onRequestPermissionsResult(code,permissions,results);if(code==2){Store.schedule(this);if(notice!=null)updateNotice();}}
 String read(InputStream in)throws IOException{try(InputStream x=in;ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=x.read(b))!=-1){o.write(b,0,n);if(o.size()>4*1024*1024)throw new IOException("Odpowiedź za duża");}return o.toString("UTF-8");}}
 void refresh(){
  if(busy||destroyed)return;final int generation=++refreshGeneration;busy=true;failure="";refreshButton.setEnabled(false);status.setText(t("loading"));
  new Thread(()->{
   HttpURLConnection c=null;
   try{
    c=(HttpURLConnection)new URL(Store.url()).openConnection();c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","PriyomPlus-Android/1.4");
    int http=c.getResponseCode();if(http!=200)throw new IOException("HTTP "+http);
    String raw=read(c.getInputStream());List<Store.Event> parsed=Store.parse(raw);
    runOnUiThread(()->{if(destroyed)return;busy=false;refreshButton.setEnabled(true);Store.prefs(this).edit().putString("calendar_json",raw).putLong("last_fetch",System.currentTimeMillis()).apply();events=parsed;Store.schedule(this);render();});
    Map<String,String> fresh=StationInfo.download();
    runOnUiThread(()->{if(destroyed||generation!=refreshGeneration||fresh.isEmpty())return;countries.putAll(fresh);StationInfo.save(this,countries);render();});
   }catch(Exception e){runOnUiThread(()->{if(destroyed)return;busy=false;refreshButton.setEnabled(true);failure=e.getMessage()==null?"HTTP":e.getMessage();render();});}
   finally{if(c!=null)c.disconnect();}
  }).start();
 }
 String countdown(Store.Event e,Instant now){long s=Duration.between(now,e.time).getSeconds();if(s<=0)return t("now");return String.format(Locale.ROOT,"%02d:%02d:%02d",s/3600,(s/60)%60,s%60);}
 boolean matches(Store.Event e){
  String time=hhmm.withZone(utc).format(e.time);
  if(!advancedMatches(e,time))return false;
  String hay=(e.station+" "+Store.frequency(e)+" "+e.mode+" "+e.desc+" "+Lang.aliases(countries.get(e.station))+" "+time).toLowerCase(Locale.ROOT);
  hay=normalize(hay);
  for(String raw:normalize(search.getText().toString()).split(",")){
   String s=raw.trim();if(s.isEmpty())continue;
   Matcher fr=Pattern.compile("^(\\d+(?:\\.\\d+)?)\\s*-\\s*(\\d+(?:\\.\\d+)?)\\s*(?:khz)?$").matcher(s);
   Matcher hr=Pattern.compile("^(\\d{2}:\\d{2})\\s*-\\s*(\\d{2}:\\d{2})$").matcher(s);
   if(fr.matches()){double a=Double.parseDouble(fr.group(1)),b=Double.parseDouble(fr.group(2));if(e.khz==0||e.khz<Math.min(a,b)||e.khz>Math.max(a,b))return false;}
   else if(hr.matches()){String a=hr.group(1),b=hr.group(2);boolean ok=a.compareTo(b)<=0?time.compareTo(a)>=0&&time.compareTo(b)<=0:time.compareTo(a)>=0||time.compareTo(b)<=0;if(!ok)return false;}
   else if(!hay.contains(s))return false;
  }return true;
 }

 static String normalize(String s){return java.text.Normalizer.normalize(s.toLowerCase(Locale.ROOT).replace('ł','l'),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+","");}
 String offsets(Store.Event e){return Store.prefs(this).getString("event:"+e.key(),Store.prefs(this).getString("station:"+Store.station(e),""));}
 boolean advancedMatches(Store.Event e,String time){
  if(!fStation.isEmpty()&&!fStation.equals(e.station))return false;
  if(!fCountry.isEmpty()&&!fCountry.equals(countries.getOrDefault(e.station,"")))return false;
  if(!fMode.isEmpty()&&!fMode.equals(e.mode))return false;
  if(fAlarm==1&&offsets(e).isEmpty()||fAlarm==2&&!offsets(e).isEmpty())return false;
  if(!fMin.isEmpty()&&(e.khz<=0||e.khz<Double.parseDouble(fMin)))return false;
  if(!fMax.isEmpty()&&(e.khz<=0||e.khz>Double.parseDouble(fMax)))return false;
  if(!fFrom.isEmpty()&&!fTo.isEmpty()&&fFrom.compareTo(fTo)>0)return time.compareTo(fFrom)>=0||time.compareTo(fTo)<=0;
  return (fFrom.isEmpty()||time.compareTo(fFrom)>=0)&&(fTo.isEmpty()||time.compareTo(fTo)<=0);
 }
 boolean hasFilters(){return !fStation.isEmpty()||!fCountry.isEmpty()||!fMode.isEmpty()||!fMin.isEmpty()||!fMax.isEmpty()||!fFrom.isEmpty()||!fTo.isEmpty()||fAlarm!=0;}
 Spinner spinner(LinearLayout panel,String title,List<String> labels,int index){
  panel.addView(label(title));Spinner s=new Spinner(this,Spinner.MODE_DROPDOWN);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setSelection(Math.max(0,index));panel.addView(s,new LinearLayout.LayoutParams(-1,dp(43)));return s;
 }
 EditText field(LinearLayout l,String hint,String value,boolean numeric){EditText e=new EditText(this);e.setSingleLine();e.setTextSize(13);e.setHint(hint);e.setText(value);e.setInputType(numeric?android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL:android.text.InputType.TYPE_CLASS_DATETIME|android.text.InputType.TYPE_DATETIME_VARIATION_TIME);weight(l,e,1,dp(45));return e;}
 List<String> options(Set<String> values){ArrayList<String> a=new ArrayList<>(values);a.add(0,"");return a;}
 List<String> displayOptions(List<String> values,boolean country){List<String> a=new ArrayList<>();for(String v:values)a.add(v.isEmpty()?t("all"):country?StationInfo.flag(v)+" "+Lang.country(v,Lang.locale(this)):v);return a;}
 void filters(){
  Set<String> stations=new TreeSet<>(),cs=new TreeSet<>(),modes=new TreeSet<>();for(Store.Event e:events){stations.add(e.station);String c=countries.get(e.station);if(c!=null&&!c.isEmpty())cs.add(c);modes.add(e.mode);}
  if(!fStation.isEmpty())stations.add(fStation);if(!fCountry.isEmpty())cs.add(fCountry);if(!fMode.isEmpty())modes.add(fMode);
  List<String> st=options(stations),co=options(cs),mo=options(modes);
  LinearLayout panel=vertical();panel.setPadding(dp(16),dp(6),dp(16),dp(8));ScrollView scroll=new ScrollView(this);scroll.addView(panel);
  Spinner a=spinner(panel,t("station"),displayOptions(st,false),st.indexOf(fStation));Spinner b=spinner(panel,"QTH",displayOptions(co,true),co.indexOf(fCountry));Spinner c=spinner(panel,t("mode"),displayOptions(mo,false),mo.indexOf(fMode));
  panel.addView(label(t("freq")));LinearLayout fr=horizontal();EditText min=field(fr,t("from"),fMin,true),max=field(fr,t("to"),fMax,true);panel.addView(fr);
  panel.addView(label(t("time")));LinearLayout hr=horizontal();EditText from=field(hr,t("from")+" HH:mm",fFrom,false),to=field(hr,t("to")+" HH:mm",fTo,false);panel.addView(hr);
  Spinner al=spinner(panel,t("notifications"),Arrays.asList(t("all"),t("on"),t("off")),fAlarm);
  AlertDialog d=new AlertDialog.Builder(this).setTitle(t("filters")).setView(scroll).setNegativeButton(t("cancel"),null).setNeutralButton(t("clear"),(x,y)->{fStation=fCountry=fMode=fMin=fMax=fFrom=fTo="";fAlarm=0;render();}).setPositiveButton(t("apply"),null).create();
  d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{
   String lo=min.getText().toString().trim(),hi=max.getText().toString().trim(),tf=from.getText().toString().trim(),tt=to.getText().toString().trim();
   try{double l=lo.isEmpty()?0:Double.parseDouble(lo),h=hi.isEmpty()?Double.POSITIVE_INFINITY:Double.parseDouble(hi);if(!Double.isFinite(l)||(!hi.isEmpty()&&!Double.isFinite(h))||l<0||h<l||!validTime(tf)||!validTime(tt))throw new IllegalArgumentException();}
   catch(Exception ex){Toast.makeText(this,t("invalid"),Toast.LENGTH_SHORT).show();return;}
   fStation=st.get(a.getSelectedItemPosition());fCountry=co.get(b.getSelectedItemPosition());fMode=mo.get(c.getSelectedItemPosition());fMin=lo;fMax=hi;fFrom=tf;fTo=tt;fAlarm=al.getSelectedItemPosition();render();d.dismiss();
  }));d.show();
 }
 boolean validTime(String s){return s.isEmpty()||s.matches("(?:[01]\\d|2[0-3]):[0-5]\\d");}
 void render(){
  if(rows==null)return;rows.removeAllViews();countdowns.clear();int count=0,total=0;Instant now=Instant.now();
  for(Store.Event e:events){
   if(e.time.plusSeconds(60).isBefore(now))continue;total++;if(!matches(e)||count>=500)continue;count++;
   boolean enabled=!offsets(e).isEmpty();
   LinearLayout line=horizontal();line.setMinimumHeight(dp(57));line.setPadding(dp(3),dp(3),dp(3),dp(3));line.setBackground(surface(enabled?ACTIVE:count%2==0?PANEL:ALT,enabled?0xff17828e:0xff304550,8));
   TextView st=tableLabel(e.station,15,10,true);link(st,StationInfo.stationUrl(e.station,false));weight(line,st,0.84f,dp(49));
   String country=countries.get(e.station);String countryName=country==null?t("unknown"):Lang.country(country,Lang.locale(this));
   LinearLayout qth=vertical();qth.setGravity(Gravity.CENTER);qth.setPadding(dp(2),0,dp(2),0);
   TextView flag=tableLabel(StationInfo.flag(country),18,14,false);qth.addView(flag,new LinearLayout.LayoutParams(-1,dp(23)));
   TextView name=label(countryName);name.setGravity(Gravity.CENTER);name.setTextColor(MUTED);name.setPadding(0,0,0,0);name.setMaxLines(2);name.setAutoSizeTextTypeUniformWithConfiguration(8,11,1,TypedValue.COMPLEX_UNIT_SP);qth.addView(name,new LinearLayout.LayoutParams(-1,dp(26)));qth.setContentDescription(countryName);weight(line,qth,1.14f,dp(49));
   LinearLayout frequency=tablePair(e.khz==0?t("scan"):Store.frequency(e).replace(" kHz",""),e.mode,15,12);String tune=StationInfo.webSdr(e);if(tune!=null)frequency.setOnClickListener(v->open(tune));weight(line,frequency,1.28f,dp(49));
   String date=DateTimeFormatter.ofPattern("dd.MM",Locale.ROOT).withZone(utc).format(e.time);String time=hhmm.withZone(utc).format(e.time);
   LinearLayout utcTime=vertical();utcTime.setGravity(Gravity.CENTER);utcTime.setPadding(dp(3),0,dp(3),0);TextView dateLabel=tableLabel(date,11,9,false);dateLabel.setTextColor(MUTED);TextView timeLabel=tableLabel(time,15,10,true);utcTime.addView(dateLabel,new LinearLayout.LayoutParams(-1,dp(20)));utcTime.addView(timeLabel,new LinearLayout.LayoutParams(-1,dp(25)));
   String scheduleUrl=StationInfo.stationUrl(e.station,true);if(scheduleUrl!=null)utcTime.setOnClickListener(v->open(scheduleUrl));weight(line,utcTime,0.98f,dp(49));
   TextView cd=tableLabel(countdown(e,now),13,10,enabled);cd.setTypeface(Typeface.MONOSPACE,enabled?Typeface.BOLD:Typeface.NORMAL);cd.setTextColor(enabled?CYAN:MUTED);weight(line,cd,1.16f,dp(49));countdowns.put(e,cd);
   TextView bell=label("");icon(bell,enabled?R.drawable.ic_bell:R.drawable.ic_bell_off,enabled?CYAN:MUTED,23);bell.setPadding(dp(7),0,0,0);bell.setContentDescription(t("notifications")+" "+e.station+" "+t(enabled?"on":"off"));bell.setOnClickListener(v->configure(e));bell.setBackground(surface(0x00000000,enabled?CYAN:EDGE,6));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(dp(38),dp(40));bp.setMargins(dp(3),0,dp(3),0);line.addView(bell,bp);
   LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(4);rows.addView(line,rp);
   if(!e.desc.isEmpty())line.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(e.name).setMessage(e.desc).setPositiveButton("OK",null).show());
  }
  long last=Store.prefs(this).getLong("last_fetch",0);
  status.setText(t("upcoming")+": "+(total==count?String.valueOf(total):count+"/"+total));updated.setText(t("updated")+": "+(last==0?"—":hhmm.withZone(utc).format(Instant.ofEpochMilli(last))+" UTC"));
  updateNotice();
  filterButton.setBackground(surface(hasFilters()?ACTIVE:PANEL,CYAN,7));
 }
 TextView tableLabel(String value,int max,int min,boolean bold){TextView v=label(value);v.setPadding(dp(3),0,dp(3),0);v.setGravity(Gravity.CENTER);if(bold)v.setTypeface(null,Typeface.BOLD);fit(v,max,min);return v;}
 void tableHeader(LinearLayout line,String name,float w){TextView v=tableLabel(name,12,8,true);weight(line,v,w,dp(34));}
 LinearLayout tablePair(String first,String second,int main,int sub){LinearLayout l=vertical();l.setGravity(Gravity.CENTER);l.setPadding(dp(2),0,dp(2),0);TextView f=tableLabel(first,main,10,true);TextView s=tableLabel(second,sub,9,false);s.setTextColor(MUTED);l.addView(f,new LinearLayout.LayoutParams(-1,dp(25)));l.addView(s,new LinearLayout.LayoutParams(-1,dp(20)));return l;}
 void updateNotice(){
  boolean needsExact=!busy&&failure.isEmpty()&&!Store.allowed(this);
  String message=busy?t("loading"):!failure.isEmpty()?t("error")+" • "+t("cached"):needsExact?t("permission"):"";
  notice.setText(message);notice.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);
  notice.setOnClickListener(needsExact?v->{if(Build.VERSION.SDK_INT>=31)try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(ActivityNotFoundException ignored){}}:null);
  notice.setClickable(needsExact);
 }
 void link(TextView v,String url){if(url!=null)v.setOnClickListener(w->open(url));}
 static final int[] OFFSETS={60,30,15,5,0};
 String[] options(){return new String[]{t("before60"),t("before30"),t("before15"),t("before5"),t("start")};}
 void configure(Store.Event e){
  String[] scopes={t("event"),t("allstation")+" "+Store.station(e)};
  new AlertDialog.Builder(this).setTitle(t("notifications")+" – "+e.station).setItems(scopes,(d,w)->{
   String key=w==0?"event:"+e.key():"station:"+Store.station(e);
   android.content.SharedPreferences p=Store.prefs(this);
   String old=p.getString(key,w==0?p.getString("station:"+Store.station(e),""):"");
   Set<String> selected=new HashSet<>();for(String s:old.split(","))selected.add(s.trim());
   boolean[] checked=new boolean[OFFSETS.length];
   for(int i=0;i<checked.length;i++)checked[i]=selected.contains(String.valueOf(OFFSETS[i]));
   new AlertDialog.Builder(this).setTitle(scopes[w]).setMultiChoiceItems(options(),checked,(dialog,i,on)->checked[i]=on)
    .setNegativeButton(t("cancel"),null).setPositiveButton(t("save"),(dialog,which)->{
     StringJoiner value=new StringJoiner(",");for(int i=0;i<checked.length;i++)if(checked[i])value.add(String.valueOf(OFFSETS[i]));
     android.content.SharedPreferences.Editor edit=p.edit().putString(key,value.toString());
     if(w==1){for(String k:p.getAll().keySet())if(k.startsWith("event:"+e.station+"|"))edit.remove(k);}
     edit.apply();
     if(value.length()>0){
      if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},2);

     }
     Store.schedule(this);render();
    }).show();
  }).setNegativeButton(t("cancel"),null).show();
 }
}
