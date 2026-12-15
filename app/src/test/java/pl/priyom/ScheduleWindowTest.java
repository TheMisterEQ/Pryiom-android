package pl.priyom;
import java.time.Instant;
import java.util.Objects;
public final class ScheduleWindowTest {
 static void eq(Object expected,Object actual){if(!Objects.equals(expected,actual))throw new AssertionError("Expected "+expected+" got "+actual);}
 public static void main(String[] args){
  Instant now=Instant.parse("2026-12-16T00:10:00Z");
  Instant start=Instant.parse("2026-12-15T23:50:00Z"),end=Instant.parse("2026-12-16T00:20:00Z");
  eq(true,ScheduleWindow.upcoming(start,end,now));eq(false,ScheduleWindow.completed(start,end,now));
  eq(end,ScheduleWindow.nextTransition(start,end,now));
  eq(false,ScheduleWindow.upcoming(start,end,end));eq(true,ScheduleWindow.completed(start,end,end));
  eq(true,ScheduleWindow.completed(start,start,now));eq(false,ScheduleWindow.upcoming(start,start,now));
  Instant earliest=now.minus(ScheduleWindow.SPAN),latest=now.plus(ScheduleWindow.SPAN);
  eq(true,ScheduleWindow.completed(earliest,earliest,now));
  eq(false,ScheduleWindow.completed(earliest.minusMillis(1),earliest.minusMillis(1),now));
  eq(true,ScheduleWindow.upcoming(latest.minusMillis(1),latest,now));eq(false,ScheduleWindow.upcoming(latest,latest,now));
  eq(1L,ScheduleWindow.secondsUntil(now.plusMillis(1),now));eq(0L,ScheduleWindow.secondsUntil(start,now));
  eq("https://calendar.priyom.org/events?timeMin=2026-12-13T00:10:00Z&timeMax=2026-12-16T00:10:00Z",ScheduleWindow.calendarUrls(now)[0]);
  eq("https://calendar.priyom.org/events?timeMin=2026-12-16T00:10:00Z&timeMax=2026-12-19T00:10:00Z",ScheduleWindow.calendarUrls(now)[1]);
  eq("https://calendar.priyom.org/events?timeMin=2026-12-29T00:00:00Z&timeMax=2027-01-01T00:00:00Z",ScheduleWindow.calendarUrls(Instant.parse("2027-01-01T00:00:00Z"))[0]);
  Store.Event e=new Store.Event("E11","E11",11559,"USB","",start,end);eq(end,e.end);
  eq(start,new Store.Event("E11","E11",11559,"USB","",start).end);
  for(String key:new String[]{"future_tab","completed_tab","archive_short","completed_empty","future_empty"}){String[] a=Lang.WORDS.get(key);eq(6,a.length);for(String v:a)eq(false,v.isBlank());}
  eq("-00:00:00",ScheduleWindow.elapsedLabel(end,end));
  eq("-00:15:32",ScheduleWindow.elapsedLabel(end,end.plusSeconds(932)));
  eq("-71:59:59",ScheduleWindow.elapsedLabel(end,end.plusSeconds(259199)));
  eq(6,Lang.WORDS.get("elapsed_since_end").length);
  System.out.println("Symmetric calendar window regression tests passed.");
 }
}
