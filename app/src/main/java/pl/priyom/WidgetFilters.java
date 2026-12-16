package pl.priyom;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;
import java.util.regex.*;
import org.json.JSONObject;
/** Persist the Upcoming filters so every host uses the same schedule view. */
final class WidgetFilters {
 static final String KEY="widget_upcoming_filters";
 final String query,station,country,mode,min,max,from,to;
 final int status;
 final List<Query> terms;
 private interface Query{boolean test(Store.Event event,String time,java.util.function.Supplier<String> hay);}
 WidgetFilters(String queryValue,String stationValue,String countryValue,String modeValue,String minValue,String maxValue,String fromValue,String toValue,int statusValue){
  query=queryValue;station=stationValue;country=countryValue;mode=modeValue;min=minValue;max=maxValue;from=fromValue;to=toValue;status=statusValue;
  terms=new ArrayList<>();
  for(String raw:MainActivity.normalize(query).split(",")){
   String q=raw.trim();if(q.isEmpty())continue;Matcher fr=MainActivity.FREQ_RANGE.matcher(q),hr=MainActivity.TIME_RANGE.matcher(q);
   if(fr.matches()){double x=Double.parseDouble(fr.group(1)),y=Double.parseDouble(fr.group(2)),lo=Math.min(x,y),hi=Math.max(x,y);terms.add((e,t,hay)->e.khz>0&&e.khz>=lo&&e.khz<=hi);}
   else if(hr.matches()){String lo=hr.group(1),hi=hr.group(2);terms.add((e,t,hay)->TableTime.inRange(t,lo,hi));}
   else terms.add((e,t,hay)->hay.get().contains(q));
  }
 }
 static WidgetFilters load(Context c){
  try{JSONObject j=new JSONObject(Store.prefs(c).getString(KEY,"{}"));return new WidgetFilters(j.optString("query"),j.optString("station"),j.optString("country"),j.optString("mode"),j.optString("min"),j.optString("max"),j.optString("from"),j.optString("to"),j.optInt("status",0));}
  catch(Exception ignored){return new WidgetFilters("","","","","","","","",0);}
 }
 static boolean save(Context c,WidgetFilters f){
  try{JSONObject j=new JSONObject();j.put("query",f.query);j.put("station",f.station);j.put("country",f.country);j.put("mode",f.mode);j.put("min",f.min);j.put("max",f.max);j.put("from",f.from);j.put("to",f.to);j.put("status",f.status);String value=j.toString();SharedPreferences p=Store.prefs(c);if(value.equals(p.getString(KEY,"")))return false;p.edit().putString(KEY,value).apply();return true;}catch(Exception ignored){return false;}
 }
 boolean matches(Store.Event e,String qth,boolean hasReminder,TableTime table){
  if(!station.isEmpty()&&!station.equals(e.station)||!country.isEmpty()&&!country.equals(qth)||!mode.isEmpty()&&!mode.equals(e.mode)||!StatusFilter.matches(status,hasReminder))return false;
  try{if(!min.isEmpty()&&(e.khz<=0||e.khz<Double.parseDouble(min))||!max.isEmpty()&&(e.khz<=0||e.khz>Double.parseDouble(max)))return false;}catch(NumberFormatException ignored){return false;}
  String time=table.time(e.time,false);if(!TableTime.inRange(time,from,to))return false;
  final String[] hay={null};
  for(Query q:terms)if(!q.test(e,time,()->{if(hay[0]==null)hay[0]=MainActivity.normalize(e.station+" "+Store.frequency(e)+" "+e.mode+" "+e.desc+" "+Lang.aliases(qth)+" "+time+" "+table.searchDate(e.time,false));return hay[0];}))return false;
  return true;
 }
 static boolean hasReminder(Context c,Store.Event e){SharedPreferences p=Store.prefs(c);return !p.getString("event:"+e.key(),p.getString("station:"+Store.station(e),"")).isEmpty();}
}
