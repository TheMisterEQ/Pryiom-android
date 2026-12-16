package pl.priyom;
import android.app.job.*;
import android.widget.Toast;
/** User-triggered work can finish even when the main activity is not open. */
public class WidgetRefreshJob extends JobService {
 private JobParameters current;
 @Override public boolean onStartJob(JobParameters params){
  current=params;CalendarRefresh.request(this,success->{if(current!=params)return;current=null;
   if(!success)Toast.makeText(this,Lang.get(this,"error")+CalendarRefresh.errorDetail()+(Store.prefs(this).contains("calendar_json")?" • "+Lang.get(this,"cached"):""),Toast.LENGTH_LONG).show();
   jobFinished(params,false);
  });return true;
 }
 @Override public boolean onStopJob(JobParameters params){if(current==params)current=null;return false;}
}
