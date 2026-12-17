package pl.priyom;
import android.content.*;
import android.view.View;
import android.widget.*;
import java.time.*;
import java.util.*;
/** One immutable list per launcher adapter. LAB10 uses host TextClock for the ten nearest future rows. */
public class WidgetRows extends RemoteViewsService {
 @Override public RemoteViewsFactory onGetViewFactory(Intent intent){return new Rows(getApplicationContext());}
 static final class Item{
  final Store.Event event;final String qth;final boolean reminder,live;
  Item(Store.Event e,String q,boolean r,boolean l){event=e;qth=q;reminder=r;live=l;}
 }
 static final class Rows implements RemoteViewsFactory{
  final Context c;static final class Snapshot{final List<Item> items;final TableTime time;final Instant now;Snapshot(List<Item> items,TableTime time,Instant now){this.items=items;this.time=time;this.now=now;}}
  volatile Snapshot snapshot=new Snapshot(Collections.emptyList(),TableTime.UTC,Instant.now());
  Rows(Context context){c=context;}
  public void onCreate(){}
  public void onDataSetChanged(){
   Instant now=Instant.now();TableTime display=new TableTime(Store.prefs(c).getBoolean(MainActivity.TABLE_LOCAL_PREF,false),ZoneId.systemDefault());WidgetFilters filters=WidgetFilters.load(c);
   Map<String,String> countries=StationInfo.verified();countries.putAll(StationInfo.cached(c));List<Item> result=new ArrayList<>();
   int liveCount=0;
   for(Store.Event e:Store.events(c)){
    if(!ScheduleWindow.upcoming(e.time,ScheduleWindow.displayEnd(e.time),now))continue;
    String q=countries.getOrDefault(e.station,"");boolean reminder=WidgetFilters.hasReminder(c,e);
    if(filters.matches(e,q,reminder,display)){
     boolean live=e.time.isAfter(now)&&liveCount<ReverseClock.LIMIT;
     if(live)liveCount++;
     result.add(new Item(e,q,reminder,live));
    }
   }
   snapshot=new Snapshot(Collections.unmodifiableList(result),display,now);
  }
  public void onDestroy(){snapshot=new Snapshot(Collections.emptyList(),TableTime.UTC,Instant.now());}
  public int getCount(){return snapshot.items.size();}
  public RemoteViews getViewAt(int pos){
   Snapshot data=snapshot;List<Item> items=data.items;if(pos<0||pos>=items.size())return null;Item item=items.get(pos);Store.Event e=item.event;
   Instant now=data.now;boolean active=ScheduleWindow.highlighted(e.time,now);RemoteViews v=new RemoteViews(c.getPackageName(),item.live?R.layout.lab10_widget_row:R.layout.priyom_widget_row);
   v.setInt(R.id.widget_row_card,"setBackgroundResource",active?R.drawable.widget_row_green:item.reminder?R.drawable.widget_row_reminder:pos%2==1?R.drawable.widget_row_panel:R.drawable.widget_row_alt);
   v.setTextViewText(R.id.widget_station,e.station);v.setTextViewText(R.id.widget_flag,StationInfo.flag(item.qth));
   v.setTextViewText(R.id.widget_country,item.qth.isEmpty()?Lang.get(c,"unknown"):Lang.country(item.qth,Lang.locale(c)));
   v.setTextViewText(R.id.widget_freq,e.khz==0?Lang.get(c,"scan"):Store.frequency(e).replace(" kHz",""));v.setTextViewText(R.id.widget_mode,e.mode);
   TableTime display=data.time;v.setTextViewText(R.id.widget_event_time,display.time(e.time,false));v.setTextViewText(R.id.widget_event_date,display.date(e.time,false,false));
   long seconds=ScheduleWindow.secondsUntil(e.time,now);
   v.setTextViewText(R.id.widget_started,Lang.get(c,"on_air_now"));

   v.setViewVisibility(R.id.widget_timer_host,seconds==0?View.GONE:View.VISIBLE);
   v.setViewVisibility(R.id.widget_started,seconds==0?View.VISIBLE:View.GONE);
   if(item.live){
    ReverseClock clock=new ReverseClock(e.time);
    v.setString(R.id.widget_timer_host,"setTimeZone",clock.zone);
    v.setCharSequence(R.id.widget_timer_host,"setFormat12Hour",clock.format);
    v.setCharSequence(R.id.widget_timer_host,"setFormat24Hour",clock.format);
   }else v.setTextViewText(R.id.widget_timer_host,ScheduleWindow.minuteCountdown(e.time,now));
   v.setTextColor(R.id.widget_timer_host,item.reminder?MainActivity.CYAN:MainActivity.MUTED);
   Intent app=new Intent().putExtra("widget_url","");
   for(int id:new int[]{R.id.widget_row_root,R.id.widget_row_card,R.id.widget_qth,R.id.widget_flag,R.id.widget_country,R.id.widget_timer_host,R.id.widget_started,R.id.widget_timer_cell})v.setOnClickFillInIntent(id,app);
   link(v,R.id.widget_station,StationInfo.stationUrl(e.station,false));
   String web=StationInfo.webSdr(e);for(int id:new int[]{R.id.widget_freq_cell,R.id.widget_freq,R.id.widget_mode})link(v,id,web);
   String schedule=StationInfo.stationUrl(e.station,true);for(int id:new int[]{R.id.widget_time_cell,R.id.widget_event_time,R.id.widget_event_date})link(v,id,schedule);
   return v;
  }
  void link(RemoteViews v,int id,String url){v.setOnClickFillInIntent(id,new Intent().putExtra("widget_url",url==null?"":url));}
  public RemoteViews getLoadingView(){return null;}
  public int getViewTypeCount(){return 2;}
  public long getItemId(int pos){List<Item> r=snapshot.items;if(pos<0||pos>=r.size())return pos;String k=r.get(pos).event.key();long h=0xcbf29ce484222325L;for(int i=0;i<k.length();i++){h^=k.charAt(i);h*=0x100000001b3L;}return h;}
  public boolean hasStableIds(){return true;}
 }
}

