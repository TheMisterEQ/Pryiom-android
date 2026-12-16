package pl.priyom;
import android.app.*;
import android.app.job.*;
import android.appwidget.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.os.Parcel;
import android.util.Log;
import android.view.View;
import android.widget.RemoteViews;
import java.time.*;
/** LAB4: isolated native timers, no foreground service. */
public class PriyomWidget extends AppWidgetProvider {
 static final String BELL="pl.priyom.widget.BELL",TIME="pl.priyom.widget.TIME",REFRESH="pl.priyom.widget.REFRESH",TRANSITION="pl.priyom.widget.TRANSITION";
 static final int JOB=1801;
 static final String LIVE="pl.priyom.widget.LIVE";
 static final String SECONDS_PREF="lab_native_seconds";
 static final int MAX_COLLECTION_BYTES=800*1024;
 static final String MODE_PREF="lab4_native_seconds";
 static volatile String lastResult="";
 static boolean wantsSeconds(Context c){return Build.VERSION.SDK_INT>=31&&Store.prefs(c).getBoolean(MODE_PREF,true);}
 // All updates run on the calling app thread as before; no periodic worker.
 static int directSize(RemoteViews views){
  Parcel parcel=Parcel.obtain();try{views.writeToParcel(parcel,0);return parcel.dataSize();}finally{parcel.recycle();}
 }
 static int[] ids(Context c){return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,PriyomWidget.class));}
 static PendingIntent action(Context c,String action){return PendingIntent.getBroadcast(c,0,new Intent(c,PriyomWidget.class).setAction(action),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static PendingIntent open(Context c){return PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class).putExtra("widget_open",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static String opacityKey(int id){return "widget_opacity:"+id;}
 static int background(int opacity){switch(opacity){case 0:return R.drawable.widget_bg_0;case 1:return R.drawable.widget_bg_1;case 2:return R.drawable.widget_bg_2;case 3:return R.drawable.widget_bg_3;default:return R.drawable.widget_bg_4;}}
 static void updateAll(Context c){
  AppWidgetManager manager=AppWidgetManager.getInstance(c);int[] ids=ids(c);
  if(ids.length==0){schedule(c,false,true);return;}
  boolean minuteFallback=!wantsSeconds(c);
  boolean nativeWanted=wantsSeconds(c);
  RemoteViews.RemoteCollectionItems collection=null;
  if(Build.VERSION.SDK_INT>=31&&nativeWanted){
   try{collection=WidgetRows.directCollection(c,Integer.MAX_VALUE);}
   catch(RuntimeException ex){Log.w("PriyomLAB4","Direct collection creation failed",ex);}
  }
  for(int id:ids)if(!update(c,manager,id,collection))minuteFallback=true;
  schedule(c,true,minuteFallback);
 }
 static void refreshRows(Context c){updateAll(c);}
 private static boolean update(Context c,AppWidgetManager manager,int id,RemoteViews.RemoteCollectionItems collection){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.lab4_widget);
  boolean local=Store.prefs(c).getBoolean(MainActivity.TABLE_LOCAL_PREF,false),bell=Store.globalEnabled(c);
  v.setInt(R.id.widget_root,"setBackgroundResource",background(Store.prefs(c).getInt(opacityKey(id),4)));
  v.setImageViewResource(R.id.widget_bell,bell?R.drawable.ic_bell_filled:R.drawable.ic_bell_off);
  v.setContentDescription(R.id.widget_bell,Lang.get(c,bell?"global_on":"global_off"));
  v.setContentDescription(R.id.widget_refresh,Lang.get(c,CalendarRefresh.running()?"loading":"refresh"));
  v.setViewVisibility(R.id.widget_refresh_icon,CalendarRefresh.running()?View.INVISIBLE:View.VISIBLE);
  v.setViewVisibility(R.id.widget_progress,CalendarRefresh.running()?View.VISIBLE:View.GONE);
  v.setTextViewText(R.id.widget_station_header,Lang.get(c,"station"));
  v.setTextViewText(R.id.widget_freq_header,"kHz / "+Lang.get(c,"mode"));
  v.setTextViewText(R.id.widget_time_header,local?"LOCAL":"UTC");
  v.setTextViewText(R.id.widget_start_header,Lang.get(c,"countdown"));
  v.setTextViewText(R.id.widget_empty,Lang.get(c,"future_empty"));
  v.setOnClickPendingIntent(R.id.widget_bell,action(c,BELL));v.setOnClickPendingIntent(R.id.widget_refresh,action(c,REFRESH));v.setOnClickPendingIntent(R.id.widget_time_header,action(c,TIME));
  PendingIntent open=open(c);
  for(int target:new int[]{R.id.widget_root,R.id.widget_utc,R.id.widget_local,R.id.widget_station_header,R.id.widget_qth_header,R.id.widget_freq_header,R.id.widget_empty})v.setOnClickPendingIntent(target,open);
  v.setOnClickPendingIntent(R.id.widget_start_header,action(c,LIVE));
  v.setContentDescription(R.id.widget_start_header,Lang.get(c,wantsSeconds(c)?"live_stop":"live_start"));
  v.setEmptyView(R.id.widget_list,R.id.widget_empty);
  Intent route=new Intent(c,WidgetLinkActivity.class).setData(Uri.parse("priyom://widget/link/"+id)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  int flags=PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0);
  v.setPendingIntentTemplate(R.id.widget_list,PendingIntent.getActivity(c,id,route,flags));
  if(Build.VERSION.SDK_INT>=31&&collection!=null){
   try{
    RemoteViews direct=v.clone();direct.setRemoteAdapter(R.id.widget_list,collection);
    int bytes=directSize(direct);
    if(bytes<=MAX_COLLECTION_BYTES){manager.updateAppWidget(id,direct);lastResult="LAB4 native isolated • "+collection.getItemCount()+" rows • "+(bytes/1024)+" KiB";return true;}
    lastResult="Full list: "+(bytes/1024)+" KiB";
   }catch(RuntimeException ex){lastResult=ex.getClass().getSimpleName();Log.w("PriyomLAB4","Full direct adapter failed",ex);}
   // Isolate collection-size failures without silently hiding the experimental limit.
   // The full calendar remains available in the app and minute mode.
   for(int limit:new int[]{48,16}){
    if(collection.getItemCount()<=limit)continue;
    try{
     RemoteViews.RemoteCollectionItems small=WidgetRows.directCollection(c,limit);
     RemoteViews direct=v.clone();direct.setRemoteAdapter(R.id.widget_list,small);
     direct.setTextViewText(R.id.widget_start_header,Lang.get(c,"countdown")+" *");
     int bytes=directSize(direct);
     if(bytes>MAX_COLLECTION_BYTES)continue;
     manager.updateAppWidget(id,direct);
     lastResult="LAB4 native isolated • "+small.getItemCount()+"/"+collection.getItemCount()+" rows • "+(bytes/1024)+" KiB";
     return true;
    }catch(RuntimeException ex){lastResult=ex.getClass().getSimpleName();Log.w("PriyomLAB4","Small direct adapter failed",ex);}
   }
  }
  Intent adapter=new Intent(c,WidgetRows.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).setData(Uri.parse("priyom://widget/rows/"+id));
  if(wantsSeconds(c)){v.setTextViewText(R.id.widget_start_header,Lang.get(c,"countdown")+" !");lastResult="Minute fallback • "+(lastResult.isEmpty()?"Direct adapter unavailable":lastResult);}else lastResult="Minute mode";
  v.setRemoteAdapter(R.id.widget_list,adapter);manager.updateAppWidget(id,v);
  manager.notifyAppWidgetViewDataChanged(id,R.id.widget_list);return false;
 }
 private static void schedule(Context c,boolean enabled,boolean minuteMode){
  AlarmManager alarms=c.getSystemService(AlarmManager.class);if(alarms==null)return;PendingIntent pi=action(c,TRANSITION);alarms.cancel(pi);if(!enabled)return;
  Instant now=Instant.now(),next=Instant.MAX;
  for(Store.Event e:Store.events(c)){
   Instant transition=ScheduleWindow.nextTransition(e.time,ScheduleWindow.displayEnd(e.time),now,false);
   if(transition.isBefore(next))next=transition;
   if(ScheduleWindow.upcoming(e.time,ScheduleWindow.displayEnd(e.time),now)){
    if(minuteMode){Instant boundary=ScheduleWindow.nextMinuteCountdown(e.time,now);if(boundary.isBefore(next))next=boundary;}
    else if(e.time.isAfter(now)){
     // Chronometer switches between H:MM:SS and MM:SS; update the leading-zero format at those boundaries.
     for(long seconds:new long[]{3599,35999}){Instant boundary=e.time.minusSeconds(seconds);if(boundary.isAfter(now)&&boundary.isBefore(next))next=boundary;}
    }
   }
  }
  if(next.equals(Instant.MAX))return;
  long at=Math.max(System.currentTimeMillis()+250,next.toEpochMilli());
  try{if(Store.allowed(c))alarms.setExact(AlarmManager.RTC,at,pi);else alarms.set(AlarmManager.RTC,at,pi);}catch(SecurityException ex){alarms.set(AlarmManager.RTC,at,pi);}
 }
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){updateAll(c);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle options){updateAll(c);}
 @Override public void onDeleted(Context c,int[] ids){android.content.SharedPreferences.Editor edit=Store.prefs(c).edit();for(int id:ids)edit.remove(opacityKey(id));edit.apply();updateAll(c);}
 @Override public void onDisabled(Context c){schedule(c,false,true);}
 @Override public void onReceive(Context c,Intent intent){
  String a=intent.getAction();
  if(LIVE.equals(a)){
   if(Build.VERSION.SDK_INT<31){android.widget.Toast.makeText(c,Lang.get(c,"live_failed"),android.widget.Toast.LENGTH_SHORT).show();return;}
   boolean next=!wantsSeconds(c);Store.prefs(c).edit().putBoolean(MODE_PREF,next).apply();
   updateAll(c);android.widget.Toast.makeText(c,lastResult,android.widget.Toast.LENGTH_LONG).show();
  }
  else if(BELL.equals(a)){Store.setGlobalEnabled(c,!Store.globalEnabled(c));updateAll(c);}
  else if(TIME.equals(a)){android.content.SharedPreferences p=Store.prefs(c);p.edit().putBoolean(MainActivity.TABLE_LOCAL_PREF,!p.getBoolean(MainActivity.TABLE_LOCAL_PREF,false)).apply();updateAll(c);}
  else if(REFRESH.equals(a)){
   JobScheduler jobs=c.getSystemService(JobScheduler.class);
   if(jobs!=null&&!CalendarRefresh.running()&&jobs.getPendingJob(JOB)==null){
    JobInfo.Builder job=new JobInfo.Builder(JOB,new ComponentName(c,WidgetRefreshJob.class));
    if(Build.VERSION.SDK_INT>=31)job.setExpedited(true);else job.setOverrideDeadline(0);
    if(jobs.schedule(job.build())!=JobScheduler.RESULT_SUCCESS){JobInfo fallback=new JobInfo.Builder(JOB,new ComponentName(c,WidgetRefreshJob.class)).setOverrideDeadline(0).build();jobs.schedule(fallback);}
   }
  }else if(TRANSITION.equals(a))refreshRows(c);
  else if(Intent.ACTION_TIME_CHANGED.equals(a)||Intent.ACTION_TIMEZONE_CHANGED.equals(a))updateAll(c);
  else super.onReceive(c,intent);
 }
}
