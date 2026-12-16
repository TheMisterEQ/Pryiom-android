package pl.priyom;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import android.view.*;
import android.text.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Insets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.io.*;
import java.net.*;
import java.util.regex.*;

public class MainActivity extends Activity {
 TextView clock,localClock,status,updated;
 TableAction masterBell;
 LinearLayout shell; SmoothPager pager; View tabIndicator;
 final TextView[] tabButtons=new TextView[3];
 final Page[] pages=new Page[3];
 static final int BG=0xff071018,PANEL=0xff101f2a,ALT=0xff0d1a24,ACTIVE=0xff07313a,CYAN=0xff00e0e9,TEXT=0xfff0f5f8,MUTED=0xffb3c5d0,EDGE=0xff486170;
 static final int FUTURE=0,COMPLETED=1,ARCHIVE=2;
 int selectedTab=FUTURE;
 ArchiveStore archiveStore;
 static final int PICK_IMPORT=301,PICK_EXPORT=302,PICK_EXPORT_SELECTED=303;
 long[] pendingExportIds;
 static final java.util.concurrent.atomic.AtomicBoolean backupBusy=new java.util.concurrent.atomic.AtomicBoolean();
 static final java.util.concurrent.atomic.AtomicLong backupRevision=new java.util.concurrent.atomic.AtomicLong();
 long seenBackupRevision=-1;
 final List<Store.Event> archivedEvents=new ArrayList<>();
 List<ArchiveEntry> archiveSnapshot=Collections.emptyList();
 final Map<Store.Event,ArchiveEntry> archiveEntries=new IdentityHashMap<>();
 final Map<String,ArchiveEntry> archivedByEmission=new HashMap<>();
 final Map<String,String> countryLabels=new HashMap<>();
 final java.util.concurrent.ExecutorService archiveSearchWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
 final java.util.concurrent.ExecutorService qualityWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
 java.util.concurrent.Future<?> pendingQuality;
 int qualitySize(){return dp(compact()?28:28);}
 static final int GOOD_COLOR=0xff36d879,WARN_COLOR=0xffffcc42;
 boolean compact(){return getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;}
 int rowHeight(){return dp(TableGeometry.contentHeight(compact()));}
 int actionSize(){return dp(TableGeometry.actionSize(compact()));}
 int actionMargin(){return dp(TableGeometry.ACTION_MARGIN_DP);}
 int actionSlot(){return actionSize()+2*actionMargin();}
 int headerHeight(){return dp(TableGeometry.headerHeight(compact()));}
 int tablePadding(){return dp(TableGeometry.PADDING_DP);}
 int scrollGutter(){return dp(TableGeometry.GUTTER_DP);}
 static final DateTimeFormatter ARCHIVE_DATE=DateTimeFormatter.ofPattern("dd.MM.yyyy",Locale.ROOT).withZone(ZoneOffset.UTC);

 final Handler h=new Handler(Looper.getMainLooper());
 List<Store.Event> events=Collections.emptyList(),completedOrder=Collections.emptyList();
 Map<String,Long> calendarRowIds=new HashMap<>();
 long nextCalendarRowId=1;
 void setCalendar(List<Store.Event> source){
  for(Store.Event e:events){searchIndex.remove(e);displayTimes.remove(e);}
  events=source;
  List<Store.Event> ordered=new ArrayList<>(source);
  ordered.sort(Comparator.comparing((Store.Event e)->e.time).reversed().thenComparing(e->e.id));
  completedOrder=ordered;
  Map<String,Long> ids=new HashMap<>();
  for(Store.Event e:source){
   String key=e.key();Long id=calendarRowIds.get(key);
   ids.put(key,id==null?nextCalendarRowId++:id);
  }
  calendarRowIds=ids;
 }
 final Map<Store.Event,String> searchIndex=new IdentityHashMap<>();
 final Map<Store.Event,String> displayTimes=new IdentityHashMap<>();
 TableTime tableTime=TableTime.UTC;
 static final String TABLE_LOCAL_PREF="table_local_time";
 final Map<String,String> countryAliases=new HashMap<>();
 static final Pattern MARKS=Pattern.compile("\\p{M}+");
 static final Pattern FREQ_RANGE=Pattern.compile("^(\\d+(?:\\.\\d+)?)\\s*-\\s*(\\d+(?:\\.\\d+)?)\\s*(?:khz)?$");
 static final Pattern TIME_RANGE=Pattern.compile("^(\\d{2}:\\d{2})\\s*-\\s*(\\d{2}:\\d{2})$");
 static final DateTimeFormatter CLOCK_FMT=DateTimeFormatter.ofPattern("HH:mm:ss",Locale.ROOT);
 static final DateTimeFormatter UTC_CLOCK_FMT=CLOCK_FMT.withZone(ZoneOffset.UTC);
 ZoneId clockZone=ZoneId.systemDefault();DateTimeFormatter localClockFormat=CLOCK_FMT.withZone(clockZone);
 static final DateTimeFormatter UTC_HHMM=DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT).withZone(ZoneOffset.UTC);
 static final DateTimeFormatter DATE_FMT=DateTimeFormatter.ofPattern("dd.MM",Locale.ROOT).withZone(ZoneOffset.UTC);
 boolean busy=false,active=false,destroyed=false; boolean exactNoticeShown=false;
 Map<String,String> countries=new HashMap<>(); int refreshGeneration=0;
 final ZoneId utc=ZoneOffset.UTC;
 final DateTimeFormatter hhmm=DateTimeFormatter.ofPattern("HH:mm");
 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}

 String t(String key){return Lang.get(this,key);}
 GradientDrawable surface(int fill,int edge,float radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));if(edge!=0)d.setStroke(dp(1),edge);return d;}
 TextView label(String s){TextView v=new TextView(this);v.setText(s);v.setTextColor(TEXT);v.setTextSize(13);v.setPadding(dp(3),dp(4),dp(3),dp(4));v.setIncludeFontPadding(false);return v;}
 void fit(TextView v,int max,int min){v.setSingleLine(true);v.setAutoSizeTextTypeUniformWithConfiguration(min,max,1,TypedValue.COMPLEX_UNIT_SP);}
 TextView control(String s,Runnable action){TextView v=label(s);v.setGravity(Gravity.CENTER);v.setTypeface(null,Typeface.BOLD);v.setPadding(dp(5),dp(3),dp(5),dp(3));v.setBackground(surface(0xdd0a202b,CYAN,7));v.setOnClickListener(w->action.run());return v;}
 LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void col(LinearLayout line,TextView v,float weight){line.addView(v,new LinearLayout.LayoutParams(0,-2,weight));}
 void weight(LinearLayout line,View v,float weight,int height){line.addView(v,new LinearLayout.LayoutParams(0,height,weight));}
 void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException ex){Toast.makeText(this,t("browser"),Toast.LENGTH_SHORT).show();}}
 void icon(TextView v,int id,int color,int size){Drawable d=getDrawable(id).mutate();d.setTint(color);d.setBounds(0,0,dp(size),dp(size));v.setCompoundDrawables(d,null,null,null);}
 public void onCreate(Bundle b){
  super.onCreate(b);
  if(b!=null)pendingExportIds=b.getLongArray("pending_export_ids");
  if(b!=null)selectedTab=Math.max(FUTURE,Math.min(ARCHIVE,b.getInt("selected_tab",FUTURE)));if(getIntent().getBooleanExtra("widget_open",false))selectedTab=FUTURE;
  tableTime=new TableTime(Store.prefs(this).getBoolean(TABLE_LOCAL_PREF,false),ZoneId.systemDefault());
  countries=StationInfo.verified();countries.putAll(StationInfo.cached(this));setCalendar(Store.events(this));
  archiveStore=new ArchiveStore(this);reloadArchive();
  for(int i=0;i<pages.length;i++)pages[i]=new Page(i);
  buildUi();refresh();
 }
 void reloadArchive(){
  try{
   long revision=backupRevision.get();List<ArchiveEntry> loaded=archiveStore.load();
   for(Store.Event e:archivedEvents){searchIndex.remove(e);displayTimes.remove(e);}
   archivedEvents.clear();archiveEntries.clear();archivedByEmission.clear();
   for(ArchiveEntry entry:loaded){archivedEvents.add(entry.event);archiveEntries.put(entry.event,entry);String key=ArchiveMatch.key(entry);if(key!=null)archivedByEmission.putIfAbsent(key,entry);}
   archiveSnapshot=Collections.unmodifiableList(loaded);seenBackupRevision=revision;
   if(pendingQuality!=null)pendingQuality.cancel(true);final List<ArchiveEntry> snapshot=archiveSnapshot;
   pendingQuality=qualityWorker.submit(()->{for(ArchiveEntry entry:snapshot){if(Thread.currentThread().isInterrupted())return;entry.validation();}});
  }catch(RuntimeException ex){Toast.makeText(this,t("archive_error"),Toast.LENGTH_LONG).show();}
 }
 void updateBackupState(){
  if(pages[ARCHIVE]==null)return;
  pages[ARCHIVE].updateBackupButtons();
  if(seenBackupRevision!=backupRevision.get())archiveChanged();
 }
 void archiveChanged(){
  reloadArchive();if(pages[ARCHIVE]!=null){pages[ARCHIVE].render();Page completed=pages[COMPLETED];if(completed.fStatus!=StatusFilter.ALL)completed.render();else completed.redraw();}
 }
 ArchiveEntry savedEmission(Store.Event e){return archivedByEmission.get(ArchiveMatch.key(e));}
 boolean archiveAvailable(){if(!backupBusy.get())return true;Toast.makeText(this,t("backup_working"),Toast.LENGTH_SHORT).show();return false;}
 void clearArchiveDialog(){
  if(!archiveAvailable())return;
  int count=archivedEvents.size();
  new AlertDialog.Builder(this).setTitle(t("archive_clear_title")).setMessage(t("archive_clear_confirm")+"\n\n"+t("saved_count")+": "+count)
   .setNegativeButton(t("cancel"),null).setPositiveButton(t("delete"),(d,w)->{
    if(!archiveAvailable())return;
    try{archiveStore.clearAll();archiveChanged();Toast.makeText(this,t("archive_cleared"),Toast.LENGTH_SHORT).show();}
    catch(RuntimeException ex){Toast.makeText(this,t("archive_error"),Toast.LENGTH_LONG).show();}
   }).show();
 }
 @Override public void onConfigurationChanged(android.content.res.Configuration configuration){
  super.onConfigurationChanged(configuration);if(pager!=null)pager.finishMotion();buildUi();
 }
 @Override public void onBackPressed(){Page page=pages[selectedTab];if(page!=null&&page.selection.active){page.cancelSelection();return;}super.onBackPressed();}
 void pickArchiveFile(boolean export){pickArchiveFile(export,null);}
 void exportSelected(List<ArchiveEntry> entries){
  if(entries.isEmpty()||!archiveAvailable())return;
  long[] ids=new long[entries.size()];for(int i=0;i<ids.length;i++)ids[i]=entries.get(i).id;
  pickArchiveFile(true,ids);
 }
 void pickArchiveFile(boolean export,long[] ids){
  if(backupBusy.get())return;hideKeyboard();pendingExportIds=ids;
  Intent i=new Intent(export?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT);
  i.addCategory(Intent.CATEGORY_OPENABLE);
  i.setType(export?"application/octet-stream":"*/*");
  if(export)i.putExtra(Intent.EXTRA_TITLE,"Priyom-"+(ids==null?"archive":"selected-"+ids.length)+"-"+LocalDate.now(ZoneOffset.UTC)+".priyom");
  try{startActivityForResult(i,ids!=null?PICK_EXPORT_SELECTED:export?PICK_EXPORT:PICK_IMPORT);}
  catch(ActivityNotFoundException ex){pendingExportIds=null;Toast.makeText(this,t("backup_picker_error"),Toast.LENGTH_LONG).show();}
 }
 @Override protected void onSaveInstanceState(Bundle out){out.putInt("selected_tab",selectedTab);if(pendingExportIds!=null)out.putLongArray("pending_export_ids",pendingExportIds);super.onSaveInstanceState(out);}
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=PICK_IMPORT&&request!=PICK_EXPORT&&request!=PICK_EXPORT_SELECTED)return;
  final long[] ids=request==PICK_EXPORT_SELECTED?pendingExportIds:null;pendingExportIds=null;
  if(result!=RESULT_OK||data==null||data.getData()==null)return;
  // Never fall back to a full export if the selected record IDs were lost.
  if(request==PICK_EXPORT_SELECTED&&(ids==null||ids.length==0)){Toast.makeText(this,t("backup_export_error"),Toast.LENGTH_LONG).show();return;}
  if(!backupBusy.compareAndSet(false,true)){Toast.makeText(this,t("backup_working"),Toast.LENGTH_SHORT).show();return;}
  final Uri uri=data.getData();final boolean exporting=request!=PICK_IMPORT;final Context app=getApplicationContext();
  updateBackupState();Toast.makeText(this,t("backup_working"),Toast.LENGTH_SHORT).show();
  new Thread(()->{
   int count=0,skipped=0;boolean ok=false;
   ArchiveStore local=null;
   try{
    local=new ArchiveStore(app);
    if(exporting){
     List<ArchiveEntry> entries=ids==null?local.load():local.loadSelected(ids);
     try(OutputStream out=app.getContentResolver().openOutputStream(uri,"wt")){
      if(out==null)throw new IOException("No output stream");ArchiveBackup.write(out,entries);
     }
     count=entries.size();
    }else{
     List<ArchiveEntry> entries;
     try(InputStream in=app.getContentResolver().openInputStream(uri)){
      if(in==null)throw new IOException("No input stream");entries=ArchiveBackup.read(in);
     }
     count=local.merge(entries);skipped=entries.size()-count;backupRevision.incrementAndGet();
    }
    ok=true;
   }catch(Exception ex){android.util.Log.w("PriyomArchive","Archive backup operation failed",ex);}
   finally{try{if(local!=null)local.close();}finally{backupBusy.set(false);}}
   final int added=count,duplicates=skipped;final boolean success=ok;
   runOnUiThread(()->{
    if(destroyed)return;updateBackupState();
    String message=!success?t(exporting?"backup_export_error":"backup_import_error"):exporting?t("backup_exported")+": "+added:t("backup_imported")+": "+added+" • "+t("backup_skipped")+": "+duplicates;
    Toast.makeText(this,message,Toast.LENGTH_LONG).show();
   });
  },"Priyom-archive-backup").start();
 }
 void switchTab(int next){
  if(next<FUTURE||next>ARCHIVE||pager==null)return;
  hideKeyboard();pager.animateTo(next);
 }
 void hideKeyboard(){
  View focus=getCurrentFocus();
  if(focus!=null){android.view.inputmethod.InputMethodManager ime=getSystemService(android.view.inputmethod.InputMethodManager.class);if(ime!=null)ime.hideSoftInputFromWindow(focus.getWindowToken(),0);focus.clearFocus();}
  if(shell!=null)shell.requestFocus();
 }
 void updateTabs(){
  for(int i=0;i<tabButtons.length;i++){
   TextView button=tabButtons[i];if(button==null)continue;boolean selected=i==selectedTab;
   button.setTextColor(selected?CYAN:MUTED);button.setBackgroundColor(selected?0xff102630:BG);button.setSelected(selected);
  }
 }
 void slideIndicator(float position){
  if(tabIndicator==null)return;
  View parent=(View)tabIndicator.getParent();if(parent==null)return;
  int width=parent.getWidth();int segment=width/3;
  if(segment<=0)return;
  if(tabIndicator.getLayoutParams().width!=segment){tabIndicator.getLayoutParams().width=segment;tabIndicator.requestLayout();}
  tabIndicator.setTranslationX(position*width/3f);
 }
 void updateHeader(){
  if(status==null||pages[selectedTab]==null)return;
  Page page=pages[selectedTab];int total=page.total,matching=page.matchingTotal;
  String title=t(selectedTab==ARCHIVE?"saved_count":selectedTab==COMPLETED?"completed_tab":"upcoming");
  setTextIfChanged(status,title+": "+(total==matching?String.valueOf(total):matching+"/"+total));
  long last=Store.prefs(this).getLong("last_fetch",0);
  setTextIfChanged(updated,t("updated")+": "+(last==0?"—":UTC_HHMM.format(Instant.ofEpochMilli(last))+" UTC"));
 }
 void renderAll(){
  for(Page page:pages)if(page!=null)page.render();
  updateHeader();
 }
 void renderCalendar(){pages[FUTURE].render();pages[COMPLETED].render();updateHeader();}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(intent.getBooleanExtra("widget_open",false))switchTab(FUTURE);}
 void toggleTableTime(){
  boolean local=!tableTime.local;Store.prefs(this).edit().putBoolean(TABLE_LOCAL_PREF,local).apply();setTableTime(new TableTime(local,ZoneId.systemDefault()));PriyomWidget.updateAll(this);
 }
 void setTableTime(TableTime next){
  if(tableTime.local==next.local&&tableTime.zone.equals(next.zone))return;
  tableTime=next;displayTimes.clear();searchIndex.clear();
  for(Page page:pages)if(page!=null)page.refreshTimeDisplay();
 }
 void buildUi(){
  if(pager!=null){pager.dispose();pager=null;}
  status=null;updated=null;countryLabels.clear();
  LinearLayout root=vertical();shell=root;root.setBackgroundColor(BG);root.setPadding(dp(5),dp(5),dp(5),dp(5));
  if(Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(false);root.setOnApplyWindowInsetsListener((v,insets)->{Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());Insets ime=insets.getInsets(WindowInsets.Type.ime());v.setPadding(dp(5)+bars.left,dp(5)+bars.top,dp(5)+bars.right,dp(5)+Math.max(bars.bottom,ime.bottom));return insets;});}
  getWindow().getDecorView().setSystemUiVisibility(0);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
  root.setFocusableInTouchMode(true);setContentView(root);root.requestApplyInsets();
  LinearLayout top=horizontal();top.setPadding(0,dp(compact()?0:2),0,dp(compact()?1:5));
  LinearLayout clocks=vertical();clock=label("");localClock=label("");fit(clock,14,9);fit(localClock,14,9);clocks.addView(clock,new LinearLayout.LayoutParams(-1,dp(compact()?15:20)));clocks.addView(localClock,new LinearLayout.LayoutParams(-1,dp(compact()?15:20)));boolean narrowTop=getResources().getConfiguration().screenWidthDp<360;weight(top,clocks,TableGeometry.clockWeight(narrowTop),-2);
  int topButton=dp(TableGeometry.topButtonSize(compact(),narrowTop));masterBell=new TableAction(this,true);masterBell.setBackground(surface(0xff102433,CYAN,7));masterBell.setOnClickListener(v->toggleGlobalNotifications());masterBell.setOnLongClickListener(v->{notificationSettings();return true;});LinearLayout.LayoutParams masterParams=new LinearLayout.LayoutParams(topButton,topButton);masterParams.leftMargin=dp(3);masterParams.rightMargin=dp(4);top.addView(masterBell,masterParams);updateMasterBell();
  TextView language=control(Lang.NAMES[Lang.index(this)]+" ⌄",()->{});fit(language,14,9);language.setBackground(surface(0xff102433,0xff75a9e3,7));language.setContentDescription(t("language"));language.setOnClickListener(v->{PopupMenu menu=new PopupMenu(this,language);int[] order={1,2,5,3,4,0};for(int i:order)menu.getMenu().add(0,i,0,Lang.NAMES[i]);menu.setOnMenuItemClickListener(item->{Store.prefs(this).edit().putString("language",Lang.IDS[item.getItemId()]).apply();buildUi();Store.schedule(this);PriyomWidget.updateAll(this);return true;});menu.show();});weight(top,language,TableGeometry.languageWeight(narrowTop),topButton);
  LinearLayout stats=vertical();status=label("");updated=label("");status.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);updated.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);fit(status,13,8);fit(updated,12,8);stats.addView(status,new LinearLayout.LayoutParams(-1,dp(compact()?15:20)));stats.addView(updated,new LinearLayout.LayoutParams(-1,dp(compact()?15:20)));weight(top,stats,TableGeometry.statsWeight(narrowTop),-2);root.addView(top);

  FrameLayout tabBar=new FrameLayout(this);LinearLayout tabs=horizontal();
  String[] names={t("future_tab"),t("completed_tab"),t("archive_short")};
  for(int i=0;i<3;i++){final int index=i;TextView b=tableLabel(names[i],14,9,true);b.setOnClickListener(v->switchTab(index));if(index==ARCHIVE)b.setOnLongClickListener(v->{clearArchiveDialog();return true;});b.setFocusable(true);tabButtons[i]=b;weight(tabs,b,1,dp(compact()?28:36));}
  tabBar.addView(tabs,new FrameLayout.LayoutParams(-1,dp(compact()?28:36),Gravity.TOP));
  View baseline=new View(this);baseline.setBackgroundColor(EDGE);tabBar.addView(baseline,new FrameLayout.LayoutParams(-1,dp(2),Gravity.BOTTOM));
  tabIndicator=new View(this);tabIndicator.setBackgroundColor(CYAN);tabBar.addView(tabIndicator,new FrameLayout.LayoutParams(0,dp(2),Gravity.BOTTOM|Gravity.LEFT));
  root.addView(tabBar,new LinearLayout.LayoutParams(-1,dp(compact()?30:38)));
  tabBar.addOnLayoutChangeListener((v,a,b,c,d,e,f,g,h)->slideIndicator(pager==null?selectedTab:pager.position()));
  pager=new SmoothPager(this,new SmoothPager.Listener(){
   public void onProgress(float position){slideIndicator(position);}
   public void onSelected(int index){selectedTab=index;updateTabs();updateHeader();if(index==FUTURE)showExactAlarmHelp(false);}
   public boolean canDrag(float screenX,float screenY){Page page=pages[selectedTab];if(page.search!=null&&inside(page.search,screenX,screenY))return false;if(page.fastHandle!=null&&inside(page.fastHandle,screenX,screenY))return false;return true;}
   public void onDragStarted(){hideKeyboard();}
  });
  for(Page page:pages)pager.addView(page.build(),new ViewGroup.LayoutParams(-1,-1));
  root.addView(pager,new LinearLayout.LayoutParams(-1,0,1));
  pager.setPageImmediately(selectedTab);updateTabs();root.requestFocus();updateClock(Instant.now());updateHeader();
 }
 static boolean inside(View view,float x,float y){int[] loc=new int[2];view.getLocationOnScreen(loc);return x>=loc[0]&&x<loc[0]+view.getWidth()&&y>=loc[1]&&y<loc[1]+view.getHeight();}
 void updateMasterBell(){
  if(masterBell==null)return;boolean enabled=Store.globalEnabled(this);
  masterBell.symbol(enabled?R.drawable.ic_bell_filled:R.drawable.ic_bell_off,CYAN);masterBell.describe(t(enabled?"global_on":"global_off"));
  masterBell.setSelected(enabled);
 }
 void toggleGlobalNotifications(){
  boolean enabled=!Store.globalEnabled(this);Store.setGlobalEnabled(this,enabled);updateMasterBell();PriyomWidget.updateAll(this);
  showExactAlarmHelp(false);Toast.makeText(this,t(enabled?"global_on":"global_off"),Toast.LENGTH_SHORT).show();
 }
 void notificationSettings(){
  String[] choices=Build.VERSION.SDK_INT>=31?new String[]{t("notification_settings"),t("exact_alarm_settings")}:new String[]{t("notification_settings")};
  new AlertDialog.Builder(this).setTitle(t("notifications")).setItems(choices,(d,which)->{
   Intent intent=which==0?new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()):new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName()));
   try{startActivity(intent);}catch(ActivityNotFoundException ex){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
  }).setNegativeButton(t("cancel"),null).show();
 }
 void updateClock(Instant now){ZoneId current=ZoneId.systemDefault();if(!current.equals(clockZone)){clockZone=current;localClockFormat=CLOCK_FMT.withZone(current);if(tableTime.local)setTableTime(new TableTime(true,current));}setTextIfChanged(clock,"UTC "+UTC_CLOCK_FMT.format(now));setTextIfChanged(localClock,"LOCAL "+localClockFormat.format(now));}
 void setTextIfChanged(TextView v,String s){if(!TextUtils.equals(v.getText(),s))v.setText(s);}
 final Runnable tick=new Runnable(){public void run(){
  if(!active)return;Instant now=Instant.now();updateClock(now);updateBackupState();
  for(Page page:pages){if(page==null||page.archiveTab)continue;if(!now.isBefore(page.nextTransition))page.render();
   if(pager==null||pager.isPageVisible(page.kind))page.updateTimers(now);}
  h.postDelayed(this,1000);
 }};
 final Runnable syncRunnable=()->{if(active&&!destroyed)syncShared();};
 final SharedPreferences.OnSharedPreferenceChangeListener sharedListener=(prefs,key)->{if(active&&("calendar_json".equals(key)||"qth_json".equals(key)||"table_local_time".equals(key)||"global_notifications".equals(key)||"last_fetch".equals(key))){h.removeCallbacks(syncRunnable);h.post(syncRunnable);}};
 void syncShared(){
  setTableTime(new TableTime(Store.prefs(this).getBoolean(TABLE_LOCAL_PREF,false),ZoneId.systemDefault()));
  updateMasterBell();List<Store.Event> shared=Store.events(this);if(events!=shared)setCalendar(shared);
  Map<String,String> next=StationInfo.verified();next.putAll(StationInfo.cached(this));if(!next.equals(countries)){countries=next;invalidateSearchIndex();}
  renderCalendar();
 }
 protected void onStart(){super.onStart();active=true;Store.prefs(this).registerOnSharedPreferenceChangeListener(sharedListener);syncShared();updateBackupState();h.removeCallbacks(tick);h.post(tick);}
 protected void onStop(){active=false;Store.prefs(this).unregisterOnSharedPreferenceChangeListener(sharedListener);h.removeCallbacks(syncRunnable);h.removeCallbacks(tick);if(pager!=null)pager.finishMotion();super.onStop();}
 protected void onDestroy(){destroyed=true;archiveSearchWorker.shutdownNow();qualityWorker.shutdownNow();h.removeCallbacksAndMessages(null);if(pager!=null)pager.dispose();if(archiveStore!=null)archiveStore.close();super.onDestroy();}
 protected void onResume(){super.onResume();requestNotificationPermissionAtLaunch();Store.schedule(this);PriyomWidget.updateAll(this);showExactAlarmHelp(false);}
 void requestNotificationPermissionAtLaunch(){
  if(Build.VERSION.SDK_INT<33)return;
  if(checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==android.content.pm.PackageManager.PERMISSION_GRANTED)return;
  if(Store.prefs(this).getBoolean("notification_permission_prompted",false))return;
  Store.prefs(this).edit().putBoolean("notification_permission_prompted",true).apply();
  requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},2);
 }
 @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){super.onRequestPermissionsResult(code,permissions,results);if(code==2){Store.schedule(this);showExactAlarmHelp(false);}}
 void refresh(){
  if(busy||destroyed)return;busy=true;pages[FUTURE].refreshButton.setEnabled(false);if(selectedTab==FUTURE)status.setText(t("loading"));
  CalendarRefresh.request(this,success->{if(destroyed)return;busy=false;pages[FUTURE].refreshButton.setEnabled(true);syncShared();
   if(!success)Toast.makeText(this,t("error")+CalendarRefresh.errorDetail()+(Store.prefs(this).contains("calendar_json")?" • "+t("cached"):""),Toast.LENGTH_LONG).show();
  });
 }
 String countdown(Store.Event e,Instant now){long s=ScheduleWindow.secondsUntil(e.time,now);if(s<=0)return t("on_air_now");return pad2(s/3600)+":"+pad2((s/60)%60)+":"+pad2(s%60);}

 static String pad2(long n){return n<10?"0"+n:Long.toString(n);}
 static String normalize(String s){return MARKS.matcher(java.text.Normalizer.normalize(s.toLowerCase(Locale.ROOT).replace('ł','l'),java.text.Normalizer.Form.NFD)).replaceAll("");}
 void invalidateSearchIndex(){for(Store.Event e:events)searchIndex.remove(e);countryAliases.clear();}
 boolean dateOnly(Store.Event e){ArchiveEntry a=archiveEntries.get(e);return a!=null&&a.dateOnly;}
 String eventTime(Store.Event e){ArchiveEntry a=archiveEntries.get(e);return a!=null?tableTime.time(e.time,a.dateOnly):displayTimes.computeIfAbsent(e,k->tableTime.time(k.time,false));}
 String eventCountry(Store.Event e){ArchiveEntry entry=archiveEntries.get(e);return entry==null?countries.getOrDefault(e.station,""):entry.country;}
 String eventHay(Store.Event e){
  return searchIndex.computeIfAbsent(e,k->{String country=eventCountry(k);String aliases=countryAliases.computeIfAbsent(country,Lang::aliases);ArchiveEntry entry=archiveEntries.get(k);return normalize(k.station+" "+Store.frequency(k)+" "+k.mode+" "+k.desc+" "+aliases+" "+eventTime(k)+" "+tableTime.searchDate(k.time,entry!=null&&entry.dateOnly)+(entry==null?"":" "+entry.searchText()));});
 }
 interface QueryTerm{boolean test(Store.Event e,String time,java.util.function.Supplier<String> hay);}
 List<QueryTerm> parseQuery(String query){
  List<QueryTerm> terms=new ArrayList<>();
  for(String raw:normalize(query).split(",")){
   String q=raw.trim();if(q.isEmpty())continue;
   Matcher fr=FREQ_RANGE.matcher(q),hr=TIME_RANGE.matcher(q);
   if(fr.matches()){double x=Double.parseDouble(fr.group(1)),y=Double.parseDouble(fr.group(2)),lo=Math.min(x,y),hi=Math.max(x,y);terms.add((e,t,hay)->e.khz>0&&e.khz>=lo&&e.khz<=hi);}
   else if(hr.matches()){String lo=hr.group(1),hi=hr.group(2);terms.add((e,t,hay)->TableTime.inRange(t,lo,hi));}
   else terms.add((e,t,hay)->hay.get().contains(q));
  }return terms;
 }
 String offsets(Store.Event e){SharedPreferences prefs=Store.prefs(this);String value=prefs.getString("event:"+e.key(),null);return value!=null?value:prefs.getString("station:"+Store.station(e),"");}
 Spinner spinner(LinearLayout panel,String title,List<String> labels,int index){
  panel.addView(label(title));Spinner s=new Spinner(this,Spinner.MODE_DROPDOWN);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setSelection(Math.max(0,index));panel.addView(s,new LinearLayout.LayoutParams(-1,dp(43)));return s;
 }
 EditText field(LinearLayout l,String hint,String value,boolean numeric){EditText e=new EditText(this);e.setSingleLine();e.setTextSize(13);e.setHint(hint);e.setText(value);e.setInputType(numeric?android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL:android.text.InputType.TYPE_CLASS_DATETIME|android.text.InputType.TYPE_DATETIME_VARIATION_TIME);weight(l,e,1,dp(45));return e;}
 List<String> options(Set<String> values){ArrayList<String> a=new ArrayList<>(values);a.add(0,"");return a;}
 List<String> displayOptions(List<String> values,boolean country){List<String> a=new ArrayList<>();for(String v:values)a.add(v.isEmpty()?t("all"):country?StationInfo.flag(v)+" "+Lang.country(v,Lang.locale(this)):v);return a;}
 boolean validTime(String s){return s.isEmpty()||s.matches("(?:[01]\\d|2[0-3]):[0-5]\\d");}

 final class Page {
  final int kind;
  final boolean archiveTab;
  LinearLayout view;
  ListView rows; RowAdapter adapter; TextView refreshButton,filterButton,archiveEmpty,importButton,exportButton,selectionCount,manageButton,copyButton,timeHeader; TableAction filterAction,qualityHeader; LinearLayout selectionBar,backupFooter; EditText search;
  String fStation="",fCountry="",fMode="",fMin="",fMax="",fFrom="",fTo="",fTarget="",fGc="";
  int fStatus=StatusFilter.ALL,total=0,matchingTotal=0;
  final List<Store.Event> visibleEvents=new ArrayList<>();
  final EventSelection selection=new EventSelection();
  final Set<String> visibleKeys=new HashSet<>();
  java.util.concurrent.Future<?> pendingArchiveSearch; int archiveSearchGeneration=0; FastScrollHandle fastHandle; int pendingPosition=-1,pendingOffset=0;
  Instant nextTransition=Instant.MAX;
  final Runnable delayedSearch=this::renderFromTop;
  Page(int kind){this.kind=kind;archiveTab=kind==ARCHIVE;if(kind==FUTURE){WidgetFilters f=WidgetFilters.load(MainActivity.this);fStation=f.station;fCountry=f.country;fMode=f.mode;fMin=f.min;fMax=f.max;fFrom=f.from;fTo=f.to;fStatus=f.status;}}
  boolean completedTab(){return kind==COMPLETED;}
  String displayTimer(Store.Event e,Instant now){return completedTab()?ScheduleWindow.elapsedLabel(ScheduleWindow.displayEnd(e.time),now):countdown(e,now);}
  void updateTimers(Instant now){
   if(archiveTab||rows==null)return;
   for(int i=0;i<rows.getChildCount();i++){Object tag=rows.getChildAt(i).getTag();if(tag instanceof RowHolder){RowHolder holder=(RowHolder)tag;if(holder.event!=null)setTextIfChanged(holder.cd,displayTimer(holder.event,now));}}
  }
  void redraw(){if(adapter!=null)adapter.notifyDataSetChanged();updateSelectionUi();}
  void updateTimeHeader(){if(timeHeader==null)return;setTextIfChanged(timeHeader,tableTime.label());timeHeader.setTextColor(TEXT);timeHeader.setContentDescription(tableTime.label()+" • "+t("time_toggle"));timeHeader.setTooltipText(t("time_toggle"));if(search!=null&&!archiveTab)search.setHint(t("search").replace("UTC",tableTime.label()));}
  void refreshTimeDisplay(){
   updateTimeHeader();if(rows==null||adapter==null)return;
   if(!search.getText().toString().trim().isEmpty()||!fFrom.isEmpty()||!fTo.isEmpty()){if(archiveTab){pendingPosition=rows.getFirstVisiblePosition();View child=rows.getChildAt(0);pendingOffset=child==null?0:child.getTop();}render();}
   else redraw();
  }
  void cancelSelection(){selection.clear();redraw();}
  String selectionKey(Store.Event e){if(!archiveTab)return e.key();ArchiveEntry a=archiveEntries.get(e);return a==null?null:Long.toString(a.id);}
   void select(Store.Event e,boolean start){String key=selectionKey(e);if(key==null||!visibleKeys.contains(key))return;if(start&&!selection.active)selection.start(key);else selection.toggle(key);redraw();}
  void updateSelectionUi(){
   if(filterAction==null)return;
   if(selectionBar!=null){selectionBar.setVisibility(selection.active?View.VISIBLE:View.GONE);setTextIfChanged(selectionCount,t("selected_count")+": "+selection.size());manageButton.setEnabled(selection.size()>0);manageButton.setAlpha(selection.size()>0?1f:0.45f);copyButton.setEnabled(selection.size()>0);copyButton.setAlpha(selection.size()>0?1f:0.45f);}
   if(backupFooter!=null)backupFooter.setVisibility(selection.active?View.GONE:View.VISIBLE);
    updateStatusHeaders();
   }
   List<Store.Event> selectedEvents(){List<Store.Event> result=new ArrayList<>();for(Store.Event e:visibleEvents)if(selection.contains(selectionKey(e)))result.add(e);return result;}
  void manageSelected(){if(selection.size()==0)return;if(kind==FUTURE)batchReminders(this,selectedEvents());else if(archiveTab)manageArchive(this,selectedEvents());else batchArchive(this,selectedEvents());}
  void updateBackupButtons(){
   if(importButton==null||exportButton==null)return;boolean enabled=!backupBusy.get();
   if(importButton.isEnabled()!=enabled){importButton.setEnabled(enabled);exportButton.setEnabled(enabled);importButton.setAlpha(enabled?1f:0.45f);exportButton.setAlpha(enabled?1f:0.45f);}
  }
  LinearLayout build(){
   String query=search==null?(kind==FUTURE?WidgetFilters.load(MainActivity.this).query:""):search.getText().toString();
   int previousPosition=rows==null?0:rows.getFirstVisiblePosition();
   View previousChild=rows==null?null:rows.getChildAt(0);int previousOffset=previousChild==null?0:previousChild.getTop();
   h.removeCallbacks(delayedSearch);adapter=null;if(pendingArchiveSearch!=null)pendingArchiveSearch.cancel(true);archiveSearchGeneration++;pendingPosition=previousPosition;pendingOffset=previousOffset;
   LinearLayout root=vertical();root.setBackgroundColor(BG);
  if(kind==FUTURE&&!compact()){FrameLayout banner=new FrameLayout(MainActivity.this);ImageView image=new ImageView(MainActivity.this);image.setImageResource(R.drawable.priyom_banner);image.setScaleType(ImageView.ScaleType.CENTER_CROP);banner.addView(image,new FrameLayout.LayoutParams(-1,-1));image.setContentDescription("PRIYOM.ORG");image.setOnClickListener(v->open("https://priyom.org/"));
  LinearLayout buttons=horizontal();TextView schedule=control(t("schedule"),()->open("https://priyom.org/number-stations/station-schedule"));fit(schedule,13,8);
  refreshButton=control(t("refresh"),()->refresh());fit(refreshButton,13,8);refreshButton.setEnabled(!busy);
  weight(buttons,schedule,0.25f,dp(34));View center=new View(MainActivity.this);weight(buttons,center,0.50f,dp(34));weight(buttons,refreshButton,0.25f,dp(34));buttons.setPadding(dp(4),0,dp(4),0);
  banner.addView(buttons,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL));
  int bh=Math.max(58,Math.min(116,(int)((getResources().getConfiguration().screenWidthDp-10)/6.7f)));root.addView(banner,new LinearLayout.LayoutParams(-1,dp(bh)));
  }
  LinearLayout find=horizontal();find.setPadding(0,dp(compact()?2:5),0,dp(compact()?2:4));
  if(kind==FUTURE&&compact()){TextView schedule=control(t("schedule"),()->open("https://priyom.org/number-stations/station-schedule"));fit(schedule,13,9);find.addView(schedule,new LinearLayout.LayoutParams(dp(110),dp(34)));View gap=new View(MainActivity.this);find.addView(gap,new LinearLayout.LayoutParams(dp(5),1));}
  search=new EditText(MainActivity.this);search.setSingleLine();search.setTextColor(TEXT);search.setHintTextColor(MUTED);search.setTextSize(13);search.setPadding(dp(9),0,dp(7),0);search.setCompoundDrawablePadding(dp(7));icon(search,R.drawable.ic_search,MUTED,19);search.setHint(t(archiveTab?"archive_search":"search"));search.setBackgroundColor(Color.TRANSPARENT);search.setText(query);
  LinearLayout searchBox=horizontal();searchBox.setBackground(surface(PANEL,EDGE,8));weight(searchBox,search,1,dp(compact()?34:42));
  ImageButton clearSearch=new ImageButton(MainActivity.this);clearSearch.setBackgroundColor(Color.TRANSPARENT);clearSearch.setImageResource(R.drawable.ic_clear_search);clearSearch.setColorFilter(MUTED);clearSearch.setScaleType(ImageView.ScaleType.CENTER);clearSearch.setContentDescription(t("clear_search"));clearSearch.setVisibility(query.isEmpty()?View.GONE:View.VISIBLE);clearSearch.setOnClickListener(v->{search.setText("");h.removeCallbacks(delayedSearch);renderFromTop();});searchBox.addView(clearSearch,new LinearLayout.LayoutParams(dp(36),dp(compact()?34:42)));weight(find,searchBox,1,dp(compact()?34:42));
  filterButton=control("",()->filters());filterButton.setContentDescription(t("filters"));icon(filterButton,R.drawable.ic_filters,CYAN,23);filterButton.setPadding(dp(10),0,0,0);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(dp(43),dp(compact()?34:42));fp.leftMargin=dp(5);find.addView(filterButton,fp);if(kind==FUTURE&&compact()){refreshButton=control(t("refresh"),()->refresh());fit(refreshButton,13,9);refreshButton.setEnabled(!busy);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(dp(90),dp(34));rp.leftMargin=dp(5);find.addView(refreshButton,rp);}root.addView(find);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){clearSearch.setVisibility(s.length()==0?View.GONE:View.VISIBLE);if(archiveTab){archiveSearchGeneration++;if(pendingArchiveSearch!=null)pendingArchiveSearch.cancel(true);}h.removeCallbacks(delayedSearch);h.postDelayed(delayedSearch,180);}public void afterTextChanged(Editable e){}});
  LinearLayout header=horizontal();header.setPadding(tablePadding(),0,tablePadding()+scrollGutter(),0);
  tableHeader(header,t("station"),TableGeometry.STATION);tableHeader(header,"QTH",TableGeometry.QTH);tableHeader(header,"kHz / "+t("mode"),TableGeometry.FREQ);timeHeader=tableLabel(tableTime.label(),12,8,true);timeHeader.setOnClickListener(v->toggleTableTime());timeHeader.setFocusable(true);weight(header,timeHeader,TableGeometry.UTC,headerHeight());updateTimeHeader();if(archiveTab){tableHeader(header,"Target / GC",TableGeometry.LAST);qualityHeader=new TableAction(MainActivity.this,false);qualityHeader.setOnClickListener(v->qualityFilter());header.addView(qualityHeader,new LinearLayout.LayoutParams(qualitySize(),headerHeight()));}else if(completedTab()){TextView elapsedHeader=tableLabel(t("elapsed_since_end"),12,8,true);elapsedHeader.setSingleLine(false);elapsedHeader.setMaxLines(2);elapsedHeader.setHorizontallyScrolling(false);weight(header,elapsedHeader,TableGeometry.LAST,headerHeight());}else tableHeader(header,t("countdown"),TableGeometry.LAST);
  {filterAction=new TableAction(MainActivity.this,false);filterAction.setOnClickListener(v->{if(selection.active){selection.toggleAll(visibleKeys);redraw();}else if(!archiveTab)setStatusFilter(StatusFilter.quickToggle(fStatus));});filterAction.setOnLongClickListener(v->{if(selection.active){selection.toggleAll(visibleKeys);redraw();}else if(!archiveTab)chooseScheduleStatus();return true;});header.addView(filterAction,new LinearLayout.LayoutParams(actionSlot(),headerHeight()));updateStatusHeaders();}root.addView(header);
  View rule=new View(MainActivity.this);rule.setBackgroundColor(CYAN);root.addView(rule,new LinearLayout.LayoutParams(-1,dp(2)));
  rows=new ListView(MainActivity.this);rows.setDivider(null);rows.setDividerHeight(0);rows.setCacheColorHint(Color.TRANSPARENT);rows.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));rows.setItemsCanFocus(true);rows.setVerticalScrollBarEnabled(false);adapter=new RowAdapter();rows.setAdapter(adapter);FrameLayout listFrame=new FrameLayout(MainActivity.this);FrameLayout.LayoutParams listParams=new FrameLayout.LayoutParams(-1,-1);listParams.rightMargin=scrollGutter();listFrame.addView(rows,listParams);fastHandle=new FastScrollHandle(MainActivity.this,rows);fastHandle.setContentDescription(t("fast_scroll"));listFrame.addView(fastHandle,new FrameLayout.LayoutParams(scrollGutter(),-1,Gravity.RIGHT));archiveEmpty=label("");archiveEmpty.setGravity(Gravity.CENTER);archiveEmpty.setTextColor(MUTED);archiveEmpty.setVisibility(View.GONE);listFrame.addView(archiveEmpty,new FrameLayout.LayoutParams(-1,-1));root.addView(listFrame,new LinearLayout.LayoutParams(-1,0,1));
  {
    selectionBar=horizontal();selectionBar.setPadding(dp(3),dp(3),dp(3),dp(2));selectionBar.setBackground(surface(PANEL,CYAN,7));
   TextView close=control("×",()->cancelSelection());close.setContentDescription(t("cancel"));selectionBar.addView(close,new LinearLayout.LayoutParams(dp(38),dp(36)));
   selectionCount=label("");fit(selectionCount,13,8);weight(selectionBar,selectionCount,1.1f,dp(36));copyButton=control(t("copy"),()->copyEvents(selectedEvents(),archiveTab));fit(copyButton,13,9);weight(selectionBar,copyButton,0.8f,dp(36));manageButton=control(t(kind==FUTURE?"notify_action":archiveTab?"manage_short":"archive_action"),()->manageSelected());fit(manageButton,13,8);LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(0,dp(36),1.1f);mp.leftMargin=dp(3);selectionBar.addView(manageButton,mp);
   root.addView(selectionBar,new LinearLayout.LayoutParams(-1,dp(42)));selectionBar.setVisibility(View.GONE);
  }
  if(archiveTab){
   LinearLayout footer=horizontal();backupFooter=footer;footer.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);footer.setPadding(0,dp(5),dp(3),dp(3));
   importButton=control(t("backup_import"),()->pickArchiveFile(false));exportButton=control(t("backup_export"),()->pickArchiveFile(true));
   for(TextView button:new TextView[]{importButton,exportButton}){fit(button,13,9);button.setFocusable(true);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(dp(104),dp(compact()?32:44));bp.leftMargin=dp(6);footer.addView(button,bp);}
   root.addView(footer,new LinearLayout.LayoutParams(-1,dp(compact()?40:54)));updateBackupButtons();
  }
  view=root;render();
  return root;
 }

 void updateStatusHeaders(){
  if(qualityHeader!=null){
   qualityHeader.symbol(qualityDrawable(fStatus),qualityColor(fStatus));qualityHeader.describe(t("quality_status")+" • "+qualityOptions().get(fStatus));
  }
  if(filterAction==null)return;
  filterAction.setVisibility(archiveTab&&!selection.active?View.GONE:View.VISIBLE);
  if(archiveTab&&!selection.active)return;
  if(selection.active){int state=selection.state(visibleKeys.size());filterAction.symbol(state==2?R.drawable.ic_check_on:state==1?R.drawable.ic_check_partial:R.drawable.ic_check_off,CYAN);filterAction.describe(t("select_all"));return;}
  int symbol=completedTab()?(fStatus==StatusFilter.YES?R.drawable.ic_archive_filled:fStatus==StatusFilter.NO?R.drawable.ic_archive_off:R.drawable.ic_archive):(fStatus==StatusFilter.YES?R.drawable.ic_bell_filled:fStatus==StatusFilter.NO?R.drawable.ic_bell_off:R.drawable.ic_bell);
  filterAction.symbol(symbol,CYAN);filterAction.describe(t(completedTab()?"archive_filter":"notifications")+" • "+scheduleStatusOptions().get(fStatus));
 }
 List<String> scheduleStatusOptions(){return completedTab()?Arrays.asList(t("all"),t("archived"),t("not_archived")):Arrays.asList(t("all"),t("on"),t("off"));}
 void setStatusFilter(int value){
  if(fStatus==value)return;fStatus=value;renderFromTop();
 }
 void chooseScheduleStatus(){
  new AlertDialog.Builder(MainActivity.this).setTitle(t(completedTab()?"archive_filter":"notifications")).setSingleChoiceItems(scheduleStatusOptions().toArray(new String[0]),fStatus,(d,i)->{setStatusFilter(i);d.dismiss();}).setNegativeButton(t("cancel"),null).show();
 }
 boolean matches(Store.Event e,List<QueryTerm> terms){
  String time=(fFrom.isEmpty()&&fTo.isEmpty()&&terms.isEmpty())?"":eventTime(e);if(!advancedMatches(e,time))return false;
  for(QueryTerm term:terms)if(!term.test(e,time,()->eventHay(e)))return false;
  return true;
 }

 boolean advancedMatches(Store.Event e,String time){
  if(!fStation.isEmpty()&&!fStation.equals(e.station))return false;
  if(!fCountry.isEmpty()&&!fCountry.equals(eventCountry(e)))return false;
  if(!fMode.isEmpty()&&!fMode.equals(e.mode))return false;
  if(!archiveTab&&fStatus!=StatusFilter.ALL&&!StatusFilter.matches(fStatus,completedTab()?savedEmission(e)!=null:!offsets(e).isEmpty()))return false;
  if(archiveTab){ArchiveEntry entry=archiveEntries.get(e);if(entry==null||(!fTarget.isEmpty()&&!normalize(entry.target).contains(normalize(fTarget)))||(!fGc.isEmpty()&&!fGc.equals(entry.gc)))return false;}
  if(!fMin.isEmpty()&&(e.khz<=0||e.khz<Double.parseDouble(fMin)))return false;
  if(!fMax.isEmpty()&&(e.khz<=0||e.khz>Double.parseDouble(fMax)))return false;
  return TableTime.inRange(time,fFrom,fTo);
 }
 boolean hasFilters(){return !fStation.isEmpty()||!fCountry.isEmpty()||!fMode.isEmpty()||!fMin.isEmpty()||!fMax.isEmpty()||!fFrom.isEmpty()||!fTo.isEmpty()||!fTarget.isEmpty()||!fGc.isEmpty()||fStatus!=StatusFilter.ALL;}

 List<String> qualityOptions(){return Arrays.asList(t("all"),t("quality_good"),t("quality_warning"),t("quality_unknown"));}
 void qualityFilter(){
  new AlertDialog.Builder(MainActivity.this).setTitle(t("quality_status")).setSingleChoiceItems(qualityOptions().toArray(new String[0]),fStatus,(d,i)->{setStatusFilter(i);d.dismiss();}).setNegativeButton(t("cancel"),null).show();
 }
 void filters(){
  Set<String> stations=new TreeSet<>(),cs=new TreeSet<>(),modes=new TreeSet<>();Instant now=Instant.now();for(Store.Event e:archiveTab?archivedEvents:events){if(!archiveTab&&!inScheduleTab(e,now))continue;stations.add(e.station);String c=eventCountry(e);if(c!=null&&!c.isEmpty())cs.add(c);modes.add(e.mode);}
  if(!fStation.isEmpty())stations.add(fStation);if(!fCountry.isEmpty())cs.add(fCountry);if(!fMode.isEmpty())modes.add(fMode);
  List<String> st=options(stations),co=options(cs),mo=options(modes);
  LinearLayout panel=vertical();panel.setPadding(dp(16),dp(6),dp(16),dp(8));ScrollView scroll=new ScrollView(MainActivity.this);scroll.addView(panel);
  Spinner a=spinner(panel,t("station"),displayOptions(st,false),st.indexOf(fStation));Spinner b=spinner(panel,"QTH",displayOptions(co,true),co.indexOf(fCountry));Spinner c=spinner(panel,t("mode"),displayOptions(mo,false),mo.indexOf(fMode));
  panel.addView(label(t("freq")));LinearLayout fr=horizontal();EditText min=field(fr,t("from"),fMin,true),max=field(fr,t("to"),fMax,true);panel.addView(fr);
  panel.addView(label(t(tableTime.local?"time_local":"time")));LinearLayout hr=horizontal();EditText from=field(hr,t("from")+" HH:mm",fFrom,false),to=field(hr,t("to")+" HH:mm",fTo,false);panel.addView(hr);
  Spinner al=!archiveTab?spinner(panel,t(completedTab()?"archive_filter":"notifications"),scheduleStatusOptions(),fStatus):null;
  EditText targetFilter=null,gcFilter=null;
  if(archiveTab){LinearLayout fields=horizontal();LinearLayout targets=vertical(),groups=vertical();targets.addView(label(t("target")));groups.addView(label(t("group_count")));
   targetFilter=archiveField(targets,"",fTarget,false,false);gcFilter=archiveField(groups,"",fGc,true,false);
   weight(fields,targets,1,-2);weight(fields,groups,1,-2);panel.addView(fields);}
  final EditText targetInput=targetFilter,gcInput=gcFilter;
  Spinner quality=archiveTab?spinner(panel,t("quality_status"),qualityOptions(),fStatus):null;
  AlertDialog d=new AlertDialog.Builder(MainActivity.this).setTitle(t("filters")).setView(scroll).setNegativeButton(t("cancel"),null).setNeutralButton(t("clear"),(x,y)->{fStation=fCountry=fMode=fMin=fMax=fFrom=fTo=fTarget=fGc="";fStatus=StatusFilter.ALL;renderFromTop();}).setPositiveButton(t("apply"),null).create();
  d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{
   String lo=min.getText().toString().trim(),hi=max.getText().toString().trim(),tf=from.getText().toString().trim(),tt=to.getText().toString().trim();
   try{double l=lo.isEmpty()?0:Double.parseDouble(lo),h=hi.isEmpty()?Double.POSITIVE_INFINITY:Double.parseDouble(hi);if(!Double.isFinite(l)||(!hi.isEmpty()&&!Double.isFinite(h))||l<0||h<l||!validTime(tf)||!validTime(tt))throw new IllegalArgumentException();}
   catch(Exception ex){Toast.makeText(MainActivity.this,t("invalid"),Toast.LENGTH_SHORT).show();return;}
   fStation=st.get(a.getSelectedItemPosition());fCountry=co.get(b.getSelectedItemPosition());fMode=mo.get(c.getSelectedItemPosition());fMin=lo;fMax=hi;fFrom=tf;fTo=tt;fTarget=targetInput==null?"":targetInput.getText().toString().trim();fGc=gcInput==null?"":gcInput.getText().toString().trim();fStatus=archiveTab?quality.getSelectedItemPosition():al.getSelectedItemPosition();renderFromTop();d.dismiss();
  }));d.show();
 }

 boolean inScheduleTab(Store.Event e,Instant now){
  Instant end=ScheduleWindow.displayEnd(e.time);return completedTab()?ScheduleWindow.completed(e.time,end,now):ScheduleWindow.upcoming(e.time,end,now);
 }
 void renderFromTop(){pendingPosition=0;pendingOffset=0;updateStatusHeaders();render();}
 void restoreScroll(){
  if(pendingPosition<0)return;int position=TableGeometry.safePosition(pendingPosition,adapter==null?0:adapter.getCount()),offset=pendingOffset;pendingPosition=-1;pendingOffset=0;
  if(rows!=null&&position>=0)rows.setSelectionFromTop(position,offset);
 }
 void render(){
  if(rows==null||adapter==null)return;
  h.removeCallbacks(delayedSearch);
  if(archiveTab){updateStatusHeaders();renderArchive();return;}
  visibleEvents.clear();visibleKeys.clear();int total=0,matchingTotal=0;Instant now=Instant.now();nextTransition=Instant.MAX;
  String query=search.getText().toString();List<QueryTerm> terms=parseQuery(query);
  if(kind==FUTURE&&WidgetFilters.save(MainActivity.this,new WidgetFilters(query,fStation,fCountry,fMode,fMin,fMax,fFrom,fTo,fStatus)))PriyomWidget.updateAll(MainActivity.this);
  for(Store.Event e:completedTab()?completedOrder:events){
   {
    Instant transition=ScheduleWindow.nextTransition(e.time,ScheduleWindow.displayEnd(e.time),now,completedTab());
    if(transition.isBefore(nextTransition))nextTransition=transition;
    if(!inScheduleTab(e,now))continue;
   }
   total++;
   if(matches(e,terms)){visibleEvents.add(e);visibleKeys.add(e.key());matchingTotal++;}

  }
  if(selection.active)selection.retain(visibleKeys);
  adapter.notifyDataSetChanged();restoreScroll();if(fastHandle!=null)fastHandle.refresh();updateSelectionUi();
  int count=visibleEvents.size();this.total=total;this.matchingTotal=matchingTotal;
  if(selectedTab==kind)updateHeader();
  if(archiveEmpty!=null){archiveEmpty.setText(t(total==0?(archiveTab?"archive_empty":completedTab()?"completed_empty":"future_empty"):"archive_no_results"));archiveEmpty.setVisibility(count==0?View.VISIBLE:View.GONE);}
  filterButton.setBackground(surface(hasFilters()?ACTIVE:PANEL,CYAN,7));
 }
 void renderArchive(){
  int generation=++archiveSearchGeneration;if(pendingArchiveSearch!=null)pendingArchiveSearch.cancel(true);
  final List<QueryTerm> terms=parseQuery(search.getText().toString());
  final String station=fStation,country=fCountry,mode=fMode,from=fFrom,to=fTo,target=normalize(fTarget),gc=fGc;
  final double min=fMin.isEmpty()?0:Double.parseDouble(fMin),max=fMax.isEmpty()?Double.POSITIVE_INFINITY:Double.parseDouble(fMax);
  final boolean freqFilter=!fMin.isEmpty()||!fMax.isEmpty();final int quality=fStatus;
  if(terms.isEmpty()&&!hasFilters()){applyArchiveResults(archivedEvents,archivedEvents.size(),generation);return;}
  final List<ArchiveEntry> snapshot=archiveSnapshot;final TableTime format=tableTime;
  if(!visibleEvents.isEmpty()&&!archiveEntries.containsKey(visibleEvents.get(0))){visibleEvents.clear();visibleKeys.clear();adapter.notifyDataSetChanged();}
  pendingArchiveSearch=archiveSearchWorker.submit(()->{
   List<Store.Event> result=new ArrayList<>();Map<String,String> aliases=new HashMap<>();
   for(ArchiveEntry a:snapshot){
    if(Thread.currentThread().isInterrupted())return;
    Store.Event e=a.event;
    if(!station.isEmpty()&&!station.equals(e.station)||!country.isEmpty()&&!country.equals(a.country)||!mode.isEmpty()&&!mode.equals(e.mode))continue;
    if(freqFilter&&(e.khz<=0||e.khz<min||e.khz>max))continue;
    if(!target.isEmpty()&&!normalize(a.target).contains(target)||!gc.isEmpty()&&!gc.equals(a.gc))continue;
    if(quality!=StatusFilter.ALL&&!StatusFilter.qualityMatches(quality,a.quality()))continue;
    String displayTime=(from.isEmpty()&&to.isEmpty()&&terms.isEmpty())?"":format.time(e.time,a.dateOnly);
    if(!TableTime.inRange(displayTime,from,to))continue;
    final String[] cache={null};
    java.util.function.Supplier<String> hay=()->{if(cache[0]==null)cache[0]=normalize(e.station+" "+e.frequency+" "+e.mode+" "+e.desc+" "+aliases.computeIfAbsent(a.country,Lang::aliases)+" "+displayTime+" "+format.searchDate(e.time,a.dateOnly)+" "+a.searchText());return cache[0];};
    boolean matches=true;for(QueryTerm term:terms)if(!term.test(e,displayTime,hay)){matches=false;break;}if(matches)result.add(e);
   }
   h.post(()->{if(!destroyed)applyArchiveResults(result,snapshot.size(),generation);});
  });
 }
 void applyArchiveResults(List<Store.Event> result,int count,int generation){
  if(generation!=archiveSearchGeneration||adapter==null)return;
  visibleEvents.clear();visibleEvents.addAll(result);visibleKeys.clear();for(Store.Event e:result){String key=selectionKey(e);if(key!=null)visibleKeys.add(key);}if(selection.active)selection.retain(visibleKeys);total=count;matchingTotal=result.size();adapter.notifyDataSetChanged();updateSelectionUi();
  restoreScroll();
  if(fastHandle!=null)fastHandle.refresh();if(selectedTab==ARCHIVE)updateHeader();
  archiveEmpty.setText(t(count==0?"archive_empty":"archive_no_results"));archiveEmpty.setVisibility(result.isEmpty()?View.VISIBLE:View.GONE);
  filterButton.setBackground(surface(hasFilters()?ACTIVE:PANEL,CYAN,7));
 }
 class RowHolder {
  final LinearLayout outer,line,qth,freq,utcTime;
  final TextView st,flag,name,frequency,mode,date,time,cd,target,gc; final TableAction bell,qualityIcon;
  final GradientDrawable rowBackground=surface(ALT,0xff304550,8); int rowFill=ALT,rowEdge=0xff304550;
  Store.Event event;
  RowHolder(){
   outer=vertical();outer.setPadding(0,dp(4),0,0);outer.setLayoutParams(new AbsListView.LayoutParams(-1,-2));
   line=horizontal();line.setMinimumHeight(dp(compact()?42:57));line.setPadding(tablePadding(),dp(3),tablePadding(),dp(3));line.setBackground(rowBackground);outer.addView(line,new LinearLayout.LayoutParams(-1,-2));
   st=tableLabel("",15,10,true);weight(line,st,TableGeometry.STATION,rowHeight());
   qth=compact()?horizontal():vertical();qth.setGravity(Gravity.CENTER);qth.setPadding(dp(2),0,dp(2),0);
   flag=tableLabel("",18,14,false);qth.addView(flag,new LinearLayout.LayoutParams(compact()?dp(30):-1,dp(23)));
   name=label("");name.setGravity(Gravity.CENTER);name.setTextColor(MUTED);name.setPadding(0,0,0,0);name.setMaxLines(2);name.setAutoSizeTextTypeUniformWithConfiguration(8,11,1,TypedValue.COMPLEX_UNIT_SP);if(compact())weight(qth,name,1,dp(30));else qth.addView(name,new LinearLayout.LayoutParams(-1,dp(26)));weight(line,qth,TableGeometry.QTH,rowHeight());
   freq=tablePair("","",15,12);frequency=(TextView)freq.getChildAt(0);mode=(TextView)freq.getChildAt(1);weight(line,freq,TableGeometry.FREQ,rowHeight());
   utcTime=compact()?horizontal():vertical();utcTime.setGravity(Gravity.CENTER);utcTime.setPadding(dp(3),0,dp(3),0);date=tableLabel("",11,archiveTab?7:9,false);date.setTextColor(MUTED);time=tableLabel("",15,10,true);if(compact()){weight(utcTime,time,archiveTab?0.8f:1f,dp(30));weight(utcTime,date,archiveTab?1.4f:1f,dp(30));}else{utcTime.addView(time,new LinearLayout.LayoutParams(-1,dp(25)));utcTime.addView(date,new LinearLayout.LayoutParams(-1,dp(20)));}weight(line,utcTime,TableGeometry.UTC,rowHeight());
   if(archiveTab){cd=null;LinearLayout ids=tablePair("","",15,11);target=(TextView)ids.getChildAt(0);gc=(TextView)ids.getChildAt(1);weight(line,ids,TableGeometry.LAST,rowHeight());}
   else{target=null;gc=null;cd=tableLabel("",13,8,false);cd.setPadding(0,0,0,0);weight(line,cd,TableGeometry.LAST,rowHeight());}
   if(archiveTab){qualityIcon=new TableAction(MainActivity.this,false);line.addView(qualityIcon,new LinearLayout.LayoutParams(qualitySize(),qualitySize()));qualityIcon.setOnClickListener(v->{if(event==null)return;if(selection.active){select(event,false);return;}ArchiveEntry entry=archiveEntries.get(event);if(entry!=null)showQuality(entry);});}else qualityIcon=null;
   {bell=new TableAction(MainActivity.this,true);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(actionSize(),actionSize());bp.setMargins(actionMargin(),0,actionMargin(),0);line.addView(bell,bp);bell.setOnClickListener(v->{if(event==null)return;if(selection.active){select(event,false);return;}if(archiveTab){viewArchive(archiveEntries.get(event));return;}if(kind==FUTURE)configure(event);else{ArchiveEntry saved=savedEmission(event);if(saved==null){if(archiveAvailable())archiveEditor(event,null);}else viewArchive(saved);}});}
   View.OnLongClickListener longPress=v->{if(event==null)return false;select(event,true);return true;};
   for(View v:new View[]{outer,line,st,qth,flag,name,freq,frequency,mode,utcTime,date,time,cd,target,gc,bell,qualityIcon})if(v!=null)v.setOnLongClickListener(longPress);
   outer.setTag(this);
  }
  void setLink(View v,String url){v.setOnClickListener(url==null?null:w->open(url));v.setClickable(url!=null);}
  void bind(Store.Event e,int position){
   event=e;boolean saved=completedTab()&&savedEmission(e)!=null;boolean enabled=kind==FUTURE&&!offsets(e).isEmpty()||saved;boolean chosen=selection.active&&selection.contains(selectionKey(e));boolean started=kind==FUTURE&&ScheduleWindow.highlighted(e.time,Instant.now());
   int fill=started?0xff153b29:chosen?ACTIVE:enabled?ACTIVE:position%2==1?PANEL:ALT;int edge=chosen?CYAN:started?0xff36a268:enabled?0xff17828e:0xff304550;
   if(fill!=rowFill){rowBackground.setColor(fill);rowFill=fill;}if(edge!=rowEdge){rowBackground.setStroke(dp(1),edge);rowEdge=edge;}
   line.setAlpha(1f);
   setTextIfChanged(st,e.station);setLink(st,archiveTab?null:StationInfo.stationUrl(e.station,false));
   String country=eventCountry(e),countryName=countryLabels.computeIfAbsent(country,k->k.isEmpty()?t("unknown"):Lang.country(k,Lang.locale(MainActivity.this)));
   setTextIfChanged(flag,StationInfo.flag(country));setTextIfChanged(name,countryName);qth.setContentDescription(countryName);
   setTextIfChanged(frequency,e.khz==0?t("scan"):Store.frequency(e).replace(" kHz",""));setTextIfChanged(mode,e.mode);setLink(freq,archiveTab?null:StationInfo.webSdr(e));
   setTextIfChanged(date,tableTime.date(e.time,archiveTab,dateOnly(e)));setTextIfChanged(time,eventTime(e));setLink(utcTime,archiveTab?null:StationInfo.stationUrl(e.station,true));
   if(archiveTab){ArchiveEntry entry=archiveEntries.get(e);if(entry==null)return;setTextIfChanged(target,entry.target.isEmpty()?"—":entry.target);setTextIfChanged(gc,"GC: "+(entry.gc.isEmpty()?"—":entry.gc));
    int state=entry.quality();qualityIcon.symbol(qualityDrawable(state),qualityColor(state));qualityIcon.describe(t(qualityKey(state))+" • "+e.station);
    bell.setVisibility(selection.active?View.VISIBLE:View.GONE);if(selection.active){bell.symbol(chosen?R.drawable.ic_check_on:R.drawable.ic_check_off,chosen?CYAN:MUTED);bell.stroke(chosen?CYAN:EDGE);bell.describe(t("selected_count")+" "+e.station);}
     View.OnClickListener preview=v->{if(selection.active)select(e,false);else viewArchive(entry);};for(View v:new View[]{outer,line,st,qth,flag,name,freq,frequency,mode,utcTime,date,time,target,gc})v.setOnClickListener(preview);return;
   }
   // Each child handles long press, so forward its normal tap explicitly as well.
   String frequencyUrl=StationInfo.webSdr(e),scheduleUrl=StationInfo.stationUrl(e.station,true);
   setLink(frequency,frequencyUrl);setLink(mode,frequencyUrl);setLink(time,scheduleUrl);setLink(date,scheduleUrl);
   View.OnClickListener details=e.desc.isEmpty()?null:v->new AlertDialog.Builder(MainActivity.this).setTitle(e.name).setMessage(e.desc).setPositiveButton("OK",null).show();
   for(View v:new View[]{outer,line,qth,flag,name}){v.setOnClickListener(details);v.setClickable(details!=null);}
   // Timer cells are display-only outside selection mode. Consume the tap so it cannot bubble to the row details handler; retain long-press selection.
   cd.setOnClickListener(v->{});
   if(completedTab()){cd.setTypeface(Typeface.MONOSPACE,Typeface.NORMAL);cd.setTextColor(MUTED);setTextIfChanged(cd,displayTimer(e,Instant.now()));}
   else{
   cd.setSingleLine(!started);cd.setMaxLines(started?2:1);cd.setHorizontallyScrolling(false);cd.setTypeface(started?Typeface.DEFAULT:Typeface.MONOSPACE,started||enabled?Typeface.BOLD:Typeface.NORMAL);cd.setTextColor(started?Color.WHITE:enabled?CYAN:MUTED);setTextIfChanged(cd,countdown(e,Instant.now()));
   }
   int symbol=selection.active?(chosen?R.drawable.ic_check_on:R.drawable.ic_check_off):completedTab()?(saved?R.drawable.ic_archive_saved:R.drawable.ic_archive):(enabled?R.drawable.ic_bell:R.drawable.ic_bell_off);
   boolean lit=selection.active?chosen:enabled;bell.symbol(symbol,lit?CYAN:MUTED);bell.describe(selection.active?t("selected_count")+" "+e.station:t(completedTab()?"archive_short":"notifications")+" "+e.station+" "+t(lit?"on":"off"));bell.stroke(lit?CYAN:EDGE);
   if(selection.active){View.OnClickListener choose=v->select(e,false);for(View v:new View[]{outer,line,st,qth,flag,name,freq,frequency,mode,utcTime,date,time,cd})v.setOnClickListener(choose);}
  }
 }
 class RowAdapter extends BaseAdapter {
  public int getCount(){return visibleEvents.size();}
  public Store.Event getItem(int position){return visibleEvents.get(position);}
  public long getItemId(int position){if(position<0||position>=getCount())return AdapterView.INVALID_ROW_ID;Store.Event e=getItem(position);ArchiveEntry entry=archiveEntries.get(e);Long id=calendarRowIds.get(e.key());return archiveTab?(entry==null?position:entry.id):(id==null?position:id);}
  @Override public boolean hasStableIds(){return true;}
  public View getView(int position,View convertView,ViewGroup parent){
   RowHolder holder=convertView!=null&&convertView.getTag() instanceof RowHolder?(RowHolder)convertView.getTag():new RowHolder();
   holder.bind(getItem(position),position);return holder.outer;
  }
 }

 }

 TextView tableLabel(String value,int max,int min,boolean bold){TextView v=label(value);v.setPadding(dp(3),0,dp(3),0);v.setGravity(Gravity.CENTER);if(bold)v.setTypeface(null,Typeface.BOLD);fit(v,max,min);v.setHorizontallyScrolling(false);v.setMaxLines(1);return v;}
 void tableHeader(LinearLayout line,String name,float w){TextView v=tableLabel(name,12,8,true);weight(line,v,w,headerHeight());}
 LinearLayout tablePair(String first,String second,int main,int sub){LinearLayout l=compact()?horizontal():vertical();l.setGravity(Gravity.CENTER);l.setPadding(dp(2),0,dp(2),0);TextView f=tableLabel(first,main,10,true);TextView s=tableLabel(second,sub,9,false);s.setTextColor(MUTED);if(compact()){weight(l,f,1.3f,dp(34));weight(l,s,1,dp(34));}else{l.addView(f,new LinearLayout.LayoutParams(-1,dp(25)));l.addView(s,new LinearLayout.LayoutParams(-1,dp(20)));}return l;}
 EditText archiveField(LinearLayout panel,String hint,String value,boolean numeric,boolean multi){
  EditText e=new EditText(this);e.setTextColor(TEXT);e.setHintTextColor(MUTED);e.setTextSize(14);e.setHint(hint);e.setText(value);
  e.setBackground(surface(BG,EDGE,7));e.setPadding(dp(9),dp(8),dp(9),dp(8));
  e.setSingleLine(!multi);
  if(multi){e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);e.setTypeface(Typeface.MONOSPACE);e.setMinLines(6);e.setMaxLines(12);e.setGravity(Gravity.TOP|Gravity.START);}
  else{e.setInputType(numeric?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(numeric?9:80)});}
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,multi?-2:dp(44));lp.setMargins(0,dp(3),0,dp(5));panel.addView(e,lp);return e;
 }
 int qualityDrawable(int state){return state==ArchiveQuality.GOOD?R.drawable.ic_quality_good:state==ArchiveQuality.WARNING?R.drawable.ic_quality_warning:state==ArchiveQuality.UNKNOWN?R.drawable.ic_quality_unknown:R.drawable.ic_quality_header;}
 int qualityColor(int state){return state==ArchiveQuality.GOOD?GOOD_COLOR:state==ArchiveQuality.WARNING?WARN_COLOR:MUTED;}
 String qualityKey(int state){return state==ArchiveQuality.GOOD?"quality_good":state==ArchiveQuality.WARNING?"quality_warning":"quality_unknown";}
 void showQuality(ArchiveEntry entry){
  MessageGroups.Result result=entry.validation();
  String info=archiveMeta(entry.event,entry.country)+"\n"+t("target")+": "+(entry.target.isEmpty()?"—":entry.target)+"\n\n"+groupSummary(result);
  if(result.checked&&result.expected<0)info+="\n"+t("quality_no_gc");
  if(result.checked)info+="\n"+t("group_format")+": "+result.width;
  info+="\n\n"+t("quality_note");
  new AlertDialog.Builder(this).setTitle(t(qualityKey(entry.quality()))).setMessage(info).setNegativeButton(t("archive_edit"),(d,w)->archiveEditor(entry.event,entry)).setPositiveButton(t("close"),null).show();
 }
 String groupSummary(MessageGroups.Result result){
  if(!result.checked)return t("group_unchecked");
  StringBuilder text=new StringBuilder(t("group_full")).append(": ").append(result.full);
  if(result.expected>=0)text.append(" / ").append(result.expected);
  if(result.incomplete>0)text.append(" • ").append(t("group_incomplete")).append(": ").append(result.incomplete);
  if(result.unknown>0)text.append(" • ").append(t("group_unknown")).append(": ").append(result.unknown);
  if(result.expected>=0&&result.expected!=result.full)text.append(" • ").append(t(result.expected>result.full?"group_missing":"group_extra")).append(": ").append(Math.abs(result.expected-result.full));
  return text.toString();
 }
 /** One controller for single and batch forms. Existing messages are not reformatted on open,
  * changing the mode is non-destructive, and formatting is limited to newly edited tokens. */
 final class GroupEditor{
  final Store.Event event;final EditText gc,body;final TextView summary;final Spinner format;
  int mode=MessageGroups.AUTO;boolean updating;int start,count;
  final Runnable deferredSummary=this::update;
  final int[] modes={MessageGroups.AUTO,3,4,5,6,MessageGroups.OFF};
  GroupEditor(LinearLayout panel,Store.Event event,EditText gc,String initial){this(panel,event,gc,initial,MessageGroups.AUTO);}
  GroupEditor(LinearLayout panel,Store.Event event,EditText gc,String initial,int initialMode){
   this.event=event;this.gc=gc;this.mode=initialMode;
   LinearLayout controls=horizontal();TextView name=label(t("group_format"));weight(controls,name,1,-2);
   format=new Spinner(MainActivity.this,Spinner.MODE_DROPDOWN);
   int auto=MessageGroups.automatic(event.station);
   String[] names={auto==0?t("group_auto_unknown"):t("group_auto")+" ("+auto+")","3","4","5","6",t("group_off")};
   ArrayAdapter<String> adapter=new ArrayAdapter<>(MainActivity.this,android.R.layout.simple_spinner_item,names);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);format.setAdapter(adapter);for(int i=0;i<modes.length;i++)if(modes[i]==initialMode){format.setSelection(i,false);break;}format.setContentDescription(t("group_format"));weight(controls,format,1.3f,dp(38));panel.addView(controls);
   body=archiveField(panel,t("message_hint"),initial,false,true);
   summary=label("");summary.setTextSize(12);panel.addView(summary);
   format.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> parent,View view,int position,long id){mode=modes[position];update();}public void onNothingSelected(AdapterView<?> parent){}});
   body.addTextChangedListener(new TextWatcher(){
    public void beforeTextChanged(CharSequence s,int a,int c,int f){}
    public void onTextChanged(CharSequence s,int a,int before,int added){if(!updating){start=a;count=added;}}
    public void afterTextChanged(Editable text){
     if(updating)return;
     // Don't alter an IME's active composing span.
     if(android.view.inputmethod.BaseInputConnection.getComposingSpanStart(text)<0&&count>0){
      int cursor=body.getSelectionEnd();if(cursor<0)cursor=text.length();
      MessageGroups.Edit edit=MessageGroups.formatEdit(text.toString(),MessageGroups.width(event.station,mode),start,count,cursor);
      if(!TextUtils.equals(text,edit.text)){
       updating=true;
       try{
        String old=text.toString();int first=0,tail=0;
        while(first<old.length()&&first<edit.text.length()&&old.charAt(first)==edit.text.charAt(first))first++;
        while(tail<old.length()-first&&tail<edit.text.length()-first&&old.charAt(old.length()-1-tail)==edit.text.charAt(edit.text.length()-1-tail))tail++;
        text.replace(first,old.length()-tail,edit.text,first,edit.text.length()-tail);
        body.setSelection(Math.max(0,Math.min(text.length(),edit.cursor)));
       }finally{updating=false;}
      }
     }
     scheduleSummary();
    }
   });
   gc.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable e){scheduleSummary();}});
   summary.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View v){}public void onViewDetachedFromWindow(View v){summary.removeCallbacks(deferredSummary);}});
   update();
  }
  MessageGroups.Result result(){return MessageGroups.inspect(event.station,mode,body.getText(),gc.getText().toString().trim());}
  void scheduleSummary(){summary.removeCallbacks(deferredSummary);if(body.length()>32768)summary.postDelayed(deferredSummary,100);else update();}
  void update(){MessageGroups.Result result=result();setTextIfChanged(summary,groupSummary(result));summary.setTextColor(result.mismatch()?0xffffcc66:MUTED);}
 }
 final class GroupWarning{
  final int index;final String title;
  GroupWarning(int index,Store.Event e,String country,String target,MessageGroups.Result result){
   this.index=index;title=archiveMeta(e,country)+" • "+t("target")+": "+(target.isEmpty()?"—":target)+"\n"+groupSummary(result);
  }
 }
 void confirmGroups(List<GroupWarning> warnings,int total,java.util.function.IntConsumer jump,Runnable save){
  if(warnings.isEmpty()){save.run();return;}
  // A ListView-backed dialog keeps even a large number of warnings scrollable.
  String[] rows=new String[warnings.size()];for(int i=0;i<rows.length;i++)rows[i]=warnings.get(i).title;
  LinearLayout panel=vertical();panel.setPadding(dp(12),dp(4),dp(12),dp(4));panel.addView(label(t("group_warning_question")));
  ListView list=new ListView(this);list.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,rows));panel.addView(list,new LinearLayout.LayoutParams(-1,dp(Math.max(72,Math.min(320,getResources().getConfiguration().screenHeightDp-220)))));
  AlertDialog warning=new AlertDialog.Builder(this).setTitle(t("group_warning")+" ("+warnings.size()+"/"+total+")").setView(panel)
   .setNegativeButton(t("group_return"),null).setPositiveButton(t("group_save_anyway"),(dialog,which)->save.run()).create();
  list.setOnItemClickListener((parent,view,which,id)->{warning.dismiss();jump.accept(warnings.get(which).index);});warning.show();
 }
 String archiveMeta(Store.Event e,String country){
  return e.station+"  "+StationInfo.flag(country)+"  "+(country.isEmpty()?t("unknown"):Lang.country(country,Lang.locale(this)))+"\n"+Store.frequency(e)+"  "+e.mode+"  •  "+TableTime.UTC.time(e.time,dateOnly(e))+" UTC  "+ARCHIVE_DATE.format(e.time);
 }
 void archiveEditor(Store.Event e,ArchiveEntry existing){
  if(!archiveAvailable())return;
  final String country=existing==null?eventCountry(e):existing.country;
  LinearLayout panel=vertical();panel.setPadding(dp(18),dp(4),dp(18),dp(8));ScrollView scroll=new ScrollView(this);scroll.addView(panel);
  TextView meta=label(archiveMeta(e,country));meta.setTextColor(MUTED);panel.addView(meta);
  LinearLayout fields=horizontal(),targets=vertical(),groups=vertical();
  targets.addView(label(t("target")));groups.addView(label(t("group_count")));
  EditText targetField=archiveField(targets,"123",existing==null?"":existing.target,false,false);
  EditText groupField=archiveField(groups,"20",existing==null?"":existing.gc,true,false);
  weight(fields,targets,1,-2);View gap=new View(this);fields.addView(gap,new LinearLayout.LayoutParams(dp(8),1));weight(fields,groups,1,-2);panel.addView(fields);
  panel.addView(label(t("message")));GroupEditor editor=new GroupEditor(panel,e,groupField,existing==null?"":existing.message,existing==null?MessageGroups.AUTO:existing.groupMode);EditText message=editor.body;
  AlertDialog d=new AlertDialog.Builder(this).setTitle(t(existing==null?"archive_add":"archive_edit")).setView(scroll).setNegativeButton(t("cancel"),null).setPositiveButton(t("save"),null).create();
  d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
   String target=targetField.getText().toString().trim(),gc=groupField.getText().toString().trim(),body=message.getText().toString();
   if(!ArchiveEntry.validCount(gc)){groupField.setError(t("invalid_gc"));return;}
   if(!archiveAvailable())return;
   List<GroupWarning> warnings=new ArrayList<>();
   MessageGroups.Result result=editor.result();if(result.mismatch())warnings.add(new GroupWarning(0,e,country,target,result));
   confirmGroups(warnings,1,index->{message.requestFocus();},()->{
    if(!archiveAvailable())return;
    try{
     if(existing==null)archiveStore.insertNewEmissions(Collections.singletonList(new ArchiveEntry(0,e,country,target,gc,body,editor.mode)));else archiveStore.update(existing.edited(target,gc,body,editor.mode));
    }catch(RuntimeException ex){Toast.makeText(this,t("archive_error"),Toast.LENGTH_LONG).show();return;}
    archiveChanged();d.dismiss();Toast.makeText(this,t(existing==null?"archive_added":"archive_saved"),Toast.LENGTH_SHORT).show();
   });
  }));
  panel.setFocusableInTouchMode(true);panel.requestFocus();d.show();if(d.getWindow()!=null)d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
 }
 void viewArchive(ArchiveEntry e){
  if(e==null)return;LinearLayout panel=vertical();panel.setPadding(dp(18),dp(5),dp(18),dp(10));
  // Wrap short messages to their natural height; cap only long content.
  ScrollView scroll=new ScrollView(this){
   @Override protected void onMeasure(int widthSpec,int heightSpec){
    int limit=Math.min(dp(360),getResources().getDisplayMetrics().heightPixels*(compact()?30:48)/100);
    if(View.MeasureSpec.getMode(heightSpec)!=View.MeasureSpec.UNSPECIFIED)limit=Math.min(limit,View.MeasureSpec.getSize(heightSpec));
    super.onMeasure(widthSpec,View.MeasureSpec.makeMeasureSpec(Math.max(0,limit),View.MeasureSpec.AT_MOST));
   }
  };scroll.addView(panel,new ScrollView.LayoutParams(-1,-2));
  panel.addView(label(archiveMeta(e.event,e.country)));panel.addView(label(t("target")+": "+(e.target.isEmpty()?"—":e.target)));panel.addView(label(t("group_count")+": "+(e.gc.isEmpty()?"—":e.gc)));
  panel.addView(label(t("message")));TextView body=label(e.message.isEmpty()?"—":e.message);body.setTypeface(Typeface.MONOSPACE);body.setTextIsSelectable(true);body.setPadding(dp(10),dp(10),dp(10),dp(10));body.setBackground(surface(BG,EDGE,7));panel.addView(body);
  LinearLayout content=vertical();
  scroll.setFillViewport(false);content.addView(scroll,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout actions=horizontal();content.addView(actions,new LinearLayout.LayoutParams(-1,-2));AlertDialog dialog=new AlertDialog.Builder(this).setTitle(e.event.station+" • "+Store.frequency(e.event)).setView(content).create();
  String[] names={"backup_export","copy","archive_edit","close"};Runnable[] handlers={()->{dialog.dismiss();exportSelected(Collections.singletonList(e));},()->copyArchiveEntries(Collections.singletonList(e)),()->{dialog.dismiss();archiveEditor(e.event,e);},dialog::dismiss};
  for(int i=0;i<names.length;i++){final Runnable handler=handlers[i];TextView b=label(t(names[i]).toUpperCase(Lang.locale(this)));b.setTextColor(CYAN);b.setGravity(Gravity.CENTER);fit(b,14,9);b.setOnClickListener(v->handler.run());b.setFocusable(true);weight(actions,b,1,dp(48));}
  TextView delete=control(t("delete").toUpperCase(Lang.locale(this)),()->{dialog.dismiss();confirmArchiveDelete(null,Collections.singletonList(e));});delete.setTextColor(0xffff6666);delete.setBackground(surface(PANEL,0xffff5555,7));delete.setFocusable(true);fit(delete,14,9);
  LinearLayout.LayoutParams deleteParams=new LinearLayout.LayoutParams(-1,dp(44));deleteParams.setMargins(dp(14),dp(3),dp(14),dp(12));content.addView(delete,deleteParams);dialog.show();
 }
 void copyEvents(List<Store.Event> entries,boolean archive){
  if(archive){List<ArchiveEntry> records=new ArrayList<>();for(Store.Event e:entries){ArchiveEntry a=archiveEntries.get(e);if(a!=null)records.add(a);}copyArchiveEntries(records);return;}
  List<String> blocks=new ArrayList<>();for(Store.Event e:entries)blocks.add(copyMetadata(e,eventCountry(e)));copyBlocks(blocks);
 }
 String copyMetadata(Store.Event e,String country){return t("station")+": "+e.station+"\nQTH: "+(country.isEmpty()?t("unknown"):Lang.country(country,Lang.locale(this)))+"\n"+t("freq")+": "+(e.khz==0?t("scan"):Store.frequency(e))+"\n"+t("mode")+": "+e.mode;}
 void copyArchiveEntries(List<ArchiveEntry> entries){List<String> blocks=new ArrayList<>();for(ArchiveEntry e:entries)blocks.add(copyMetadata(e.event,e.country)+"\n"+t("target")+": "+e.target+"\nGC: "+e.gc+"\n\n"+e.message);copyBlocks(blocks);}
 void copyBlocks(List<String> blocks){if(blocks.isEmpty())return;android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);if(clipboard==null)return;try{clipboard.setPrimaryClip(ClipData.newPlainText("Priyom",String.join("\n\n--------------------\n\n",blocks)));if(Build.VERSION.SDK_INT<33)Toast.makeText(this,t("copied"),Toast.LENGTH_SHORT).show();}catch(RuntimeException ex){Toast.makeText(this,t("copy_error"),Toast.LENGTH_LONG).show();}}
 void confirmArchiveDelete(Page page,List<ArchiveEntry> entries){
   if(entries.isEmpty()||!archiveAvailable())return;
   String message=entries.size()==1?t("archive_confirm")+"\n\n"+archiveMeta(entries.get(0).event,entries.get(0).country):t("archive_batch_confirm")+"\n\n"+t("selected_count")+": "+entries.size();
   new AlertDialog.Builder(this).setTitle(t("archive_delete")).setMessage(message).setNegativeButton(t("cancel"),null).setPositiveButton(t("delete"),(d,w)->{
    if(!archiveAvailable())return;try{archiveStore.removeAll(entries);if(page!=null)page.cancelSelection();archiveChanged();Toast.makeText(this,t("archive_deleted")+": "+entries.size(),Toast.LENGTH_SHORT).show();}
    catch(RuntimeException ex){Toast.makeText(this,t("archive_error"),Toast.LENGTH_LONG).show();}
   }).show();
  }
  void manageArchive(Page page,List<Store.Event> selected){
   if(!archiveAvailable())return;List<ArchiveEntry> entries=new ArrayList<>();for(Store.Event e:selected){ArchiveEntry a=archiveEntries.get(e);if(a!=null)entries.add(a);}
   if(entries.isEmpty())return;
   new AlertDialog.Builder(this).setTitle(t("manage_selected")+" ("+entries.size()+")").setItems(new String[]{t("archive_edit"),t("backup_export_selected"),t("delete")},(d,w)->{
    if(w==0){List<Store.Event> records=new ArrayList<>();for(ArchiveEntry a:entries)records.add(a.event);new BatchArchiveDialog(page,records,entries).show();}
    else if(w==1)exportSelected(entries);
    else confirmArchiveDelete(page,entries);
   }).setNegativeButton(t("cancel"),null).show();
  }
  void batchReminders(Page page,List<Store.Event> selected){
  if(selected.isEmpty())return;
  boolean[] checked=new boolean[OFFSETS.length];
  Set<String> common=new HashSet<>(Arrays.asList(offsets(selected.get(0)).split(",")));
  for(Store.Event e:selected)common.retainAll(Arrays.asList(offsets(e).split(",")));
  for(int i=0;i<checked.length;i++)checked[i]=common.contains(Integer.toString(OFFSETS[i]));
  new AlertDialog.Builder(this).setTitle(t("manage_selected")+" ("+selected.size()+")").setMultiChoiceItems(options(),checked,(d,i,on)->checked[i]=on)
   .setNegativeButton(t("cancel"),null).setPositiveButton(t("apply"),(d,w)->{
    StringJoiner joined=new StringJoiner(",");for(int i=0;i<checked.length;i++)if(checked[i])joined.add(Integer.toString(OFFSETS[i]));
    SharedPreferences.Editor edit=Store.prefs(this).edit();Instant now=Instant.now();String value=joined.toString();
    for(Store.Event e:selected)if(ScheduleWindow.upcoming(e.time,e.end,now))edit.putString("event:"+e.key(),value);
    edit.apply();page.selection.clear();Store.schedule(this);page.render();PriyomWidget.updateAll(this);
   }).show();
 }
 void batchArchive(Page page,List<Store.Event> selected){
  if(!archiveAvailable())return;
  List<Store.Event> pending=new ArrayList<>();for(Store.Event e:selected)if(savedEmission(e)==null)pending.add(e);
  if(pending.isEmpty()){Toast.makeText(this,t("all_archived"),Toast.LENGTH_SHORT).show();page.cancelSelection();return;}
  // Continuous scrolling appends editor cards as needed; a single transaction saves the batch.
  new BatchArchiveDialog(page,pending,null).show();
 }
 final class BatchArchiveDialog{
   static final int CHUNK=8;
   final Page page;final List<Store.Event> events;final List<ArchiveEntry> existing;final String[][] drafts;final int[] draftModes;
   final List<EditText[]> editors=new ArrayList<>();final List<GroupEditor> groupEditors=new ArrayList<>();LinearLayout cards;ScrollView scroll;AlertDialog dialog;
   BatchArchiveDialog(Page page,List<Store.Event> events,List<ArchiveEntry> existing){
    this.page=page;this.events=events;this.existing=existing;drafts=new String[events.size()][];draftModes=new int[events.size()];Arrays.fill(draftModes,MessageGroups.AUTO);
    for(int i=0;i<drafts.length;i++){ArchiveEntry a=existing==null?null:existing.get(i);drafts[i]=a==null?new String[]{"","",""}:new String[]{a.target,a.gc,a.message};if(a!=null)draftModes[i]=a.groupMode;}
   }
   void show(){
    LinearLayout panel=vertical();panel.setPadding(dp(12),dp(4),dp(12),dp(4));panel.setFocusableInTouchMode(true);
    scroll=new ScrollView(MainActivity.this);scroll.setFillViewport(true);cards=vertical();scroll.addView(cards);panel.addView(scroll,new LinearLayout.LayoutParams(-1,dp(Math.max(100,Math.min(520,getResources().getConfiguration().screenHeightDp-180)))));
    dialog=new AlertDialog.Builder(MainActivity.this).setTitle(t(existing==null?"archive_add":"archive_edit")+" ("+events.size()+")").setView(panel).setNegativeButton(t("cancel"),null).setPositiveButton(t("save_all"),null).create();
    dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(bv->save()));
    append();scroll.setOnScrollChangeListener((v,x,y,ox,oy)->{if(y>oy&&cards.getHeight()-y-scroll.getHeight()<dp(220))append();});
    panel.requestFocus();dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
   }
   void append(){
    int from=editors.size(),end=Math.min(events.size(),from+CHUNK);
    for(int i=from;i<end;i++){
     Store.Event e=events.get(i);LinearLayout card=vertical();card.setPadding(dp(8),dp(5),dp(8),dp(5));card.setBackground(surface(BG,EDGE,8));TextView meta=label(archiveMeta(e,existing==null?eventCountry(e):existing.get(i).country));meta.setTextColor(CYAN);card.addView(meta);
     LinearLayout fields=horizontal(),a=vertical(),b=vertical();a.addView(label(t("target")));b.addView(label(t("group_count")));EditText target=archiveField(a,"123",drafts[i][0],false,false),gc=archiveField(b,"20",drafts[i][1],true,false);weight(fields,a,1,-2);View gap=new View(MainActivity.this);fields.addView(gap,new LinearLayout.LayoutParams(dp(6),1));weight(fields,b,1,-2);card.addView(fields);
     card.addView(label(t("message")));GroupEditor editor=new GroupEditor(card,e,gc,drafts[i][2],draftModes[i]);groupEditors.add(editor);EditText body=editor.body;body.setMinLines(3);editors.add(new EditText[]{target,gc,body});LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(6);cards.addView(card,cp);
    }
   }
   void jumpToWarning(int index){
    if(index<cards.getChildCount()){
     View card=cards.getChildAt(index);scroll.post(()->{scroll.smoothScrollTo(0,card.getTop());});return;
    }
    // Jump to an unseen draft without allocating thousands of preceding editor views.
    Store.Event e=events.get(index);LinearLayout panel=vertical();panel.setPadding(dp(16),dp(4),dp(16),dp(8));ScrollView form=new ScrollView(MainActivity.this);form.addView(panel);
    panel.addView(label(archiveMeta(e,existing==null?eventCountry(e):existing.get(index).country)));
    LinearLayout fields=horizontal(),a=vertical(),b=vertical();a.addView(label(t("target")));b.addView(label(t("group_count")));
    EditText target=archiveField(a,"123",drafts[index][0],false,false),gc=archiveField(b,"20",drafts[index][1],true,false);weight(fields,a,1,-2);weight(fields,b,1,-2);panel.addView(fields);
    panel.addView(label(t("message")));GroupEditor editor=new GroupEditor(panel,e,gc,drafts[index][2],draftModes[index]);
    AlertDialog draft=new AlertDialog.Builder(MainActivity.this).setTitle(t("archive_edit")+" • "+e.station).setView(form).setNegativeButton(t("cancel"),null).setPositiveButton(t("apply"),null).create();
    draft.setOnShowListener(v->draft.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button->{
     String count=gc.getText().toString().trim();if(!ArchiveEntry.validCount(count)){gc.setError(t("invalid_gc"));return;}
     drafts[index][0]=target.getText().toString().trim();drafts[index][1]=count;drafts[index][2]=editor.body.getText().toString();draftModes[index]=editor.mode;draft.dismiss();
    }));
    panel.setFocusableInTouchMode(true);panel.requestFocus();draft.show();if(draft.getWindow()!=null)draft.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
   }
   boolean capture(){
    for(int i=0;i<editors.size();i++){EditText[] fields=editors.get(i);String count=fields[1].getText().toString().trim();if(!ArchiveEntry.validCount(count)){fields[1].setError(t("invalid_gc"));fields[1].requestFocus();return false;}drafts[i][0]=fields[0].getText().toString().trim();drafts[i][1]=count;drafts[i][2]=fields[2].getText().toString();draftModes[i]=groupEditors.get(i).mode;}
    return true;
   }
   void save(){
    if(!capture()||!archiveAvailable())return;
    List<ArchiveEntry> records=new ArrayList<>();for(int i=0;i<events.size();i++){Store.Event e=events.get(i);if(existing!=null){ArchiveEntry a=existing.get(i);if(!a.target.equals(drafts[i][0])||!a.gc.equals(drafts[i][1])||!a.message.equals(drafts[i][2])||a.groupMode!=draftModes[i])records.add(a.edited(drafts[i][0],drafts[i][1],drafts[i][2],draftModes[i]));}else if(savedEmission(e)==null)records.add(new ArchiveEntry(0,e,eventCountry(e),drafts[i][0],drafts[i][1],drafts[i][2],draftModes[i]));}
    List<GroupWarning> warnings=new ArrayList<>();
    for(int i=0;i<events.size();i++){
     Store.Event e=events.get(i);if(existing==null&&savedEmission(e)!=null)continue;
     MessageGroups.Result result=MessageGroups.inspect(e.station,draftModes[i],drafts[i][2],drafts[i][1]);
     if(result.mismatch())warnings.add(new GroupWarning(i,e,existing==null?eventCountry(e):existing.get(i).country,drafts[i][0],result));
    }
    confirmGroups(warnings,events.size(),this::jumpToWarning,()->{
     if(!archiveAvailable())return;
     try{int count;if(existing==null)count=archiveStore.insertNewEmissions(records);else{archiveStore.updateAll(records);count=records.size();}page.cancelSelection();archiveChanged();dialog.dismiss();Toast.makeText(MainActivity.this,t(existing==null?"archive_added":"archive_saved")+": "+count,Toast.LENGTH_SHORT).show();}
     catch(RuntimeException ex){Toast.makeText(MainActivity.this,t("archive_error"),Toast.LENGTH_LONG).show();}
    });
   }
  }
  void showExactAlarmHelp(boolean manual){
  if(Build.VERSION.SDK_INT<31||Store.allowed(this)||!Store.globalEnabled(this)){exactNoticeShown=false;return;}
  if(!manual){if(!busy&&!exactNoticeShown&&active){exactNoticeShown=true;Toast.makeText(this,t("permission"),Toast.LENGTH_LONG).show();}return;}
  new AlertDialog.Builder(this).setMessage(t("permission")).setNegativeButton(t("cancel"),null)
   .setPositiveButton(t("apply"),(d,w)->{try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(ActivityNotFoundException ignored){}}).show();
 }
 void link(TextView v,String url){if(url!=null)v.setOnClickListener(w->open(url));}
 static final int[] OFFSETS={60,30,15,5,0};
 String[] options(){return new String[]{t("before60"),t("before30"),t("before15"),t("before5"),t("start")};}
 void configure(Store.Event e){
  String[] scopes={t("event"),t("allstation")+" "+Store.station(e)};
  new AlertDialog.Builder(this).setTitle(t("notifications")+" – "+e.station).setItems(scopes,(d,w)->{
   String key=w==0?"event:"+e.key():"station:"+Store.station(e);
   android.content.SharedPreferences p=Store.prefs(this);
   String old=p.getString(key,w==0?p.getString("station:"+Store.station(e),""):"");
   Set<String> selected=new HashSet<>();for(String s:old.split(","))selected.add(s.trim());
   boolean[] checked=new boolean[OFFSETS.length];
   for(int i=0;i<checked.length;i++)checked[i]=selected.contains(String.valueOf(OFFSETS[i]));
   new AlertDialog.Builder(this).setTitle(scopes[w]).setMultiChoiceItems(options(),checked,(dialog,i,on)->checked[i]=on)
    .setNegativeButton(t("cancel"),null).setPositiveButton(t("save"),(dialog,which)->{
     StringJoiner value=new StringJoiner(",");for(int i=0;i<checked.length;i++)if(checked[i])value.add(String.valueOf(OFFSETS[i]));
     android.content.SharedPreferences.Editor edit=p.edit().putString(key,value.toString());
     if(w==1){for(String k:p.getAll().keySet())if(k.startsWith("event:"+e.station+"|"))edit.remove(k);}
     edit.apply();
     Store.schedule(this);pages[FUTURE].render();PriyomWidget.updateAll(this);
    }).show();
  }).setNegativeButton(t("cancel"),null).show();
 }
}
