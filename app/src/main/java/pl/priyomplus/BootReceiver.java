package pl.priyomplus; import android.content.*; public class BootReceiver extends BroadcastReceiver {public void onReceive(Context c,Intent i){Store.schedule(c);}}
