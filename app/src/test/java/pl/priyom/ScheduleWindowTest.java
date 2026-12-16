package pl.priyom;
import java.time.Instant;
import java.util.Objects;
public final class ScheduleWindowTest {
 static void eq(Object expected,Object actual){if(!Objects.equals(expected,actual))throw new AssertionError("Expected "+expected+" got "+actual);}
 public static void main(String[] args){
  Instant now=Instant.parse("2026-12-16T00:10:00Z");
  Instant start=Instant.parse("2026-12-15T23:50:00Z"),end=Instant.parse("2026-12-16T00:20:00Z");
  eq(true,ScheduleWindow.upcoming(start,end,now));eq(false,ScheduleWindow.completed(start,end,now));
  eq(end,ScheduleWindow.nextTransition(start,end,now,false));eq(end,ScheduleWindow.nextTransition(start,end,now,true));
  eq(false,ScheduleWindow.upcoming(start,end,end));eq(true,ScheduleWindow.completed(start,end,end));
  eq(true,ScheduleWindow.completed(start,start,now));eq(false,ScheduleWindow.upcoming(start,start,now));
  Instant earliest=now.minus(ScheduleWindow.SPAN),latest=now.plus(ScheduleWindow.SPAN);
  eq(true,ScheduleWindow.completed(earliest,earliest,now));
  eq(false,ScheduleWindow.completed(earliest.minusMillis(1),earliest.minusMillis(1),now));
  eq(true,ScheduleWindow.upcoming(latest.minusMillis(1),latest,now));eq(false,ScheduleWindow.upcoming(latest,latest,now));
  eq(true,ScheduleWindow.completed(earliest.minusSeconds(600),earliest,now));
  eq(earliest.plus(ScheduleWindow.SPAN).plusNanos(1),ScheduleWindow.nextTransition(earliest.minusSeconds(600),earliest,now,true));
  eq(Instant.MAX,ScheduleWindow.nextTransition(start,start,now,false));
  eq(Instant.MAX,ScheduleWindow.nextTransition(earliest.minusSeconds(1),earliest.minusSeconds(1),now,true));
  eq(now.plusNanos(1),ScheduleWindow.nextTransition(latest,latest,now,false));
  java.util.List<Store.Event> ordered=new java.util.ArrayList<>();
  Store.Event longer=new Store.Event("A","E11",1000,"USB","",start,end);
  Store.Event shorter=new Store.Event("B","E11",2000,"USB","",start.plusSeconds(60),end.minusSeconds(60));
  ordered.add(shorter);ordered.add(longer);ordered.sort(Store.COMPLETED_ORDER);eq(longer,ordered.get(0));
  eq(1L,ScheduleWindow.secondsUntil(now.plusMillis(1),now));eq(0L,ScheduleWindow.secondsUntil(start,now));
  eq("https://calendar.priyom.org/events?timeMin=2026-12-16T00:00:00Z&timeMax=2026-12-19T00:00:00Z",ScheduleWindow.calendarUrl(now));
  eq("https://calendar.priyom.org/events?timeMin=2026-12-15T00:00:00Z&timeMax=2026-12-18T00:00:00Z",ScheduleWindow.calendarUrl(Instant.parse("2026-12-15T12:38:21Z")));
  eq("https://calendar.priyom.org/events?timeMin=2026-12-31T00:00:00Z&timeMax=2027-01-03T00:00:00Z",ScheduleWindow.calendarUrl(Instant.parse("2026-12-31T23:59:59Z")));
  eq("https://calendar.priyom.org/events?timeMin=2027-01-01T00:00:00Z&timeMax=2027-01-04T00:00:00Z",ScheduleWindow.calendarUrl(Instant.parse("2027-01-01T00:00:00Z")));
  // Both views are mutually exclusive partitions of a shared current-day response.
  Instant noon=Instant.parse("2026-12-15T12:38:21Z");
  for(String value:new String[]{"2026-12-15T00:00:00Z","2026-12-15T12:30:00Z","2026-12-15T12:38:21Z","2026-12-15T13:00:00Z","2026-12-17T23:59:00Z"}){
   Instant scheduled=Instant.parse(value);
   eq(true,ScheduleWindow.upcoming(scheduled,scheduled,noon)^ScheduleWindow.completed(scheduled,scheduled,noon));
  }
  Store.Event e=new Store.Event("E11","E11",11559,"USB","",start,end);eq(end,e.end);
  eq(start,new Store.Event("E11","E11",11559,"USB","",start).end);
  for(String key:new String[]{"future_tab","completed_tab","archive_short","completed_empty","future_empty"}){String[] a=Lang.WORDS.get(key);eq(6,a.length);for(String v:a)eq(false,v.isBlank());}
  eq("-00:00:00",ScheduleWindow.elapsedLabel(end,end));
  eq("-00:15:32",ScheduleWindow.elapsedLabel(end,end.plusSeconds(932)));
  eq("-71:59:59",ScheduleWindow.elapsedLabel(end,end.plusSeconds(259199)));
  eq(6,Lang.WORDS.get("elapsed_since_end").length);
  Instant begin=Instant.parse("2026-12-16T12:00:00Z");
  eq(begin.plusSeconds(60),ScheduleWindow.displayEnd(begin));
  eq(false,ScheduleWindow.highlighted(begin,begin.minusMillis(1)));
  eq(true,ScheduleWindow.highlighted(begin,begin));
  eq(true,ScheduleWindow.highlighted(begin,begin.plusMillis(59999)));
  eq(false,ScheduleWindow.highlighted(begin,begin.plusSeconds(60)));
  eq(true,ScheduleWindow.upcoming(begin,ScheduleWindow.displayEnd(begin),begin.plusSeconds(59)));
  eq(true,ScheduleWindow.completed(begin,ScheduleWindow.displayEnd(begin),begin.plusSeconds(60)));
  eq(begin,ScheduleWindow.nextTransition(begin,ScheduleWindow.displayEnd(begin),begin.minusSeconds(1),false));
  eq(begin.plusSeconds(60),ScheduleWindow.nextTransition(begin,ScheduleWindow.displayEnd(begin),begin,false));
  String[] onAir=Lang.WORDS.get("on_air_now");eq(6,onAir.length);eq("Aktualnie\nnadaje",onAir[0]);eq("On air\nnow",onAir[1]);for(String value:onAir){String[] lines=value.split("\n",-1);eq(2,lines.length);for(String line:lines)eq(false,line.trim().isEmpty());}
  eq("00:01",ScheduleWindow.minuteCountdown(begin,begin.minusMillis(1)));
  eq("00:01",ScheduleWindow.minuteCountdown(begin,begin.minusSeconds(60)));
  eq("00:02",ScheduleWindow.minuteCountdown(begin,begin.minusSeconds(61)));
  eq("01:00",ScheduleWindow.minuteCountdown(begin,begin.minusSeconds(3600)));
  eq("24:01",ScheduleWindow.minuteCountdown(begin,begin.minusSeconds(86401)));
  eq("00:00",ScheduleWindow.minuteCountdown(begin,begin));
  eq(begin,ScheduleWindow.nextMinuteCountdown(begin,begin.minusSeconds(60)));
  eq(begin.minusSeconds(60),ScheduleWindow.nextMinuteCountdown(begin,begin.minusSeconds(61)));
  eq(Instant.MAX,ScheduleWindow.nextMinuteCountdown(begin,begin));
  eq("00:00:01",ScheduleWindow.secondCountdown(begin,begin.minusMillis(1)));
  eq("00:01:00",ScheduleWindow.secondCountdown(begin,begin.minusSeconds(60)));
  eq("00:01:01",ScheduleWindow.secondCountdown(begin,begin.minusSeconds(61)));
  eq("24:00:01",ScheduleWindow.secondCountdown(begin,begin.minusSeconds(86401)));
  eq("00:00:00",ScheduleWindow.secondCountdown(begin,begin.plusSeconds(1)));
  for(String key:new String[]{"live_start","live_stop","live_title","live_info","live_failed"}){String[] a=Lang.WORDS.get(key);eq(6,a.length);for(String v:a)eq(false,v.isBlank());}
  eq("00:%s",ScheduleWindow.nativeTimerFormat(0));
  eq("00:%s",ScheduleWindow.nativeTimerFormat(3599));
  eq("0%s",ScheduleWindow.nativeTimerFormat(3600));
  eq("0%s",ScheduleWindow.nativeTimerFormat(35999));
  eq("%s",ScheduleWindow.nativeTimerFormat(36000));
  eq("00:26:52",String.format(java.util.Locale.ROOT,ScheduleWindow.nativeTimerFormat(1612),"26:52"));
  eq("01:00:00",String.format(java.util.Locale.ROOT,ScheduleWindow.nativeTimerFormat(3600),"1:00:00"));
  eq("10:00:00",String.format(java.util.Locale.ROOT,ScheduleWindow.nativeTimerFormat(36000),"10:00:00"));
  System.out.println("Shared calendar partition regression tests passed.");
 }
}
