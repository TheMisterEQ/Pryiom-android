package pl.priyom;

import android.content.Context;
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
 static final Map<String,String> CODES=new HashMap<>();
 static final Map<String,String> NAMES=new HashMap<>();
 static final Map<String,String> FLAGS=new ConcurrentHashMap<>();
 static {
  String[] pairs={"Poland:PL","Russia:RU","Ukraine:UA","United States:US","United Kingdom:GB","United Kingdom(?):GB","Czechia:CZ","Germany:DE","Austria:AT","Romania:RO","Taiwan:TW","China:CN","North Korea:KP","South Korea:KR","Vietnam:VN","Egypt:EG","Cuba:CU","Israel:IL","Bulgaria:BG","Sweden:SE","France:FR","Spain:ES","Italy:IT","Belarus:BY","Serbia:RS","Czech Republic:CZ","Moldova:MD","Hungary:HU","Australia:AU","Canada:CA","Iran:IR","India:IN","Turkey:TR","Japan:JP","Slovakia:SK","Lithuania:LT","Latvia:LV","Estonia:EE"};
  for(String p:pairs){String[] s=p.split(":");CODES.put(s[0],s[1]);}
  for(String iso:Locale.getISOCountries())CODES.putIfAbsent(new Locale("",iso).getDisplayCountry(Locale.ENGLISH),iso);
  for(String name:CODES.keySet())NAMES.put(name.toLowerCase(Locale.ROOT),name);
  NAMES.put("czech republic","Czechia");NAMES.put("czechia","Czechia");
  for(String historical:new String[]{"Czechoslovakia","Soviet Union","Yugoslavia","East Germany"})NAMES.put(historical.toLowerCase(Locale.ROOT),historical);
 }
 static String code(String country){String canonical=countryName(country);return CODES.getOrDefault(canonical.replace(" (?)",""),"");}
 static String flag(String country){String c=code(country);if(c.length()!=2)return "–";return FLAGS.computeIfAbsent(c,k->new String(Character.toChars(0x1f1e6+k.charAt(0)-'A'))+new String(Character.toChars(0x1f1e6+k.charAt(1)-'A')));}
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
  String mode=e.mode==null?"":e.mode.trim().toLowerCase(Locale.ROOT);
  switch(mode){case "usb":case "lsb":case "cw":case "am":case "fm":break;default:mode="usb";}
  String f=java.math.BigDecimal.valueOf(e.khz).stripTrailingZeros().toPlainString();
  return "http://websdr.ewi.utwente.nl:8901/?tune="+f+mode;
 }
 static final Pattern HTML_BREAK=Pattern.compile("(?is)<(?:br|/p|/div)\\b[^>]*>");
 static final Pattern HTML_TAG=Pattern.compile("(?is)<[^>]*>");
 static final Pattern ENTITY=Pattern.compile("&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);");
 static String clean(String s){
  String raw=HTML_TAG.matcher(HTML_BREAK.matcher(s).replaceAll(" ")).replaceAll("");
  Matcher m=ENTITY.matcher(raw);StringBuffer out=new StringBuffer();
  while(m.find()){
   String e=m.group(1),value=m.group();
   switch(e){case "nbsp":case "ensp":case "emsp":case "thinsp":value=" ";break;case "amp":value="&";break;case "lt":value="<";break;case "gt":value=">";break;case "quot":value="\"";break;case "apos":value="'";break;default:
    try{if(e.startsWith("#")){int cp=e.startsWith("#x")?Integer.parseInt(e.substring(2),16):Integer.parseInt(e.substring(1));if(Character.isValidCodePoint(cp))value=new String(Character.toChars(cp));}}catch(NumberFormatException ignored){}
   }
   m.appendReplacement(out,Matcher.quoteReplacement(value));
  }
  m.appendTail(out);return out.toString().replace('\u00a0',' ').replaceAll("[\\s\\p{Z}]+"," ").trim();
 }
 static String countryName(String raw){
  if(raw==null)return "";
  String s=raw.trim().replaceFirst("[*\\s]+$","");
  boolean uncertain=s.endsWith("(?)");
  String plain=s.replaceFirst("\\s*\\(\\?\\)$","").trim();
  if(plain.startsWith("East Germany ("))plain="East Germany";
  String canonical=NAMES.getOrDefault(plain.toLowerCase(Locale.ROOT),"");
  return canonical.isEmpty()?"":canonical+(uncertain?" (?)":"");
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
   c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(7000);c.setRequestProperty("User-Agent","Priyom-Android/1.7.9");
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
   Set<String> names=new LinkedHashSet<>(NAMES.values());
   List<String> ordered=new ArrayList<>(names);ordered.sort(Comparator.comparingInt(String::length).reversed());
   Set<String> hits=new LinkedHashSet<>();String remaining=value;for(String name:ordered){Pattern p=Pattern.compile("(?i)(?<![\\p{L}])"+Pattern.quote(name)+"(?![\\p{L}])");if(p.matcher(remaining).find()){String known=countryName(name);if(!known.isEmpty())hits.add(known);remaining=p.matcher(remaining).replaceAll(" ");}}
   if(hits.size()==1)return hits.iterator().next();
  }return "";
 }
 static Map<String,String> variants(String html){
  Map<String,String> out=new LinkedHashMap<>();String country=locationCountry(html);if(country.isEmpty())return out;
  Matcher tables=TABLE.matcher(html);while(tables.find()){
   List<List<String>> rows=logicalRows(tables.group(1));boolean variant=false;
   for(List<String> row:rows){
    if(row.isEmpty())continue;String first=row.get(0);
    if(first.equalsIgnoreCase("Variant")){variant=true;continue;}
    if(variant&&first.matches("(?i)(?:F03|P03)[a-z0-9]+"))out.put(key(first),country);
   }
  }return out;
 }
 // Reviewed factual station/country assignments, Priyom.org 2026-12-15.
 // Source: six category tables, operator index and Polish 11 variants.
 // Live data overrides these fallback values. Source attribution in README.
 static Map<String,String> verified(){
  Map<String,String> out=new LinkedHashMap<>();
  for(String id:"E07 E06 E07A E17 G06 G07 G07A S06 S06C S07 S25 S21 V07 V06 V07F V23 M01 M01A M12 M14 M01B M45 F01 F06 F06A F07 P07 XPA XPA2 XPB XP XPH E20".split(" "))out.put(id,"Russia");
  for(String id:"E11 E23 G02 G02A G10 G11 S11A S11 S26 M03 M03A M03B M03C M03D M03E M03F M04 F03 P03 F11 F03F F03I F03J F03L P03E P03F P03G P03H P03I P03J P03K P03L".split(" "))out.put(id,"Poland");
  for(String id:"E25 E25A E25B V08".split(" "))out.put(id,"Egypt");
  for(String id:"E03 E03A".split(" "))out.put(id,"United Kingdom");
  for(String id:"M05".split(" "))out.put(id,"United Kingdom (?)");
  for(String id:"E05 E14 E21 G05 G05A V05 V05A V14 V32".split(" "))out.put(id,"United States");
  for(String id:"E10".split(" "))out.put(id,"Israel");
  for(String id:"E12 G12 V12 V18 M02".split(" "))out.put(id,"Austria");
  for(String id:"E13 E16 G13 G14 G14A G15 G15A G16".split(" "))out.put(id,"Germany");
  for(String id:"E17Z S06S".split(" "))out.put(id,"Ukraine");
  for(String id:"E18 G22 S02 S02A S02C S02D S04 M13 M13A M13B M13C M13D M13E".split(" "))out.put(id,"Bulgaria");
  for(String id:"G01 M23".split(" "))out.put(id,"France");
  for(String id:"G03 G08 G08A G08B".split(" "))out.put(id,"East Germany");
  for(String id:"G04 M29 M29A".split(" "))out.put(id,"Hungary");
  for(String id:"G18 S05 S05A S10 S10A S10B M06A M10C".split(" "))out.put(id,"Czechoslovakia");
  for(String id:"S03 S05B S10D S17A S17B S17C S31 M06 M07 M10 M39".split(" "))out.put(id,"Czechia");
  for(String id:"S06A".split(" "))out.put(id,"Soviet Union");
  for(String id:"S08".split(" "))out.put(id,"Yugoslavia");
  for(String id:"V13".split(" "))out.put(id,"Taiwan");
  for(String id:"V28 V15 M40".split(" "))out.put(id,"North Korea");
  for(String id:"V01".split(" "))out.put(id,"Romania");
  for(String id:"V02 V02A V20 M08 M08A HM01 SK01".split(" "))out.put(id,"Cuba");
  for(String id:"V24 M94".split(" "))out.put(id,"South Korea");
  for(String id:"V30 M97".split(" "))out.put(id,"Vietnam");
  return out;
 }
 static Map<String,String> page(String name){return parse(html(BASE+name),name.equals("operators"));}
 static Map<String,String> download(Set<String> stations,Map<String,String> cached){
  ExecutorService pool=Executors.newFixedThreadPool(6);Map<String,String> out=new LinkedHashMap<>();
  try{
   List<Future<Map<String,String>>> jobs=new ArrayList<>();for(String p:PAGES)jobs.add(pool.submit(()->page(p)));
   Future<Map<String,String>> polish=pool.submit(()->variants(html(BASE+"operators/polish-11/digital-modes")));
   long catalogDeadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(25);
   for(int i=0;i<jobs.size();i++)try{Map<String,String> values=jobs.get(i).get(Math.max(0,catalogDeadline-System.nanoTime()),TimeUnit.NANOSECONDS);if(i==PAGES.length-1){for(Map.Entry<String,String> e:values.entrySet())out.putIfAbsent(e.getKey(),e.getValue());}else out.putAll(values);}catch(Exception ignored){}
   try{out.putAll(polish.get(Math.max(0,catalogDeadline-System.nanoTime()),TimeUnit.NANOSECONDS));}catch(Exception ignored){}
   for(Map.Entry<String,String> e:verified().entrySet())if(!cached.containsKey(e.getKey()))out.putIfAbsent(e.getKey(),e.getValue());
   Map<String,Future<String>> detail=new LinkedHashMap<>();
   for(String station:stations){String id=key(station);if(out.containsKey(id)||cached.containsKey(id))continue;String url=stationUrl(id,false);if(url!=null&&detail.size()<32)detail.put(id,pool.submit(()->locationCountry(html(url))));}
   long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(25);
   for(Map.Entry<String,Future<String>> item:detail.entrySet())try{long left=deadline-System.nanoTime();if(left<=0&&!item.getValue().isDone())continue;String value=item.getValue().get(Math.max(0,left),TimeUnit.NANOSECONDS);if(!value.isEmpty())out.put(item.getKey(),value);}catch(Exception ignored){}
  }finally{pool.shutdownNow();}
  return out;
 }
}
