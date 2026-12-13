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
 static final Pattern ID=Pattern.compile("(?:[A-Z][A-Z0-9]*\\d[A-Z0-9]*|X[A-Z]{1,3})",Pattern.CASE_INSENSITIVE);
 static final Map<String,String> CODES=new ConcurrentHashMap<>();
 static {
  String[] pairs={"Poland:PL","Russia:RU","Ukraine:UA","United States:US","United Kingdom:GB","United Kingdom(?):GB","Czechia:CZ","Germany:DE","Austria:AT","Romania:RO","Taiwan:TW","China:CN","North Korea:KP","South Korea:KR","Vietnam:VN","Egypt:EG","Cuba:CU","Israel:IL","Bulgaria:BG","Sweden:SE","France:FR","Spain:ES","Italy:IT","Belarus:BY","Serbia:RS","Czech Republic:CZ","Moldova:MD","Hungary:HU","Australia:AU","Canada:CA","Iran:IR","India:IN","Turkey:TR","Japan:JP","Slovakia:SK","Lithuania:LT","Latvia:LV","Estonia:EE"};
  for(String p:pairs){String[] s=p.split(":");CODES.put(s[0],s[1]);}
  for(String iso:Locale.getISOCountries())CODES.putIfAbsent(new Locale("",iso).getDisplayCountry(Locale.ENGLISH),iso);
 }
 static String code(String country){return country==null?"":CODES.getOrDefault(country.replaceAll("\\s*\\(\\?\\)$",""),"");}
 static String flag(String country){String c=code(country);if(c.length()!=2)return "–";return new String(Character.toChars(0x1f1e6+c.charAt(0)-'A'))+new String(Character.toChars(0x1f1e6+c.charAt(1)-'A'));}
 static Map<String,String> cached(Context c){Map<String,String> out=new HashMap<>();try{JSONObject j=new JSONObject(Store.prefs(c).getString("qth_json","{}"));Iterator<String> keys=j.keys();while(keys.hasNext()){String k=keys.next();out.put(k.toUpperCase(Locale.ROOT),j.getString(k));}}catch(Exception ignored){}return out;}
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

 static String countryName(String raw){
  if(raw==null)return "";
  String s=raw.trim().replaceFirst("[*\\s]+$","");
  if(s.isEmpty()||s.equals("?")||s.equalsIgnoreCase("unknown"))return "";
  String plain=s.replaceFirst("\\s*\\(\\?\\)$","").trim();
  for(String name:CODES.keySet())if(name.equalsIgnoreCase(plain))return name+(s.endsWith("(?)")&&!name.endsWith("(?)")?" (?)":"");
  for(String iso:Locale.getISOCountries()){
   String name=new Locale("",iso).getDisplayCountry(Locale.ENGLISH);
   if(name.equalsIgnoreCase(plain)){CODES.putIfAbsent(name,iso);return name+(s.endsWith("(?)")?" (?)":"");}
  }
  return "";
 }
 static final Pattern SPAN=Pattern.compile("(?i)\\b(rowspan|colspan)\\s*=\\s*[\"']?(\\d+)");
 static final Pattern RAW_CELL=Pattern.compile("(?is)<t[dh]\\b([^>]*)>(.*?)</t[dh]\\s*>");
 static final Pattern TOKEN=Pattern.compile("(?i)\\b(?:[A-Z][A-Z0-9]*\\d[A-Z0-9]*|X[A-Z]{1,3})\\b");
 static String key(String id){return id.toUpperCase(Locale.ROOT);}
 static final class Carry {final String text;int left;Carry(String text,int left){this.text=text;this.left=left;}}
 // Expand merged HTML cells before reading the logical country column.
 static List<List<String>> logicalRows(String table){
  List<List<String>> result=new ArrayList<>();Map<Integer,Carry> spans=new HashMap<>();
  Matcher rm=ROW.matcher(table);
  while(rm.find()){
   Map<Integer,String> values=new TreeMap<>();Iterator<Map.Entry<Integer,Carry>> it=spans.entrySet().iterator();
   while(it.hasNext()){Map.Entry<Integer,Carry> entry=it.next();Carry c=entry.getValue();values.put(entry.getKey(),c.text);if(--c.left<=0)it.remove();}
   Matcher cells=RAW_CELL.matcher(rm.group(1));int pos=0;
   while(cells.find()){
    while(values.containsKey(pos))pos++;
    int rs=1,cs=1;Matcher span=SPAN.matcher(cells.group(1));while(span.find()){int n;try{n=Math.max(1,Math.min(64,Integer.parseInt(span.group(2))));}catch(Exception ex){n=1;}if(span.group(1).equalsIgnoreCase("rowspan"))rs=n;else cs=n;}
    String value=clean(cells.group(2));
    for(int i=0;i<cs;i++){int index=pos+i;values.put(index,value);if(rs>1)spans.put(index,new Carry(value,rs-1));}
    pos+=cs;
   }
   if(values.isEmpty())continue;List<String> row=new ArrayList<>();for(int i=0;i<=Collections.max(values.keySet());i++)row.add(values.getOrDefault(i,""));result.add(row);
  }
  return result;
 }
 static void ids(Map<String,String> out,String field,String country,boolean replace){
  Matcher m=TOKEN.matcher(field);while(m.find()){String id=key(m.group());if(replace)out.put(id,country);else out.putIfAbsent(id,country);}
 }
 static Map<String,String> parse(String html,boolean operators){
  Map<String,String> out=new LinkedHashMap<>();
  Matcher tables=TABLE.matcher(html);
  while(tables.find()){
   List<List<String>> rows=logicalRows(tables.group(1));int ci=-1,headerIndex=-1;
   for(int r=0;r<rows.size();r++){List<String> row=rows.get(r);if(row.isEmpty())continue;String first=row.get(0);if(!first.equalsIgnoreCase(operators?"Operator":"ID"))continue;for(int i=1;i<row.size();i++)if(row.get(i).equalsIgnoreCase("Country")){ci=i;headerIndex=r;break;}if(ci>=0)break;}
   if(ci<1||ci>4)continue;String previous="";
   for(int r=headerIndex+1;r<rows.size();r++){
    List<String> row=rows.get(r);if(row.size()<=ci)continue;
    String raw=row.get(ci);String country=raw.equals("^")?previous:countryName(raw);previous=country;if(country.isEmpty())continue;
    if(!operators){String station=row.get(0).trim();if(ID.matcher(station).matches())out.put(key(station),country);else if(station.contains(",")||station.contains("/"))ids(out,station,country,true);}
    else for(int i=ci+1;i<row.size();i++)ids(out,row.get(i),country,false);
   }
  }
  return out;
 }
 static String html(String url){
  HttpURLConnection c=null;
  try{
   c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(7000);c.setRequestProperty("User-Agent","PriyomPlus-Android/1.4.4");
   if(c.getResponseCode()!=200)return "";
   try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>2*1024*1024)return "";}return out.toString("UTF-8");
   }
  }catch(Exception ignored){return "";}finally{if(c!=null)c.disconnect();}
 }
 static String locationCountry(String html){
  // Read only the Location/Country row of a station's own information table.
  Matcher tables=TABLE.matcher(html);while(tables.find())for(List<String> row:logicalRows(tables.group(1))){
   if(row.size()<2||!(row.get(0).equalsIgnoreCase("Location")||row.get(0).equalsIgnoreCase("Country")))continue;
   String value=row.get(1);String direct=countryName(value);if(!direct.isEmpty())return direct;
   Set<String> names=new LinkedHashSet<>(CODES.keySet());for(String iso:Locale.getISOCountries())names.add(new Locale("",iso).getDisplayCountry(Locale.ENGLISH));
   List<String> ordered=new ArrayList<>(names);ordered.sort(Comparator.comparingInt(String::length).reversed());
   Set<String> hits=new LinkedHashSet<>();String remaining=value;for(String name:ordered){Pattern p=Pattern.compile("(?i)(?<![\\p{L}])"+Pattern.quote(name)+"(?![\\p{L}])");if(p.matcher(remaining).find()){String known=countryName(name);if(!known.isEmpty())hits.add(known);remaining=p.matcher(remaining).replaceAll(" ");}}
   if(hits.size()==1)return hits.iterator().next();
  }return "";
 }
 static Map<String,String> variants(String html){
  Map<String,String> out=new LinkedHashMap<>();String country=locationCountry(html);if(country.isEmpty())return out;
  Matcher tables=TABLE.matcher(html);while(tables.find()){
   List<List<String>> rows=logicalRows(tables.group(1));boolean variant=false;
   for(List<String> row:rows){if(row.isEmpty())continue;String first=row.get(0);if(first.equalsIgnoreCase("Variant")){variant=true;continue;}if(variant&&ID.matcher(first).matches())out.put(key(first),country);}
  }return out;
 }
 // Verified fallback for explicitly documented variants, not a generic prefix guess.
 // https://priyom.org/number-stations/slavic/s11a
 // https://priyom.org/number-stations/operators/polish-11/digital-modes
 // https://priyom.org/number-stations/digital/
 static Map<String,String> verified(){
  Map<String,String> out=new LinkedHashMap<>();
  for(String id:new String[]{"S11A","F03F","F03I","F03J","F03L","P03E","P03F","P03G","P03H","P03I","P03J","P03K","P03L"})out.put(id,"Poland");
  out.put("F06A","Russia");return out;
 }
 static Map<String,String> page(String name){return parse(html(BASE+name),name.equals("operators"));}
 static Map<String,String> download(Set<String> stations,Map<String,String> cached){
  ExecutorService pool=Executors.newFixedThreadPool(6);Map<String,String> out=new LinkedHashMap<>();
  try{
   List<Future<Map<String,String>>> jobs=new ArrayList<>();for(String p:PAGES)jobs.add(pool.submit(()->page(p)));
   Future<Map<String,String>> polish=pool.submit(()->variants(html(BASE+"operators/polish-11/digital-modes")));
   for(int i=0;i<jobs.size();i++)try{Map<String,String> values=jobs.get(i).get(20,TimeUnit.SECONDS);if(i==PAGES.length-1){for(Map.Entry<String,String> e:values.entrySet())out.putIfAbsent(e.getKey(),e.getValue());}else out.putAll(values);}catch(Exception ignored){}
   try{out.putAll(polish.get(20,TimeUnit.SECONDS));}catch(Exception ignored){}
   for(Map.Entry<String,String> e:verified().entrySet())out.putIfAbsent(e.getKey(),e.getValue());
   Map<String,Future<String>> detail=new LinkedHashMap<>();
   for(String station:stations){String id=key(station);if(out.containsKey(id)||cached.containsKey(id))continue;String url=stationUrl(id,false);if(url!=null&&detail.size()<32)detail.put(id,pool.submit(()->locationCountry(html(url))));}
   long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(25);
   for(Map.Entry<String,Future<String>> item:detail.entrySet())try{long left=deadline-System.nanoTime();if(left<=0&&!item.getValue().isDone())continue;String value=item.getValue().get(Math.max(0,left),TimeUnit.NANOSECONDS);if(!value.isEmpty())out.put(item.getKey(),value);}catch(Exception ignored){}
  }finally{pool.shutdownNow();}
  return out;
 }
}
