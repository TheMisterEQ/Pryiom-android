package pl.priyom;

import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;
import android.util.Log;

/** Explicitly enabled experiment. The launcher gets plain text, not ticking row views. */
public final class WidgetLiveService extends Service {
 static volatile boolean running;
 private static final String STOP="pl.priyom.widget.LIVE_STOP";
 private static final String CHANNEL="priyom_widget_live";
 private static final int NOTICE=18501;
 private HandlerThread thread;
 private Handler worker;
 private boolean registered;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final Runnable tick=new Runnable(){
  @Override public void run(){
   Handler h=worker;
   if(!running||h==null)return;
   h.removeCallbacks(this);
   PowerManager power=getSystemService(PowerManager.class);
   KeyguardManager lock=getSystemService(KeyguardManager.class);
   if(power==null||!power.isInteractive()||(lock!=null&&lock.isKeyguardLocked()))return;
   try{
    int[] ids=PriyomWidget.ids(WidgetLiveService.this);
    if(ids.length==0){main.post(()->stopSelf());return;}
    // A worker-thread call avoids a queue of asynchronous adapter conversions
    // on newer Android versions. A slow host skips ticks instead of accumulating work.
    AppWidgetManager.getInstance(WidgetLiveService.this)
     .notifyAppWidgetViewDataChanged(ids,R.id.widget_list);
   }catch(RuntimeException ex){Log.w("PriyomLive","Widget refresh failed",ex);main.post(()->stopSelf());return;}
   if(running){
    long now=System.currentTimeMillis();
    long delay=1000-Math.floorMod(now,1000L)+15;
    h.postDelayed(this,delay);
   }
  }
 };
 private final BroadcastReceiver screen=new BroadcastReceiver(){
  @Override public void onReceive(Context c,Intent intent){
   Handler h=worker;if(h==null)return;
   h.removeCallbacks(tick);
   if(!Intent.ACTION_SCREEN_OFF.equals(intent.getAction()))h.postDelayed(tick,120);
  }
 };
 @Override public IBinder onBind(Intent intent){return null;}
 @Override public int onStartCommand(Intent intent,int flags,int startId){
  if(intent!=null&&STOP.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
  if(running)return START_NOT_STICKY;
  if(PriyomWidget.ids(this).length==0){stopSelf();return START_NOT_STICKY;}
  try{
   NotificationManager manager=getSystemService(NotificationManager.class);
   NotificationChannel channel=new NotificationChannel(CHANNEL,Lang.get(this,"live_title"),NotificationManager.IMPORTANCE_LOW);
   channel.setShowBadge(false);manager.createNotificationChannel(channel);
   PendingIntent stop=PendingIntent.getService(this,185,new Intent(this,WidgetLiveService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
   Notification notification=new Notification.Builder(this,CHANNEL)
     .setSmallIcon(R.drawable.ic_widget_refresh)
     .setContentTitle(Lang.get(this,"live_title"))
     .setContentText(Lang.get(this,"live_info"))
     .setContentIntent(PriyomWidget.open(this))
     .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
     .addAction(new Notification.Action.Builder(null,Lang.get(this,"live_stop"),stop).build())
     .build();
   if(Build.VERSION.SDK_INT>=34)startForeground(NOTICE,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
   else startForeground(NOTICE,notification);
   thread=new HandlerThread("Priyom-widget-seconds");thread.start();worker=new Handler(thread.getLooper());
   IntentFilter filter=new IntentFilter();filter.addAction(Intent.ACTION_SCREEN_ON);filter.addAction(Intent.ACTION_SCREEN_OFF);filter.addAction(Intent.ACTION_USER_PRESENT);
   if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screen,filter);
   registered=true;running=true;
   PriyomWidget.updateAll(this);worker.post(tick);
  }catch(RuntimeException ex){Log.w("PriyomLive","Unable to start",ex);android.widget.Toast.makeText(this,Lang.get(this,"live_failed"),android.widget.Toast.LENGTH_LONG).show();stopSelf();}
  return START_NOT_STICKY;
 }
 @Override public void onDestroy(){
  boolean wasRunning=running;running=false;
  Handler h=worker;if(h!=null)h.removeCallbacksAndMessages(null);
  if(thread!=null)thread.quitSafely();worker=null;thread=null;
  if(registered){unregisterReceiver(screen);registered=false;}
  stopForeground(STOP_FOREGROUND_REMOVE);
  if(wasRunning&&PriyomWidget.ids(this).length>0)PriyomWidget.updateAll(this);
  super.onDestroy();
 }
}
