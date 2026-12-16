package pl.priyom;
import android.content.*; import android.app.*; import android.net.Uri; import android.os.Build; import java.time.*; import java.time.format.*; import java.util.*; import java.util.regex.*;
final class Store {
 static String cachedCalendarRaw; static List<Event> cachedEvents;
 static final DateTimeFormatter DISPLAY_FORMAT=DateTimeFormatter.ofPattern("dd.MM HH:mm");
 static final String CHANNEL="broadcasts";
 static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("priyom",0);}
 static class Event {
  final String id,name,desc,station,mode,frequency,key; final double khz; final Instant time,end;
  Event(String i,String st,double f,String m,String d,Instant t){this(i,st,f,m,d,t,t);}
  Event(String i,String st,double f,String m,String d,Instant t,Instant finish){id=i;station=st;khz=f;mode=m;desc=d;time=t;end=finish==null||finish.isBefore(t)?t:finish;frequency=f==0?"Search":java.math.BigDecimal.valueOf(f).stripTrailingZeros().toPlainString()+" kHz";key=i+"|"+t;name=st+" "+frequency+" "+m;}
  String key(){return key;}
 }
 static final Comparator<Event> COMPLETED_ORDER=Comparator.comparing((Event e)->e.end).reversed().thenComparing(e->e.time,Comparator.reverseOrder()).thenComparing(e->e.id);
 static synchronized void saveCalendar(Context c,String raw,List<Event> parsed){
  cachedCalendarRaw=raw;cachedEvents=Collections.unmodifiableList(new ArrayList<>(parsed));
  prefs(c).edit().putString("calendar_json",raw).putLong("last_fetch",System.currentTimeMillis()).apply();
 }
 static String frequency(Event e){return e.frequency;}
 static final Pattern SUMMARY=Pattern.compile("^([A-Za-z0-9]+)\\s+(.+)$");
 static final Pattern FREQ=Pattern.compile("\\d+(?:\\.\\d+)?");
 static List<Event> parse(String raw)throws org.json.JSONException{
  org.json.JSONArray items=new org.json.JSONObject(raw).getJSONArray("items");
  Map<String,Event> unique=new LinkedHashMap<>();
  for(int i=0;i<items.length();i++){
   org.json.JSONObject item=items.optJSONObject(i);if(item==null||"cancelled".equals(item.optString("status")))continue;
   org.json.JSONObject st=item.optJSONObject("start");if(st==null)continue;
   Instant time;try{time=OffsetDateTime.parse(st.optString("dateTime")).toInstant();}catch(Exception ex){continue;}
   Instant end=time;org.json.JSONObject finish=item.optJSONObject("end");if(finish!=null)try{end=OffsetDateTime.parse(finish.optString("dateTime")).toInstant();}catch(Exception ignored){}
   Matcher m=SUMMARY.matcher(item.optString("summary"));if(!m.matches())continue;
   String station=m.group(1).toUpperCase(Locale.ROOT),rest=m.group(2).trim();
   if(rest.startsWith("Search")){
    Event e=new Event(station+"|search",station,0,"-",rest.substring(6).trim(),time,end);unique.put(e.key(),e);continue;
   }
   int k=rest.lastIndexOf("kHz");if(k<0)continue;
   String after=rest.substring(k+3).trim();if(after.isEmpty())continue;
   String[] mode=after.split("\\s+",2);Matcher f=FREQ.matcher(rest.substring(0,k+3));
   while(f.find()){
    double freq;try{freq=Double.parseDouble(f.group());}catch(Exception ex){continue;}
    if(freq<.001||freq>3000000)continue;
    Event e=new Event(station+"|"+freq+"|"+mode[0],station,freq,mode[0],mode.length>1?mode[1]:"",time,end);unique.put(e.key(),e);
   }
  }
  List<Event> out=new ArrayList<>(unique.values());out.sort(Comparator.comparing(e->e.time));return out;
 }
 static synchronized List<Event> events(Context c){String raw=prefs(c).getString("calendar_json","");if(raw.equals(cachedCalendarRaw)&&cachedEvents!=null)return cachedEvents;try{cachedEvents=Collections.unmodifiableList(parse(raw));}catch(Exception ex){cachedEvents=Collections.emptyList();}cachedCalendarRaw=raw;return cachedEvents;}
 static String station(Event e){return e.station;}
 static String format(Event e,ZoneId z){return DISPLAY_FORMAT.withZone(z).format(e.time);}
 static PendingIntent intent(Context c,String key,String title,String body){Intent i=new Intent(c,AlarmReceiver.class).setData(Uri.parse("priyom://alarm/"+Uri.encode(key))).putExtra("title",title).putExtra("body",body);return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static boolean globalEnabled(Context c){return prefs(c).getBoolean("global_notifications",true);}
 static void setGlobalEnabled(Context c,boolean enabled){
  prefs(c).edit().putBoolean("global_notifications",enabled).apply();
  schedule(c);
  if(!enabled)c.getSystemService(NotificationManager.class).cancelAll();
 }
 static boolean allowed(Context c){return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();}
 static synchronized void schedule(Context c){var p=prefs(c);AlarmManager a=c.getSystemService(AlarmManager.class);for(String k:p.getStringSet("scheduled",Collections.emptySet()))a.cancel(intent(c,k,"",""));Set<String> keys=new HashSet<>();Instant now=Instant.now();if(globalEnabled(c)){for(Event e:events(c)){if(!e.time.isAfter(now))continue;String offsets=p.getString("event:"+e.key(),p.getString("station:"+station(e),""));for(String s:offsets.split(",")){try{int n=Integer.parseInt(s.trim());if(n<0||n>10080)continue;long at=e.time.minusSeconds(n*60L).toEpochMilli();if(at<=System.currentTimeMillis())continue;String k=e.key()+"/"+n;String body=(e.khz==0?e.station+" "+Lang.get(c,"scan"):e.name)+"\nUTC: "+format(e,ZoneOffset.UTC)+" | LOCAL: "+format(e,ZoneId.systemDefault())+"\n"+e.desc;PendingIntent pi=intent(c,k,station(e)+(n==0?" • "+Lang.get(c,"start_short"):" • "+n+" "+Lang.get(c,"before")),body);if(allowed(c)){try{a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);}catch(SecurityException ex){a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);}}else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);keys.add(k);}catch(Exception ignored){}}}}p.edit().putStringSet("scheduled",keys).apply();}
}
