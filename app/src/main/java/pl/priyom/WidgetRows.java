package pl.priyom;
import android.content.*;
import android.app.PendingIntent;
import android.net.Uri;
import android.view.View;
import android.os.SystemClock;
import android.widget.*;
import java.time.*;
import java.util.*;
/** LAB4: isolated native row identities and explicit Chronometer reset. */
public class WidgetRows extends RemoteViewsService {
 // Distinct layout IDs keep unrelated rows out of the same recycler pool.
 static final int NATIVE_TYPES=256;
 private static final int[] NATIVE_LAYOUTS={R.layout.lab_native_row_0,R.layout.lab_native_row_1,R.layout.lab_native_row_2,R.layout.lab_native_row_3,R.layout.lab_native_row_4,R.layout.lab_native_row_5,R.layout.lab_native_row_6,R.layout.lab_native_row_7,R.layout.lab_native_row_8,R.layout.lab_native_row_9,R.layout.lab_native_row_10,R.layout.lab_native_row_11,R.layout.lab_native_row_12,R.layout.lab_native_row_13,R.layout.lab_native_row_14,R.layout.lab_native_row_15,R.layout.lab_native_row_16,R.layout.lab_native_row_17,R.layout.lab_native_row_18,R.layout.lab_native_row_19,R.layout.lab_native_row_20,R.layout.lab_native_row_21,R.layout.lab_native_row_22,R.layout.lab_native_row_23,R.layout.lab_native_row_24,R.layout.lab_native_row_25,R.layout.lab_native_row_26,R.layout.lab_native_row_27,R.layout.lab_native_row_28,R.layout.lab_native_row_29,R.layout.lab_native_row_30,R.layout.lab_native_row_31,R.layout.lab_native_row_32,R.layout.lab_native_row_33,R.layout.lab_native_row_34,R.layout.lab_native_row_35,R.layout.lab_native_row_36,R.layout.lab_native_row_37,R.layout.lab_native_row_38,R.layout.lab_native_row_39,R.layout.lab_native_row_40,R.layout.lab_native_row_41,R.layout.lab_native_row_42,R.layout.lab_native_row_43,R.layout.lab_native_row_44,R.layout.lab_native_row_45,R.layout.lab_native_row_46,R.layout.lab_native_row_47,R.layout.lab_native_row_48,R.layout.lab_native_row_49,R.layout.lab_native_row_50,R.layout.lab_native_row_51,R.layout.lab_native_row_52,R.layout.lab_native_row_53,R.layout.lab_native_row_54,R.layout.lab_native_row_55,R.layout.lab_native_row_56,R.layout.lab_native_row_57,R.layout.lab_native_row_58,R.layout.lab_native_row_59,R.layout.lab_native_row_60,R.layout.lab_native_row_61,R.layout.lab_native_row_62,R.layout.lab_native_row_63,R.layout.lab_native_row_64,R.layout.lab_native_row_65,R.layout.lab_native_row_66,R.layout.lab_native_row_67,R.layout.lab_native_row_68,R.layout.lab_native_row_69,R.layout.lab_native_row_70,R.layout.lab_native_row_71,R.layout.lab_native_row_72,R.layout.lab_native_row_73,R.layout.lab_native_row_74,R.layout.lab_native_row_75,R.layout.lab_native_row_76,R.layout.lab_native_row_77,R.layout.lab_native_row_78,R.layout.lab_native_row_79,R.layout.lab_native_row_80,R.layout.lab_native_row_81,R.layout.lab_native_row_82,R.layout.lab_native_row_83,R.layout.lab_native_row_84,R.layout.lab_native_row_85,R.layout.lab_native_row_86,R.layout.lab_native_row_87,R.layout.lab_native_row_88,R.layout.lab_native_row_89,R.layout.lab_native_row_90,R.layout.lab_native_row_91,R.layout.lab_native_row_92,R.layout.lab_native_row_93,R.layout.lab_native_row_94,R.layout.lab_native_row_95,R.layout.lab_native_row_96,R.layout.lab_native_row_97,R.layout.lab_native_row_98,R.layout.lab_native_row_99,R.layout.lab_native_row_100,R.layout.lab_native_row_101,R.layout.lab_native_row_102,R.layout.lab_native_row_103,R.layout.lab_native_row_104,R.layout.lab_native_row_105,R.layout.lab_native_row_106,R.layout.lab_native_row_107,R.layout.lab_native_row_108,R.layout.lab_native_row_109,R.layout.lab_native_row_110,R.layout.lab_native_row_111,R.layout.lab_native_row_112,R.layout.lab_native_row_113,R.layout.lab_native_row_114,R.layout.lab_native_row_115,R.layout.lab_native_row_116,R.layout.lab_native_row_117,R.layout.lab_native_row_118,R.layout.lab_native_row_119,R.layout.lab_native_row_120,R.layout.lab_native_row_121,R.layout.lab_native_row_122,R.layout.lab_native_row_123,R.layout.lab_native_row_124,R.layout.lab_native_row_125,R.layout.lab_native_row_126,R.layout.lab_native_row_127,R.layout.lab_native_row_128,R.layout.lab_native_row_129,R.layout.lab_native_row_130,R.layout.lab_native_row_131,R.layout.lab_native_row_132,R.layout.lab_native_row_133,R.layout.lab_native_row_134,R.layout.lab_native_row_135,R.layout.lab_native_row_136,R.layout.lab_native_row_137,R.layout.lab_native_row_138,R.layout.lab_native_row_139,R.layout.lab_native_row_140,R.layout.lab_native_row_141,R.layout.lab_native_row_142,R.layout.lab_native_row_143,R.layout.lab_native_row_144,R.layout.lab_native_row_145,R.layout.lab_native_row_146,R.layout.lab_native_row_147,R.layout.lab_native_row_148,R.layout.lab_native_row_149,R.layout.lab_native_row_150,R.layout.lab_native_row_151,R.layout.lab_native_row_152,R.layout.lab_native_row_153,R.layout.lab_native_row_154,R.layout.lab_native_row_155,R.layout.lab_native_row_156,R.layout.lab_native_row_157,R.layout.lab_native_row_158,R.layout.lab_native_row_159,R.layout.lab_native_row_160,R.layout.lab_native_row_161,R.layout.lab_native_row_162,R.layout.lab_native_row_163,R.layout.lab_native_row_164,R.layout.lab_native_row_165,R.layout.lab_native_row_166,R.layout.lab_native_row_167,R.layout.lab_native_row_168,R.layout.lab_native_row_169,R.layout.lab_native_row_170,R.layout.lab_native_row_171,R.layout.lab_native_row_172,R.layout.lab_native_row_173,R.layout.lab_native_row_174,R.layout.lab_native_row_175,R.layout.lab_native_row_176,R.layout.lab_native_row_177,R.layout.lab_native_row_178,R.layout.lab_native_row_179,R.layout.lab_native_row_180,R.layout.lab_native_row_181,R.layout.lab_native_row_182,R.layout.lab_native_row_183,R.layout.lab_native_row_184,R.layout.lab_native_row_185,R.layout.lab_native_row_186,R.layout.lab_native_row_187,R.layout.lab_native_row_188,R.layout.lab_native_row_189,R.layout.lab_native_row_190,R.layout.lab_native_row_191,R.layout.lab_native_row_192,R.layout.lab_native_row_193,R.layout.lab_native_row_194,R.layout.lab_native_row_195,R.layout.lab_native_row_196,R.layout.lab_native_row_197,R.layout.lab_native_row_198,R.layout.lab_native_row_199,R.layout.lab_native_row_200,R.layout.lab_native_row_201,R.layout.lab_native_row_202,R.layout.lab_native_row_203,R.layout.lab_native_row_204,R.layout.lab_native_row_205,R.layout.lab_native_row_206,R.layout.lab_native_row_207,R.layout.lab_native_row_208,R.layout.lab_native_row_209,R.layout.lab_native_row_210,R.layout.lab_native_row_211,R.layout.lab_native_row_212,R.layout.lab_native_row_213,R.layout.lab_native_row_214,R.layout.lab_native_row_215,R.layout.lab_native_row_216,R.layout.lab_native_row_217,R.layout.lab_native_row_218,R.layout.lab_native_row_219,R.layout.lab_native_row_220,R.layout.lab_native_row_221,R.layout.lab_native_row_222,R.layout.lab_native_row_223,R.layout.lab_native_row_224,R.layout.lab_native_row_225,R.layout.lab_native_row_226,R.layout.lab_native_row_227,R.layout.lab_native_row_228,R.layout.lab_native_row_229,R.layout.lab_native_row_230,R.layout.lab_native_row_231,R.layout.lab_native_row_232,R.layout.lab_native_row_233,R.layout.lab_native_row_234,R.layout.lab_native_row_235,R.layout.lab_native_row_236,R.layout.lab_native_row_237,R.layout.lab_native_row_238,R.layout.lab_native_row_239,R.layout.lab_native_row_240,R.layout.lab_native_row_241,R.layout.lab_native_row_242,R.layout.lab_native_row_243,R.layout.lab_native_row_244,R.layout.lab_native_row_245,R.layout.lab_native_row_246,R.layout.lab_native_row_247,R.layout.lab_native_row_248,R.layout.lab_native_row_249,R.layout.lab_native_row_250,R.layout.lab_native_row_251,R.layout.lab_native_row_252,R.layout.lab_native_row_253,R.layout.lab_native_row_254,R.layout.lab_native_row_255};
 @android.annotation.TargetApi(31)
 static RemoteViews isolatedRow(Context c,int position,int rootId){
  return new RemoteViews(c.getPackageName(),NATIVE_LAYOUTS[position%NATIVE_TYPES],rootId);
 }
 @Override public RemoteViewsFactory onGetViewFactory(Intent intent){return new Rows(getApplicationContext(),false);}
 @android.annotation.TargetApi(31)
 static RemoteViews.RemoteCollectionItems directCollection(Context c,int limit){
  Rows rows=new Rows(c,true);rows.onDataSetChanged();
  RemoteViews.RemoteCollectionItems.Builder builder=new RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(NATIVE_TYPES);
  for(int i=0;i<Math.min(rows.getCount(),limit);i++)builder.addItem(rows.getItemId(i),rows.getViewAt(i));
  return builder.build();
 }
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
  static final class Snapshot{final List<Item> items;final Instant now;final long elapsedOffset;final int[] roots;Snapshot(List<Item> items,Instant now,long offset){this.items=items;this.now=now;this.elapsedOffset=offset;roots=new int[items.size()];for(int i=0;i<roots.length;i++)roots[i]=View.generateViewId();}}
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
   snapshot=new Snapshot(Collections.unmodifiableList(result),now,offset);
  }
  public synchronized void onDestroy(){snapshot=new Snapshot(Collections.emptyList(),Instant.now(),0);}
  public int getCount(){return snapshot.items.size();}
  public RemoteViews getViewAt(int pos){
   Snapshot data=snapshot;List<Item> items=data.items;if(pos<0||pos>=items.size())return null;Item item=items.get(pos);Store.Event e=item.event;
   Instant now=data.now;boolean active=ScheduleWindow.highlighted(e.time,now);int root=nativeTimers&&!staticRows?data.roots[pos]:R.id.widget_row_root;
   RemoteViews v=staticRows?new RemoteViews(c.getPackageName(),R.layout.priyom_widget_row_native):nativeTimers?isolatedRow(c,pos,root):new RemoteViews(c.getPackageName(),R.layout.priyom_widget_row);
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
