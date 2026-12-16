package pl.priyom;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.net.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
/** One shared request for both activity and widgets; immutable calendar cache is published before QTH enrichment. */
final class CalendarRefresh {
 interface Callback {void done(boolean success);}
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static final ExecutorService WORKER=Executors.newSingleThreadExecutor();
 private static final List<Callback> callbacks=new ArrayList<>();
 private static volatile boolean running;
 static boolean running(){return running;}
 static void request(Context context,Callback callback){
  Context c=context.getApplicationContext();
  if(Looper.myLooper()!=Looper.getMainLooper()){MAIN.post(()->request(c,callback));return;}
  if(callback!=null)callbacks.add(callback);
  if(running)return;running=true;PriyomWidget.updateAll(c);
  WORKER.execute(()->{
   boolean success=false;
   try{
    String raw=download();List<Store.Event> events=Store.parse(raw);
    Store.saveCalendar(c,raw,events);Store.schedule(c);success=true;
    MAIN.post(()->PriyomWidget.updateAll(c));
    Map<String,String> previous=StationInfo.verified();previous.putAll(StationInfo.cached(c));
    Set<String> ids=new LinkedHashSet<>();for(Store.Event e:events)ids.add(e.station);
    try{Map<String,String> fresh=StationInfo.download(ids,previous);if(!fresh.isEmpty()){Map<String,String> merged=new HashMap<>(previous);merged.putAll(fresh);if(!merged.equals(previous))StationInfo.save(c,merged);}}catch(Exception ignored){}
   }catch(Exception ignored){}
   final boolean ok=success;
   MAIN.post(()->{
    running=false;List<Callback> completed=new ArrayList<>(callbacks);callbacks.clear();PriyomWidget.updateAll(c);
    for(Callback cb:completed)cb.done(ok);
   });
  });
 }
 private static String download()throws IOException {
  HttpURLConnection c=(HttpURLConnection)new URL(ScheduleWindow.calendarUrl(Instant.now())).openConnection();
  try{
   c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","Priyom-Android/1.8.1");
   int http=c.getResponseCode();if(http!=200)throw new IOException("HTTP "+http);
   try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>4*1024*1024)throw new IOException("Calendar too large");out.write(b,0,n);}return out.toString("UTF-8");
   }
  }finally{c.disconnect();}
 }
 private CalendarRefresh(){}
}
