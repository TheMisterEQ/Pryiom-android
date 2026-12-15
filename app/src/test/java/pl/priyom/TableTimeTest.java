package pl.priyom;
import java.time.*;
import java.util.*;
public final class TableTimeTest{
 static void eq(Object expected,Object actual){if(!Objects.equals(expected,actual))throw new AssertionError(expected+" != "+actual);}
 public static void main(String[] args){
  ZoneId warsaw=ZoneId.of("Europe/Warsaw");
  TableTime utc=TableTime.UTC,local=new TableTime(true,warsaw);
  Instant winter=Instant.parse("2026-12-15T23:30:00Z");
  eq("UTC",utc.label());eq("LOCAL",local.label());eq("23:30",utc.time(winter,false));eq("00:30",local.time(winter,false));
  eq("15.12",utc.date(winter,false,false));eq("16.12",local.date(winter,false,false));eq("16.12.2026",local.date(winter,true,false));
  Instant summer=Instant.parse("2026-07-01T22:30:00Z");eq("00:30",local.time(summer,false));eq("02.07.2026",local.date(summer,true,false));
  eq("01:59",local.time(Instant.parse("2026-03-29T00:59:00Z"),false));eq("03:00",local.time(Instant.parse("2026-03-29T01:00:00Z"),false));
  eq("02:30",local.time(Instant.parse("2026-10-25T00:30:00Z"),false));eq("02:30",local.time(Instant.parse("2026-10-25T01:30:00Z"),false));
  TableTime ny=new TableTime(true,ZoneId.of("America/New_York"));Instant midnight=Instant.parse("2026-01-01T00:00:00Z");
  eq("31.12.2025",ny.date(midnight,true,false));eq("01.01.2026",ny.date(midnight,true,true));eq("—",ny.time(midnight,true));
  eq(true,TableTime.dateOnly("priyom-log:abc","UTC time unknown; 00:00 is a date-only placeholder.",""));eq(false,TableTime.dateOnly("calendar","UTC time unknown;",""));eq(false,TableTime.dateOnly("priyom-log:abc","",""));
  eq(true,TableTime.inRange("00:30","23:00","02:00"));eq(false,TableTime.inRange("12:30","23:00","02:00"));eq(false,TableTime.inRange("—","23:00",""));eq(true,TableTime.inRange("—","",""));eq(true,TableTime.inRange("12:30","12:00","13:00"));
  eq("Nadchodzące",Lang.WORDS.get("future_tab")[0]);eq(6,Lang.WORDS.get("time_toggle").length);eq(6,Lang.WORDS.get("time_local").length);
  System.out.println("Shared table time, DST, date rollover, date-only archive and time filter tests passed.");
 }
}
