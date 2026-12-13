package pl.priyomplus;

import android.content.Context;
import android.text.Html;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import org.json.JSONObject;

/** Country metadata uses the same Priyom catalogue and operator fallback as the SDR++ plugin. */
final class StationInfo {
 static final String BASE="https://priyom.org/number-stations/";
 static final String[] PAGES={"english","german","slavic","other","morse","digital","operators"};
 static final Pattern TABLE=Pattern.compile("(?is)<table\\b[^>]*>(.*?)</table\\s*>");
 static final Pattern ROW=Pattern.compile("(?is)<tr\\b[^>]*>(.*?)</tr\\s*>");
 static final Pattern CELL=Pattern.compile("(?is)<t[dh]\\b[^>]*>(.*?)</t[dh]\\s*>");
 static final Pattern ID=Pattern.compile("(?:[A-Z][A-Z0-9]*\\d[A-Z0-9]*|X[A-Z]{1,3})");
 static final Map<String,String> CODES=new HashMap<>();
 static {
  String[] pairs={"Poland:PL","Russia:RU","Ukraine:UA","United States:US","United Kingdom:GB","United Kingdom(?):GB","Czechia:CZ","Germany:DE","Austria:AT","Romania:RO","Taiwan:TW","China:CN","North Korea:KP","South Korea:KR","Vietnam:VN","Egypt:EG","Cuba:CU","Israel:IL","Bulgaria:BG","Sweden:SE","France:FR","Spain:ES","Italy:IT","Belarus:BY","Serbia:RS","Czech Republic:CZ","Moldova:MD","Hungary:HU","Australia:AU","Canada:CA","Iran:IR","India:IN","Turkey:TR","Japan:JP","Slovakia:SK","Lithuania:LT","Latvia:LV","Estonia:EE"};
  for(String p:pairs){String[] s=p.split(":");CODES.put(s[0],s[1]);}
 }
 static String code(String country){return country==null?"":CODES.getOrDefault(country,"");}
 static String flag(String country){String c=code(country);if(c.length()!=2)return "–";return new String(Character.toChars(0x1f1e6+c.charAt(0)-'A'))+new String(Character.toChars(0x1f1e6+c.charAt(1)-'A'));}
 static Map<String,String> cached(Context c){Map<String,String> out=new HashMap<>();try{JSONObject j=new JSONObject(Store.prefs(c).getString("qth_json","{}"));Iterator<String> keys=j.keys();while(keys.hasNext()){String k=keys.next();out.put(k,j.getString(k));}}catch(Exception ignored){}return out;}
 static void save(Context c,Map<String,String> values){Store.prefs(c).edit().putString("qth_json",new JSONObject(values).toString()).apply();}
 static String stationUrl(String station,boolean schedule){
  if(!station.matches("[A-Za-z0-9]{1,22}"))return null;
  String id=station.toLowerCase(Locale.ROOT), path;
  if(id.startsWith("f03")||id.startsWith("p03"))path="operators/polish-11/digital-modes";
  else{String cat;switch(id.charAt(0)){case 'e':cat="english";break;case 'g':cat="german";break;case 's':cat="slavic";break;case 'v':cat="other";break;case 'm':cat="morse";break;default:cat="digital";}path=cat+"/"+id;}
  return BASE+path+(schedule?"/schedule":"");
 }
 static String webSdr(Store.Event e){
  if(e.khz<=0)return null;
  String mode=e.mode.toLowerCase(Locale.ROOT);
  if(!Arrays.asList("usb","lsb","cw","am","fm").contains(mode))return null;
  String f=java.math.BigDecimal.valueOf(e.khz).stripTrailingZeros().toPlainString();
  return "http://websdr.ewi.utwente.nl:8901/?tune="+f+mode;
 }
 static String clean(String s){return Html.fromHtml(s.replaceAll("(?i)<br\\s*/?>"," "),Html.FROM_HTML_MODE_LEGACY).toString().replace('\u00a0',' ').replaceAll("\\s+"," ").trim();}
 static boolean valid(String country){return !country.equalsIgnoreCase("unknown")&&country.matches("[A-Za-z][A-Za-z '\\-()?*]{2,}")&&country.matches(".*[a-z].*");}
 static List<String> cells(String row){List<String> l=new ArrayList<>();Matcher m=CELL.matcher(row);while(m.find())l.add(clean(m.group(1)));return l;}
 static Map<String,String> parse(String html,boolean operators){
  Map<String,String> out=new LinkedHashMap<>();
  Matcher tables=TABLE.matcher(html);
  while(tables.find()){
   Matcher rows=ROW.matcher(tables.group(1));if(!rows.find())continue;
   List<String> header=cells(rows.group(1));int ci=-1;
   for(int i=0;i<header.size();i++)if(header.get(i).equalsIgnoreCase("Country")){ci=i;break;}
   if(ci<1||ci>4||(operators&&ci!=1))continue;
   while(rows.find()){
    List<String> row=cells(rows.group(1));if(row.size()<=ci)continue;
    String country=row.get(ci).replaceFirst("[*\\s]+$","");if(!valid(country))continue;
    if(!operators){String station=row.get(0);if(ID.matcher(station).matches())out.put(station,country);}
    else for(int i=2;i<=3&&i<row.size();i++){Matcher ids=Pattern.compile("[A-Z][A-Z0-9]*").matcher(row.get(i));while(ids.find())if(ID.matcher(ids.group()).matches())out.putIfAbsent(ids.group(),country);}
   }
  }
  return out;
 }
 static Map<String,String> page(String name){
  HttpURLConnection c=null;
  try{
   c=(HttpURLConnection)new URL(BASE+name).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(7000);c.setRequestProperty("User-Agent","PriyomPlus-Android/1.3");
   if(c.getResponseCode()!=200)return Collections.emptyMap();
   try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>1024*1024)return Collections.emptyMap();}
    return parse(out.toString("UTF-8"),name.equals("operators"));
   }
  }catch(Exception ignored){return Collections.emptyMap();}finally{if(c!=null)c.disconnect();}
 }
 static Map<String,String> download(){
  ExecutorService pool=Executors.newFixedThreadPool(PAGES.length);Map<String,String> out=new LinkedHashMap<>();
  try{List<Future<Map<String,String>>> jobs=new ArrayList<>();for(String p:PAGES)jobs.add(pool.submit(()->page(p)));
   for(int i=0;i<jobs.size();i++)try{Map<String,String> values=jobs.get(i).get(16,TimeUnit.SECONDS);if(i==PAGES.length-1){for(Map.Entry<String,String> e:values.entrySet())out.putIfAbsent(e.getKey(),e.getValue());}else out.putAll(values);}catch(Exception ignored){}
  }finally{pool.shutdownNow();}
  return out;
 }
}
