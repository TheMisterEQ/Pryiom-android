package pl.priyom;
import java.util.*;
import java.nio.file.*;
public class StationInfoTest {
 static void assertEquals(Object expected,Object actual){assertEquals("",expected,actual);}
 static void assertEquals(String msg,Object expected,Object actual){if(!Objects.equals(expected,actual))throw new AssertionError(msg+" expected="+expected+" actual="+actual);}
 static void assertFalse(boolean condition){assertFalse("",condition);}
 static void assertFalse(String msg,boolean condition){if(condition)throw new AssertionError(msg);}
 public static void main(String[] args)throws Exception{
  StationInfoTest test=new StationInfoTest();test.reviewedCatalogue();test.mergedRowsAndVariants();test.variantCatalogueFixture();test.webSdrModes();test.liveCatalogueAudit();
  System.out.println("QTH regression tests passed.");
 }
 public void webSdrModes(){
  java.time.Instant time=java.time.Instant.parse("2026-12-16T12:00:00Z");
  String prefix="http://websdr.ewi.utwente.nl:8901/?tune=";
  for(String mode:Arrays.asList("USB","LSB","CW","AM","FM"," usb ")){
   String expected=mode.trim().toLowerCase(Locale.ROOT);
   assertEquals(prefix+"9178"+expected,StationInfo.webSdr(new Store.Event("id","F06A",9178,mode,"",time)));
  }
  for(String mode:Arrays.asList("RTTY","FSK","PSK","USB/AM","NFM","DIGITAL","",null)){
   assertEquals(prefix+"9178.5usb",StationInfo.webSdr(new Store.Event("id","F06A",9178.5,mode,"",time)));
  }
  assertEquals(null,StationInfo.webSdr(new Store.Event("id","F06A",0,"RTTY","",time)));
 }
 public void reviewedCatalogue(){
  Map<String,String> m=StationInfo.verified();
  assertEquals(156,m.size());
  for(Map.Entry<String,String> e:m.entrySet()){
   String c=e.getValue();assertEquals(c,StationInfo.countryName(c));
   if(Arrays.asList("Czechoslovakia","East Germany","Soviet Union","Yugoslavia").contains(c))assertEquals("–",StationInfo.flag(c));
   else {assertEquals(2,StationInfo.code(c).length());String f=StationInfo.flag(c);assertEquals(2,f.codePointCount(0,f.length()));}
  }
  assertEquals("PL",StationInfo.code("Poland"));assertEquals("US",StationInfo.code("United States*"));
  assertEquals("TW",StationInfo.code(m.get("V13")));assertEquals("KP",StationInfo.code(m.get("V28")));
  assertEquals("FR",StationInfo.code(m.get("M23")));assertEquals("CU",StationInfo.code(m.get("HM01")));
  assertEquals("GB",StationInfo.code(m.get("M05")));assertEquals("–",StationInfo.flag("?"));
  assertFalse(m.containsKey("G09"));assertFalse(m.containsKey("M17"));
 }
 public void mergedRowsAndVariants(){
  String table="<table><tr><th>ID</th><th>Country</th></tr><tr><td>F06</td><td rowspan='2'>Russia</td></tr><tr><td>F06a</td></tr><tr><td>V32</td><td>United States*</td></tr><tr><td>M05</td><td>United Kingdom(?)</td></tr><tr><td>G03</td><td>East Germany<br>(NVA)</td></tr><tr><td>G08</td><td>^</td></tr></table>";
  Map<String,String> m=StationInfo.parse(table,false);
  assertEquals("Russia",m.get("F06A"));assertEquals("United States",m.get("V32"));
  assertEquals("United Kingdom (?)",m.get("M05"));assertEquals("East Germany",m.get("G08"));
  String v="<table><tr><td>Location</td><td>Warsaw, Poland</td></tr></table><table><tr><th>Variant</th><th>Mode</th></tr><tr><td>F03f</td><td>FSK</td></tr></table>";
  assertEquals("Poland",StationInfo.variants(v).get("F03F"));
  assertEquals("United States*",StationInfo.clean("United&nbsp;<b>States</b>&#42;"));
  assertEquals("East Germany (NVA)",StationInfo.clean("East Germany<br>(NVA)"));
 }
 // The live website may change. Fixed-source regression fixtures are the build gate.
 static final String[] POLISH_VARIANTS={"F03F","F03I","F03J","F03L","P03E","P03F","P03G","P03H","P03I","P03J","P03K","P03L"};
 public void variantCatalogueFixture(){
  StringBuilder table=new StringBuilder("<table><tr><td>Location</td><td>Warsaw, Poland</td></tr></table><table><tr><th>Variant</th><th>Modulation</th></tr>");
  for(String id:POLISH_VARIANTS)table.append("<tr><td>").append(id.toLowerCase(Locale.ROOT)).append("</td><td>FSK</td></tr>");
  table.append("<tr><td>F03z</td><td>FSK</td></tr><tr><td>E07</td><td>not a digital variant</td></tr></table>");
  Map<String,String> actual=StationInfo.variants(table.toString());
  for(String id:POLISH_VARIANTS){assertEquals(id,"Poland",actual.get(id));assertEquals(id,"Poland",StationInfo.verified().get(id));}
  assertEquals("Poland",actual.get("F03Z"));assertFalse(actual.containsKey("E07"));
  assertEquals(13,actual.size());
 }
 public void liveCatalogueAudit()throws Exception{
  Path dir=Paths.get("/tmp/priyom-qth");Map<String,String> live=new TreeMap<>();
  int pages=0;List<String> warnings=new ArrayList<>();
  for(String p:StationInfo.PAGES){
   Path f=dir.resolve(p+".html");
   if(!Files.isRegularFile(f)){warnings.add("Unavailable page "+p);continue;}
   Map<String,String> rows=StationInfo.parse(Files.readString(f),p.equals("operators"));
   if(rows.isEmpty()){warnings.add("Unrecognized catalogue "+p);continue;}
   if(p.equals("operators"))rows.forEach(live::putIfAbsent);else live.putAll(rows);
   pages++;System.out.println("QTH "+p+": "+rows.size()+" IDs");
  }
  Path variants=dir.resolve("variants.html");
  if(Files.isRegularFile(variants)){
   Map<String,String> v=StationInfo.variants(Files.readString(variants));
   System.out.println("Live Polish variants ("+v.size()+"): "+new TreeMap<>(v));
   for(String id:POLISH_VARIANTS)if(!"Poland".equals(v.get(id)))warnings.add("Variant "+id+": "+v.get(id));
   if(!v.isEmpty()){live.putAll(v);pages++;}
  }else warnings.add("Unavailable Polish variant page");
  Map<String,String> known=StationInfo.verified();
  for(Map.Entry<String,String> e:new TreeMap<>(known).entrySet()){
   String actual=live.get(e.getKey());
   if(!Objects.equals(e.getValue(),actual))warnings.add(e.getKey()+": fallback="+e.getValue()+", live="+actual);
  }
  for(Map.Entry<String,String> e:live.entrySet())if(!known.containsKey(e.getKey()))System.out.println("New catalogue ID "+e.getKey()+" -> "+e.getValue());
  for(String warning:warnings)System.out.println("QTH AUDIT: "+warning);
  System.out.println("Live QTH audit: "+pages+"/8 pages, "+live.size()+" recognized station IDs, "+warnings.size()+" discrepancies/unavailable entries.");
  if(!warnings.isEmpty())System.out.println("::warning::Live QTH catalogue differs from the offline snapshot; inspect audit output.");
 }
}
