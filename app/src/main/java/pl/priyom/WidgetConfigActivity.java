package pl.priyom;
import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
/** Per-widget appearance only; schedule and functional preferences are shared. */
public class WidgetConfigActivity extends Activity {
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);int id=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
  Intent result=new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);setResult(RESULT_CANCELED,result);
  if(id==AppWidgetManager.INVALID_APPWIDGET_ID){finish();return;}
  int pad=(int)(18*getResources().getDisplayMetrics().density+.5f);
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(pad,pad,pad,pad);
  TextView label=new TextView(this);SeekBar opacity=new SeekBar(this);opacity.setMax(4);opacity.setProgress(Store.prefs(this).getInt(PriyomWidget.opacityKey(id),4));
  label.setText(Lang.get(this,"widget_opacity")+": "+opacity.getProgress()*25+"%");panel.addView(label);panel.addView(opacity);
  opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int progress,boolean user){label.setText(Lang.get(WidgetConfigActivity.this,"widget_opacity")+": "+progress*25+"%");}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
  new AlertDialog.Builder(this).setTitle("Priyom").setView(panel).setNegativeButton(Lang.get(this,"cancel"),(d,w)->finish()).setOnCancelListener(d->finish()).setPositiveButton(Lang.get(this,"apply"),(d,w)->{Store.prefs(this).edit().putInt(PriyomWidget.opacityKey(id),opacity.getProgress()).apply();PriyomWidget.updateAll(this);setResult(RESULT_OK,result);finish();}).show();
 }
}
