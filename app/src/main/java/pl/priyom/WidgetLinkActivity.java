package pl.priyom;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
/** Explicit, non-exported router for collection PendingIntent fill-in actions. */
public class WidgetLinkActivity extends Activity {
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);String url=getIntent().getStringExtra("widget_url");boolean opened=false;
  if(url!=null&&!url.isEmpty()){
   Uri uri=Uri.parse(url);String host=uri.getHost(),scheme=uri.getScheme();
   if(("https".equals(scheme)&&"priyom.org".equals(host))||("http".equals(scheme)&&"websdr.ewi.utwente.nl".equals(host))){
    try{startActivity(new Intent(Intent.ACTION_VIEW,uri));opened=true;}catch(ActivityNotFoundException ignored){}
   }
  }
  if(!opened)startActivity(new Intent(this,MainActivity.class).putExtra("widget_open",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
  finish();
 }
}
