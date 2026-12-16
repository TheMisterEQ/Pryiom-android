package pl.priyom;
import android.content.*;
import android.os.SystemClock;
import android.view.View;
import android.widget.*;
import java.time.*;
import java.util.*;
/** One immutable list per launcher adapter. Native chronometers need no per-second Binder traffic. */
public class WidgetRows extends RemoteViewsService {
 @Override public RemoteViewsFactory onGetViewFactory(Intent intent){return new Rows(getApplicationContext());}
 static final class Item{
  final Store.Event event;final String qth;final boolean reminder;
  Item(Store.Event e,String q,boolean r){event=e;qth=q;reminder=r;}
 }
 static final class Rows implements RemoteViewsFactory{
  final Context c;static final class Snapshot{final List<Item> items;final TableTime time;final long elapsedOffset;Snapshot(List<Item> items,TableTime time){this.items=items;this.time=time;this.elapsedOffset=SystemClock.elapsedRealtime()-System.currentTimeMillis();}}
  volatile Snapshot snapshot=new Snapshot(Collections.emptyList(),TableTime.UTC);
  Rows(Context context){c=context;}
  public void onCreate(){}
  public void onDataSetChanged(){
   Instant now=Instant.now();TableTime display=new TableTime(Store.prefs(c).getBoolean(MainActivity.TABLE_LOCAL_PREF,false),ZoneId.systemDefault());WidgetFilters filters=WidgetFilters.load(c);
   Map<String,String> countries=StationInfo.verified();countries.putAll(StationInfo.cached(c));List<Item> result=new ArrayList<>();
   for(Store.Event e:Store.events(c)){
    if(!ScheduleWindow.upcoming(e.time,ScheduleWindow.displayEnd(e.time),now))continue;
    String q=countries.getOrDefault(e.station,"");boolean reminder=WidgetFilters.hasReminder(c,e);
    if(filters.matches(e,q,reminder,display))result.add(new Item(e,q,reminder));
   }
   snapshot=new Snapshot(Collections.unmodifiableList(result),display);
  }
  public void onDestroy(){snapshot=new Snapshot(Collections.emptyList(),TableTime.UTC);}
  public int getCount(){return snapshot.items.size();}
  public RemoteViews getViewAt(int pos){
   Snapshot data=snapshot;List<Item> items=data.items;if(pos<0||pos>=items.size())return null;Item item=items.get(pos);Store.Event e=item.event;
   Instant now=Instant.now();boolean active=ScheduleWindow.highlighted(e.time,now);RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.priyom_widget_row);
   v.setInt(R.id.widget_row_card,"setBackgroundResource",active?R.drawable.widget_row_green:item.reminder?R.drawable.widget_row_reminder:pos%2==1?R.drawable.widget_row_panel:R.drawable.widget_row_alt);
   v.setTextViewText(R.id.widget_station,e.station);v.setTextViewText(R.id.widget_flag,StationInfo.flag(item.qth));
   v.setTextViewText(R.id.widget_country,item.qth.isEmpty()?Lang.get(c,"unknown"):Lang.country(item.qth,Lang.locale(c)));
   v.setTextViewText(R.id.widget_freq,e.khz==0?Lang.get(c,"scan"):Store.frequency(e).replace(" kHz",""));v.setTextViewText(R.id.widget_mode,e.mode);
   TableTime display=data.time;v.setTextViewText(R.id.widget_event_time,display.time(e.time,false));v.setTextViewText(R.id.widget_event_date,display.date(e.time,false,false));
   long seconds=ScheduleWindow.secondsUntil(e.time,now);
   v.setTextViewText(R.id.widget_started,Lang.get(c,"on_air_now"));

   // Recycled launcher rows can retain a detached/stopped Chronometer. Always
   // replace the timer child instead of rebinding the previous Chronometer.
   // Native host ticks remain local; no per-second full collection refresh.
   v.removeAllViews(R.id.widget_timer_host);
   v.setViewVisibility(R.id.widget_timer_host,seconds==0?View.GONE:View.VISIBLE);
   v.setViewVisibility(R.id.widget_started,seconds==0?View.VISIBLE:View.GONE);
   if(seconds>0){
    long base=e.time.toEpochMilli()+data.elapsedOffset;
    String fmt=seconds<3600?"00:%s":seconds<36000?"0%s":"%s";
    RemoteViews timer=new RemoteViews(c.getPackageName(),R.layout.priyom_widget_timer);
    timer.setChronometerCountDown(R.id.widget_timer,true);
    timer.setChronometer(R.id.widget_timer,base,fmt,true);
    timer.setTextColor(R.id.widget_timer,item.reminder?MainActivity.CYAN:MainActivity.MUTED);
    v.addView(R.id.widget_timer_host,timer);
   }
   Intent app=new Intent().putExtra("widget_url","");
   for(int id:new int[]{R.id.widget_row_root,R.id.widget_row_card,R.id.widget_qth,R.id.widget_flag,R.id.widget_country,R.id.widget_timer_host,R.id.widget_started,R.id.widget_timer_cell})v.setOnClickFillInIntent(id,app);
   link(v,R.id.widget_station,StationInfo.stationUrl(e.station,false));
   String web=StationInfo.webSdr(e);for(int id:new int[]{R.id.widget_freq_cell,R.id.widget_freq,R.id.widget_mode})link(v,id,web);
   String schedule=StationInfo.stationUrl(e.station,true);for(int id:new int[]{R.id.widget_time_cell,R.id.widget_event_time,R.id.widget_event_date})link(v,id,schedule);
   return v;
  }
  void link(RemoteViews v,int id,String url){v.setOnClickFillInIntent(id,new Intent().putExtra("widget_url",url==null?"":url));}
  public RemoteViews getLoadingView(){return null;}
  public int getViewTypeCount(){return 1;}
  public long getItemId(int pos){List<Item> r=snapshot.items;if(pos<0||pos>=r.size())return pos;String k=r.get(pos).event.key();long h=0xcbf29ce484222325L;for(int i=0;i<k.length();i++){h^=k.charAt(i);h*=0x100000001b3L;}return h;}
  public boolean hasStableIds(){return true;}
 }
}
