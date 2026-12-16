package pl.priyom; import android.content.*; public class BootReceiver extends BroadcastReceiver {public void onReceive(Context c,Intent i){Store.schedule(c);PriyomWidget.updateAll(c);}}
