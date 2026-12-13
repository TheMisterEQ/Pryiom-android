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
import android.graphics.drawable.GradientDrawable;
import android.graphics.Insets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.io.*;
import java.net.*;
import java.util.regex.*;

public class MainActivity extends Activity {
 LinearLayout rows; TextView clock,status; EditText search; Button refreshButton;
 final Handler h=new Handler(Looper.getMainLooper());
 List<Store.Event> events=new ArrayList<>();
 final Map<Store.Event,TextView> countdowns=new LinkedHashMap<>();
 boolean busy=false,active=false,destroyed=false; String failure="";
 Map<String,String> countries=new HashMap<>(); int refreshGeneration=0;
 final ZoneId utc=ZoneOffset.UTC,local=ZoneId.of("Europe/Warsaw");
 final DateTimeFormatter hhmm=DateTimeFormatter.ofPattern("HH:mm");
 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setPadding(dp(3),dp(5),dp(3),dp(5));t.setTextSize(13);return t;}
 Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setOnClickListener(v->r.run());return b;}
 void col(LinearLayout line,TextView t,float weight){line.addView(t,new LinearLayout.LayoutParams(0,-2,weight));}
 public void onCreate(Bundle b){
  super.onCreate(b);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(8),dp(8),dp(8),dp(6));
  if(Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(false);root.setOnApplyWindowInsetsListener((v,insets)->{Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());Insets ime=insets.getInsets(WindowInsets.Type.ime());v.setPadding(dp(8)+bars.left,dp(8)+bars.top,dp(8)+bars.right,dp(6)+Math.max(bars.bottom,ime.bottom));return insets;});}
  setContentView(root);root.requestApplyInsets();
  countries=StationInfo.cached(this);
  clock=label("");root.addView(clock);
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=label("PRIYOM.ORG");title.setTypeface(null,1);col(bar,title,1);
  refreshButton=button("Odśwież",()->refresh());bar.addView(refreshButton);root.addView(bar);
  status=label("");status.setTextSize(12);root.addView(status);
  search=new EditText(this);search.setSingleLine();search.setTextSize(14);search.setHint("E11, USB, 07:00, 3000-10000 kHz");root.addView(search);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){render();}public void afterTextChanged(Editable e){}});
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
  col(header,label("Stacja"),0.85f);qthCell(header,"QTH","QTH");col(header,label("kHz / tryb"),1.55f);col(header,label("UTC"),1.0f);col(header,label("Za"),1.0f);
  TextView bell=label("🔔");bell.setGravity(Gravity.CENTER);header.addView(bell,new LinearLayout.LayoutParams(dp(40),-2));root.addView(header);
  ScrollView sc=new ScrollView(this);rows=new LinearLayout(this);rows.setOrientation(1);sc.addView(rows);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  events=Store.events(this);render();refresh();
 }
 final Runnable tick=new Runnable(){public void run(){
  if(!active)return;Instant now=Instant.now();DateTimeFormatter fmt=DateTimeFormatter.ofPattern("HH:mm:ss");
  clock.setText("UTC "+fmt.withZone(utc).format(now)+"   PL "+fmt.withZone(local).format(now));
  boolean expired=false;
  for(Map.Entry<Store.Event,TextView> item:countdowns.entrySet()){item.getValue().setText(countdown(item.getKey(),now));if(item.getKey().time.plusSeconds(60).isBefore(now))expired=true;}
  if(expired)render();h.postDelayed(this,1000);
 }};
 protected void onStart(){super.onStart();active=true;h.post(tick);}
 protected void onStop(){active=false;h.removeCallbacks(tick);super.onStop();}
 protected void onDestroy(){destroyed=true;super.onDestroy();}
 protected void onResume(){super.onResume();Store.schedule(this);}
 String read(InputStream in)throws IOException{try(InputStream x=in;ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=x.read(b))!=-1){o.write(b,0,n);if(o.size()>4*1024*1024)throw new IOException("Odpowiedź za duża");}return o.toString("UTF-8");}}
 void refresh(){
  if(busy||destroyed)return;final int generation=++refreshGeneration;busy=true;failure="";refreshButton.setEnabled(false);status.setText("Pobieranie harmonogramu Priyom…");
  new Thread(()->{
   HttpURLConnection c=null;
   try{
    c=(HttpURLConnection)new URL(Store.url()).openConnection();c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","PriyomPlus-Android/1.1");
    int http=c.getResponseCode();if(http!=200)throw new IOException("HTTP "+http);
    String raw=read(c.getInputStream());List<Store.Event> parsed=Store.parse(raw);
    runOnUiThread(()->{if(destroyed)return;busy=false;refreshButton.setEnabled(true);Store.prefs(this).edit().putString("calendar_json",raw).putLong("last_fetch",System.currentTimeMillis()).apply();events=parsed;Store.schedule(this);render();});
    Map<String,String> fresh=StationInfo.download();
    runOnUiThread(()->{if(destroyed||generation!=refreshGeneration||fresh.isEmpty())return;countries.putAll(fresh);StationInfo.save(this,countries);render();});
   }catch(Exception e){runOnUiThread(()->{if(destroyed)return;busy=false;refreshButton.setEnabled(true);failure="Błąd pobierania: "+e.getMessage();render();});}
   finally{if(c!=null)c.disconnect();}
  }).start();
 }
 String countdown(Store.Event e,Instant now){long s=Duration.between(now,e.time).getSeconds();if(s<=0)return "TERAZ";return String.format(Locale.ROOT,"%02d:%02d:%02d",s/3600,(s/60)%60,s%60);}
 boolean matches(Store.Event e){
  String time=hhmm.withZone(utc).format(e.time);
  String hay=(e.station+" "+Store.frequency(e)+" "+e.mode+" "+e.desc+" "+countries.getOrDefault(e.station,"")+" "+StationInfo.code(countries.get(e.station))+" "+time).toLowerCase(Locale.ROOT);
  for(String raw:search.getText().toString().toLowerCase(Locale.ROOT).split(",")){
   String s=raw.trim();if(s.isEmpty())continue;
   Matcher fr=Pattern.compile("^(\\d+(?:\\.\\d+)?)\\s*-\\s*(\\d+(?:\\.\\d+)?)\\s*(?:khz)?$").matcher(s);
   Matcher hr=Pattern.compile("^(\\d{2}:\\d{2})\\s*-\\s*(\\d{2}:\\d{2})$").matcher(s);
   if(fr.matches()){double a=Double.parseDouble(fr.group(1)),b=Double.parseDouble(fr.group(2));if(e.khz==0||e.khz<Math.min(a,b)||e.khz>Math.max(a,b))return false;}
   else if(hr.matches()){String a=hr.group(1),b=hr.group(2);boolean ok=a.compareTo(b)<=0?time.compareTo(a)>=0&&time.compareTo(b)<=0:time.compareTo(a)>=0||time.compareTo(b)<=0;if(!ok)return false;}
   else if(!hay.contains(s))return false;
  }return true;
 }
 void render(){
  if(rows==null)return;rows.removeAllViews();countdowns.clear();int count=0;Instant now=Instant.now();
  for(Store.Event e:events){
   if(e.time.plusSeconds(60).isBefore(now)||!matches(e))continue;count++;
   LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);if(count%2==0)line.setBackgroundColor(0x10202020);
   TextView st=label(e.station);link(st,StationInfo.stationUrl(e.station,false));col(line,st,0.85f);
   String country=countries.get(e.station);qthCell(line,StationInfo.flag(country),country==null?"Nieznane QTH":country);
   TextView freq=label(Store.frequency(e)+"\n"+e.mode);String tune=StationInfo.webSdr(e);if(tune!=null)link(freq,tune);col(line,freq,1.55f);
   TextView utcTime=label(Store.format(e,utc).replace(' ','\n'));link(utcTime,StationInfo.stationUrl(e.station,true));col(line,utcTime,1.0f);TextView cd=label(countdown(e,now));cd.setTextSize(11);col(line,cd,1.0f);countdowns.put(e,cd);
   String offsets=Store.prefs(this).getString("event:"+e.key(),Store.prefs(this).getString("station:"+Store.station(e),""));
   TextView b=label(offsets.isEmpty()?"🔕":"🔔");b.setTextSize(17);b.setGravity(Gravity.CENTER);b.setPadding(0,0,0,0);b.setContentDescription("Powiadomienia "+e.station+(offsets.isEmpty()?", wyłączone":", włączone"));b.setOnClickListener(v->configure(e));GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(5));bg.setColor(Color.TRANSPARENT);if(offsets.isEmpty())bg.setStroke(dp(1),0xff808080);else bg.setStroke(dp(1),0xff80cbc4);b.setBackground(bg);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(dp(36),dp(38));bp.setMargins(dp(2),dp(3),dp(2),dp(3));line.addView(b,bp);rows.addView(line);
   if(!e.desc.isEmpty())line.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(e.name).setMessage(e.desc).setPositiveButton("OK",null).show());
   if(count>=500)break;
  }
  long last=Store.prefs(this).getLong("last_fetch",0);
  String updated=last==0?"": " • aktualizacja "+hhmm.withZone(utc).format(Instant.ofEpochMilli(last))+" UTC";
  status.setText((busy?"Pobieranie…":(!failure.isEmpty()?failure+" • dane zapisane": "Nadchodzące: "+count+updated))+(Store.allowed(this)?"":" • brak zgody na dokładne alarmy"));
 }
 void qthCell(LinearLayout line,String text,String description){TextView t=label(text);t.setGravity(Gravity.CENTER);t.setContentDescription(description);t.setTextSize(text.equals("QTH")?11:16);line.addView(t,new LinearLayout.LayoutParams(dp(35),-2));}
 void link(TextView t,String url){if(url==null)return;t.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException ex){Toast.makeText(this,"Brak przeglądarki",Toast.LENGTH_SHORT).show();}});}
 static final int[] OFFSETS={60,30,15,5,0};
 static final String[] OPTIONS={"1 godzinę przed emisją","30 minut przed emisją","15 minut przed emisją","5 minut przed emisją","W momencie rozpoczęcia emisji"};
 void configure(Store.Event e){
  String[] scopes={"Tylko ta emisja","Wszystkie emisje "+Store.station(e)};
  new AlertDialog.Builder(this).setTitle("Powiadomienia – "+e.station).setItems(scopes,(d,w)->{
   String key=w==0?"event:"+e.key():"station:"+Store.station(e);
   android.content.SharedPreferences p=Store.prefs(this);
   String old=p.getString(key,w==0?p.getString("station:"+Store.station(e),""):"");
   Set<String> selected=new HashSet<>();for(String s:old.split(","))selected.add(s.trim());
   boolean[] checked=new boolean[OFFSETS.length];
   for(int i=0;i<checked.length;i++)checked[i]=selected.contains(String.valueOf(OFFSETS[i]));
   new AlertDialog.Builder(this).setTitle(scopes[w]).setMultiChoiceItems(OPTIONS,checked,(dialog,i,on)->checked[i]=on)
    .setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(dialog,which)->{
     StringJoiner value=new StringJoiner(",");for(int i=0;i<checked.length;i++)if(checked[i])value.add(String.valueOf(OFFSETS[i]));
     android.content.SharedPreferences.Editor edit=p.edit().putString(key,value.toString());
     if(w==1){for(String k:p.getAll().keySet())if(k.startsWith("event:"+e.station+"|"))edit.remove(k);}
     edit.apply();
     if(value.length()>0){
      if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},2);
      if(!Store.allowed(this)&&Build.VERSION.SDK_INT>=31)try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(ActivityNotFoundException ignored){}
     }
     Store.schedule(this);render();
    }).show();
  }).setNegativeButton("Anuluj",null).show();
 }
}
