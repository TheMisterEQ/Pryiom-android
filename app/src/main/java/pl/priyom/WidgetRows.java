package pl.priyom;
import android.content.*;
import android.app.PendingIntent;
import android.net.Uri;
import android.view.View;
import android.os.SystemClock;
import android.widget.*;
import java.time.*;
import java.util.*;
/** LAB8: ordinary minute collection and static compact timers. */
public class WidgetRows extends RemoteViewsService {
 @Override public RemoteViewsFactory onGetViewFactory(Intent intent){return new Rows(getApplicationContext(),false);}
 static final class Item{
  final Store.Event event;final boolean reminder;final String flag,country,freq,time,date,stationUrl,web,schedule;
  Item(Context c,Store.Event e,String q,boolean r,TableTime display){
   event=e;reminder=r;flag=StationInfo.flag(q);country=q.isEmpty()?Lang.get(c,"unknown"):Lang.country(q,Lang.locale(c));
   freq=e.khz==0?Lang.get(c,"scan"):Store.frequency(e).replace(" kHz","");
   time=display.time(e.time,false);date=display.date(e.time,false,false);stationUrl=StationInfo.stationUrl(e.station,false);web=StationInfo.webSdr(e);schedule=StationInfo.stationUrl(e.station,true);
  }
 }
 static final class Rows implements RemoteViewsFactory{
  final Context c;final boolean nativeTimers,staticRows;
  static final class Snapshot{final List<Item> items;final Instant now;final long elapsedOffset;Snapshot(List<Item> items,Instant now,long offset){this.items=items;this.now=now;this.elapsedOffset=offset;}}
  volatile Snapshot snapshot=new Snapshot(Collections.emptyList(),Instant.now(),0);
  Rows(Context context,boolean nativeTimers){this(context,nativeTimers,false);}
  Rows(Context context,boolean nativeTimers,boolean staticRows){c=context;this.nativeTimers=nativeTimers;this.staticRows=staticRows;}
  public void onCreate(){}
  public synchronized void onDataSetChanged(){
   long wall=System.currentTimeMillis();long offset=SystemClock.elapsedRealtime()-wall;
   Instant now=Instant.ofEpochMilli(wall);
   TableTime display=new TableTime(Store.prefs(c).getBoolean(MainActivity.TABLE_LOCAL_PREF,false),ZoneId.systemDefault());WidgetFilters filters=WidgetFilters.load(c);
   Map<String,String> countries=StationInfo.verified();countries.putAll(StationInfo.cached(c));List<Item> result=new ArrayList<>();
   for(Store.Event e:Store.events(c)){
    Instant end=ScheduleWindow.displayEnd(e.time);
    if(!ScheduleWindow.upcoming(e.time,end,now))continue;
    String q=countries.getOrDefault(e.station,"");boolean reminder=WidgetFilters.hasReminder(c,e);
    if(filters.matches(e,q,reminder,display))result.add(new Item(c,e,q,reminder,display));
   }
   if(staticRows)result.sort(Comparator.comparing(item->item.event.time));
   snapshot=new Snapshot(Collections.unmodifiableList(result),now,offset);
  }
  public synchronized void onDestroy(){snapshot=new Snapshot(Collections.emptyList(),Instant.now(),0);}
  public int getCount(){return snapshot.items.size();}
  public RemoteViews getViewAt(int pos){
   Snapshot data=snapshot;List<Item> items=data.items;if(pos<0||pos>=items.size())return null;Item item=items.get(pos);Store.Event e=item.event;
   Instant now=data.now;boolean active=ScheduleWindow.highlighted(e.time,now);int root=R.id.widget_row_root;
   RemoteViews v=new RemoteViews(c.getPackageName(),nativeTimers?R.layout.priyom_widget_row_native:R.layout.priyom_widget_row);
   v.setInt(R.id.widget_row_card,"setBackgroundResource",active?R.drawable.widget_row_green:item.reminder?R.drawable.widget_row_reminder:pos%2==1?R.drawable.widget_row_panel:R.drawable.widget_row_alt);
   v.setTextViewText(R.id.widget_station,e.station);v.setTextViewText(R.id.widget_flag,item.flag);
   v.setTextViewText(R.id.widget_country,item.country);
   v.setTextViewText(R.id.widget_freq,item.freq);v.setTextViewText(R.id.widget_mode,e.mode);
   v.setTextViewText(R.id.widget_event_time,item.time);v.setTextViewText(R.id.widget_event_date,item.date);
   long seconds=ScheduleWindow.secondsUntil(e.time,now);
   v.setTextViewText(R.id.widget_started,Lang.get(c,"on_air_now"));

   v.setViewVisibility(R.id.widget_started,seconds==0?View.VISIBLE:View.GONE);
   if(nativeTimers){
    int timer=R.id.widget_timer_host;
    // setFormat alone does not redraw; setBase must follow it.
    v.setBoolean(timer,"setStarted",false);
    v.setViewVisibility(timer,View.GONE);
    v.setString(timer,"setFormat",ScheduleWindow.nativeTimerFormat(seconds));
    v.setChronometerCountDown(timer,true);
    v.setLong(timer,"setBase",e.time.toEpochMilli()+data.elapsedOffset+999);
    v.setViewVisibility(timer,seconds==0?View.GONE:View.VISIBLE);
    v.setBoolean(timer,"setStarted",seconds>0);
   }else{
    v.setViewVisibility(R.id.widget_timer_host,seconds==0?View.GONE:View.VISIBLE);
    v.setTextViewText(R.id.widget_timer_host,ScheduleWindow.minuteCountdown(e.time,now));
   }
   v.setTextColor(R.id.widget_timer_host,item.reminder?MainActivity.CYAN:MainActivity.MUTED);
   Intent app=new Intent().putExtra("widget_url","");
   // A parent handles taps on its non-clickable text children. Avoid repeating
   // identical parcelled intents on every label (especially long URLs).
   for(int id:new int[]{root,R.id.widget_qth,R.id.widget_timer_cell}){if(staticRows)v.setOnClickPendingIntent(id,PriyomWidget.open(c));else v.setOnClickFillInIntent(id,app);}
   link(v,R.id.widget_station,item.stationUrl);
   link(v,R.id.widget_freq_cell,item.web);
   link(v,R.id.widget_time_cell,item.schedule);
   return v;
  }
  RemoteViews compactTimer(int pos){
   Snapshot data=snapshot;Item item=data.items.get(pos);Store.Event e=item.event;
   long seconds=ScheduleWindow.secondsUntil(e.time,data.now);
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.lab8_timer);
   v.setTextViewText(R.id.lab8_station,e.station+" · "+item.freq);
   v.setInt(R.id.lab8_timer_root,"setBackgroundResource",seconds==0?R.drawable.widget_row_green:item.reminder?R.drawable.widget_row_reminder:R.drawable.widget_row_alt);
   int timer=R.id.lab8_timer;
   v.setBoolean(timer,"setStarted",false);
   v.setViewVisibility(timer,View.GONE);
   v.setString(timer,"setFormat",ScheduleWindow.nativeTimerFormat(seconds));
   v.setChronometerCountDown(timer,true);
   v.setLong(timer,"setBase",e.time.toEpochMilli()+data.elapsedOffset+999);
   v.setTextColor(timer,item.reminder?MainActivity.CYAN:MainActivity.MUTED);
   v.setViewVisibility(timer,seconds==0?View.GONE:View.VISIBLE);
   v.setBoolean(timer,"setStarted",seconds>0);
   v.setTextViewText(R.id.lab8_onair,Lang.get(c,"on_air_now").replace('\n',' '));
   v.setViewVisibility(R.id.lab8_onair,seconds==0?View.VISIBLE:View.GONE);
   v.setOnClickPendingIntent(R.id.lab8_timer_root,PriyomWidget.open(c));
   link(v,R.id.lab8_station,item.stationUrl);
   return v;
  }
  void link(RemoteViews v,int id,String url){
   if(staticRows){
    if(url==null||url.isEmpty()){v.setOnClickPendingIntent(id,PriyomWidget.open(c));return;}
    Intent route=new Intent(c,WidgetLinkActivity.class).setData(Uri.parse("priyom://static/link/"+Uri.encode(url))).putExtra("widget_url",url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    v.setOnClickPendingIntent(id,PendingIntent.getActivity(c,0,route,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
   }else v.setOnClickFillInIntent(id,new Intent().putExtra("widget_url",url==null?"":url));
  }
  public RemoteViews getLoadingView(){return null;}
  public int getViewTypeCount(){return 1;}
  public long getItemId(int pos){List<Item> r=snapshot.items;if(pos<0||pos>=r.size())return pos;String k=r.get(pos).event.key();long h=0xcbf29ce484222325L;for(int i=0;i<k.length();i++){h^=k.charAt(i);h*=0x100000001b3L;}return h;}
  public boolean hasStableIds(){return true;}
 }
}
