package pl.priyom;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.*;
import java.net.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
/** Calendar completion is independent of best-effort QTH metadata enrichment. */
final class CalendarRefresh {
 interface Callback {void done(boolean success);}
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static final ExecutorService WORKER=Executors.newSingleThreadExecutor();
 private static final ExecutorService QTH=Executors.newSingleThreadExecutor();
 private static final AtomicBoolean enriching=new AtomicBoolean();
 private static final List<Callback> callbacks=new ArrayList<>();
 private static volatile boolean running;
 private static volatile String lastError="";
 static boolean running(){return running;}
 static String errorDetail(){return lastError.isEmpty()?"":" • "+lastError;}
 static void request(Context context,Callback callback){
  Context c=context.getApplicationContext();
  if(Looper.myLooper()!=Looper.getMainLooper()){MAIN.post(()->request(c,callback));return;}
  if(callback!=null)callbacks.add(callback);
  if(running)return;
  running=true;lastError="";PriyomWidget.updateAll(c);
  WORKER.execute(()->{
   List<Store.Event> events=null;
   String failure="";
   try{
    String raw=downloadWithRetry();List<Store.Event> parsed=Store.parse(raw);
    // Do not replace good cached data with an invalid, unrecognized response.
    if(parsed.isEmpty()&&new org.json.JSONObject(raw).getJSONArray("items").length()>0)
     throw new IOException("Unrecognized calendar data");
    Store.saveCalendar(c,raw,parsed);events=parsed;
    try{Store.schedule(c);}catch(RuntimeException ex){Log.w("PriyomRefresh","Reminder rescheduling failed",ex);}
   }catch(Exception ex){
    Log.w("PriyomRefresh","Calendar download failed",ex);
    String message=ex.getMessage();
    failure=ex.getClass().getSimpleName()+(message==null||message.isEmpty()?"":": "+message);
    if(failure.length()>180)failure=failure.substring(0,180);
   }
   final boolean ok=events!=null;final String error=failure;
   final List<Store.Event> completedEvents=events;
   MAIN.post(()->{
    lastError=error;running=false;
    List<Callback> completed=new ArrayList<>(callbacks);callbacks.clear();
    PriyomWidget.updateAll(c);
    for(Callback cb:completed)cb.done(ok);
    if(ok)enrich(c,completedEvents);
   });
  });
 }
 private static void enrich(Context c,List<Store.Event> events){
  // Cached/verified QTH already covers known stations. Avoid another network
  // request for these on every manual calendar refresh.
  Map<String,String> previous=StationInfo.verified();previous.putAll(StationInfo.cached(c));
  Set<String> ids=new LinkedHashSet<>();for(Store.Event e:events)if(!previous.containsKey(e.station))ids.add(e.station);
  if(ids.isEmpty()||!enriching.compareAndSet(false,true))return;
  QTH.execute(()->{
   try{
    Map<String,String> fresh=StationInfo.download(ids,previous);
    if(!fresh.isEmpty()){Map<String,String> merged=new HashMap<>(previous);merged.putAll(fresh);
     if(!merged.equals(previous)){StationInfo.save(c,merged);MAIN.post(()->PriyomWidget.updateAll(c));}}
   }catch(Exception ex){Log.w("PriyomRefresh","Optional QTH lookup failed",ex);}
   finally{enriching.set(false);}
  });
 }
 private static String downloadWithRetry()throws IOException{
  try{return download();}catch(SocketTimeoutException|ConnectException ex){return download();}
 }
 private static String download()throws IOException {
  HttpURLConnection c=(HttpURLConnection)new URL(ScheduleWindow.calendarUrl(Instant.now())).openConnection();
  try{
   c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setUseCaches(false);
   c.setRequestProperty("Cache-Control","no-cache");
   c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","Priyom-Android/1.8.4");
   int http=c.getResponseCode();if(http!=200)throw new IOException("HTTP "+http);
   try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>4*1024*1024)throw new IOException("Calendar too large");out.write(b,0,n);}return out.toString("UTF-8");
   }
  }finally{c.disconnect();}
 }
 private CalendarRefresh(){}
}
