package pl.priyomplus;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import android.view.*;
import android.text.*;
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
 final ZoneId utc=ZoneOffset.UTC,local=ZoneId.of("Europe/Warsaw");
 final DateTimeFormatter hhmm=DateTimeFormatter.ofPattern("HH:mm");
 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setPadding(dp(4),dp(6),dp(4),dp(6));return t;}
 Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setOnClickListener(v->r.run());return b;}
 void col(LinearLayout line,TextView t,float weight){line.addView(t,new LinearLayout.LayoutParams(0,-2,weight));}
 public void onCreate(Bundle b){
  super.onCreate(b);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(8),dp(8),dp(8),dp(6));setContentView(root);
  clock=label("");root.addView(clock);
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=label("PRIYOM.ORG");title.setTypeface(null,1);col(bar,title,1);
  refreshButton=button("Odśwież",()->refresh());bar.addView(refreshButton);root.addView(bar);
  status=label("");status.setTextSize(12);root.addView(status);
  search=new EditText(this);search.setSingleLine();search.setTextSize(14);search.setHint("E11, USB, 07:00, 3000-10000 kHz");root.addView(search);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){render();}public void afterTextChanged(Editable e){}});
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
  col(header,label("Stacja"),1.1f);col(header,label("kHz / tryb"),1.8f);col(header,label("UTC"),1.0f);col(header,label("Za"),1.0f);
  TextView bell=label("🔔");bell.setGravity(Gravity.CENTER);header.addView(bell,new LinearLayout.LayoutParams(dp(46),-2));root.addView(header);
  ScrollView sc=new ScrollView(this);rows=new LinearLayout(this);rows.setOrientation(1);sc.addView(rows);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  events=Store.events(this);render();
 }
 final Runnable tick=new Runnable(){public void run(){
  if(!active)return;Instant now=Instant.now();DateTimeFormatter fmt=DateTimeFormatter.ofPattern("HH:mm:ss");
  clock.setText("UTC "+fmt.withZone(utc).format(now)+"   PL "+fmt.withZone(local).format(now));
  boolean expired=false;
  for(Map.Entry<Store.Event,TextView> item:countdowns.entrySet()){item.getValue().setText(countdown(item.getKey(),now));if(item.getKey().time.plusSeconds(60).isBefore(now))expired=true;}
  if(expired)render();h.postDelayed(this,1000);
 }};
 final Runnable periodic=new Runnable(){public void run(){if(!active)return;refresh();h.postDelayed(this,300000);}};
 protected void onStart(){super.onStart();active=true;h.post(tick);h.post(periodic);}
 protected void onStop(){active=false;h.removeCallbacks(tick);h.removeCallbacks(periodic);super.onStop();}
 protected void onDestroy(){destroyed=true;super.onDestroy();}
 protected void onResume(){super.onResume();Store.schedule(this);}
 String read(InputStream in)throws IOException{try(InputStream x=in;ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=x.read(b))!=-1){o.write(b,0,n);if(o.size()>4*1024*1024)throw new IOException("Odpowiedź za duża");}return o.toString("UTF-8");}}
 void refresh(){
  if(busy||destroyed)return;busy=true;failure="";refreshButton.setEnabled(false);status.setText("Pobieranie harmonogramu Priyom…");
  new Thread(()->{
   HttpURLConnection c=null;
   try{
    c=(HttpURLConnection)new URL(Store.url()).openConnection();c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","PriyomPlus-Android/1.1");
    int http=c.getResponseCode();if(http!=200)throw new IOException("HTTP "+http);
    String raw=read(c.getInputStream());List<Store.Event> parsed=Store.parse(raw);
    runOnUiThread(()->{if(destroyed)return;busy=false;refreshButton.setEnabled(true);Store.prefs(this).edit().putString("calendar_json",raw).putLong("last_fetch",System.currentTimeMillis()).apply();events=parsed;Store.schedule(this);render();});
   }catch(Exception e){runOnUiThread(()->{if(destroyed)return;busy=false;refreshButton.setEnabled(true);failure="Błąd pobierania: "+e.getMessage();render();});}
   finally{if(c!=null)c.disconnect();}
  }).start();
 }
 String countdown(Store.Event e,Instant now){long s=Duration.between(now,e.time).getSeconds();if(s<=0)return "TERAZ";return String.format(Locale.ROOT,"%02d:%02d:%02d",s/3600,(s/60)%60,s%60);}
 boolean matches(Store.Event e){
  String time=hhmm.withZone(utc).format(e.time);
  String hay=(e.station+" "+Store.frequency(e)+" "+e.mode+" "+e.desc+" "+time).toLowerCase(Locale.ROOT);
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
   col(line,label(e.station),1.1f);col(line,label(Store.frequency(e)+"\n"+e.mode),1.8f);
   col(line,label(Store.format(e,utc)),1.0f);TextView cd=label(countdown(e,now));cd.setTextSize(12);col(line,cd,1.0f);countdowns.put(e,cd);
   String offsets=Store.prefs(this).getString("event:"+e.key(),Store.prefs(this).getString("station:"+Store.station(e),""));
   Button b=button(offsets.isEmpty()?"🔕":"🔔",()->configure(e));b.setContentDescription("Powiadomienia "+e.station);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(0,0,0,0);line.addView(b,new LinearLayout.LayoutParams(dp(46),dp(46)));rows.addView(line);
   if(!e.desc.isEmpty())line.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(e.name).setMessage(e.desc).setPositiveButton("OK",null).show());
   if(count>=500)break;
  }
  long last=Store.prefs(this).getLong("last_fetch",0);
  String updated=last==0?"": " • aktualizacja "+hhmm.withZone(utc).format(Instant.ofEpochMilli(last))+" UTC";
  status.setText((busy?"Pobieranie…":(!failure.isEmpty()?failure+" • dane zapisane": "Nadchodzące: "+count+updated))+(Store.allowed(this)?"":" • brak zgody na dokładne alarmy"));
 }
 void configure(Store.Event e){String[] choices={"Ta emisja","Wszystkie emisje "+Store.station(e)};new AlertDialog.Builder(this).setTitle("Powiadomienia").setItems(choices,(d,w)->{String key=w==0?"event:"+e.key():"station:"+Store.station(e);EditText input=new EditText(this);input.setHint("60,15 (puste = wyłączone)");input.setText(Store.prefs(this).getString(key,""));new AlertDialog.Builder(this).setTitle(choices[w]).setView(input).setPositiveButton("Zapisz",(a,b)->{String value=input.getText().toString().trim();if(!value.isEmpty()&&!value.matches("\\d{1,5}(\\s*,\\s*\\d{1,5})*")){Toast.makeText(this,"Podaj minuty oddzielone przecinkami",Toast.LENGTH_LONG).show();return;}Store.prefs(this).edit().putString(key,value).apply();if(!value.isEmpty()){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},2);if(!Store.allowed(this)&&Build.VERSION.SDK_INT>=31)startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}Store.schedule(this);render();}).setNegativeButton("Anuluj",null).show();}).show();}
}
