package pl.priyom;
import java.util.*;
import java.nio.file.*;
public class StationInfoTest {
 static void assertEquals(Object expected,Object actual){assertEquals("",expected,actual);}
 static void assertEquals(String msg,Object expected,Object actual){if(!Objects.equals(expected,actual))throw new AssertionError(msg+" expected="+expected+" actual="+actual);}
 static void assertFalse(boolean condition){assertFalse("",condition);}
 static void assertFalse(String msg,boolean condition){if(condition)throw new AssertionError(msg);}
 public static void main(String[] args)throws Exception{
  StationInfoTest test=new StationInfoTest();test.reviewedCatalogue();test.mergedRowsAndVariants();test.liveCatalogueAudit();
  System.out.println("QTH regression tests passed.");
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
 public void liveCatalogueAudit()throws Exception{
  Path dir=Paths.get("/tmp/priyom-qth");Map<String,String> live=new HashMap<>();
  int pages=0;for(String p:StationInfo.PAGES){Path f=dir.resolve(p+".html");if(!Files.isRegularFile(f))continue;Map<String,String> rows=StationInfo.parse(Files.readString(f),p.equals("operators"));assertFalse("Empty "+p,rows.isEmpty());if(p.equals("operators"))rows.forEach(live::putIfAbsent);else live.putAll(rows);pages++;}
  Path variants=dir.resolve("variants.html");if(Files.isRegularFile(variants)){Map<String,String> v=StationInfo.variants(Files.readString(variants));assertEquals(12,v.size());live.putAll(v);pages++;}
  if(pages==8){Map<String,String> known=StationInfo.verified();for(Map.Entry<String,String> e:known.entrySet())assertEquals(e.getKey(),e.getValue(),live.get(e.getKey()));}
  System.out.println("Live QTH audit: "+pages+"/8 pages, "+live.size()+" recognized station IDs.");
 }
}
