package pl.priyom;
import java.time.Instant;
import java.util.Objects;
public final class ScheduleWindowTest {
 static void eq(Object expected,Object actual){if(!Objects.equals(expected,actual))throw new AssertionError("Expected "+expected+" got "+actual);}
 public static void main(String[] args){
  Instant start=Instant.parse("2026-12-15T23:50:00Z"),before=start.minusMillis(1);
  eq(30,ScheduleWindow.DEFAULT_MINUTES);eq(1,ScheduleWindow.selection(-1));
  eq(30,ScheduleWindow.validated(-1));eq(30,ScheduleWindow.validated(61));
  eq(false,ScheduleWindow.started(start,before));eq(true,ScheduleWindow.started(start,start));
  eq(1L,ScheduleWindow.secondsUntil(start,before));eq(0L,ScheduleWindow.secondsUntil(start,start));
  for(int i=0;i<ScheduleWindow.OPTIONS.length;i++){
   int minutes=ScheduleWindow.OPTIONS[i];Instant end=start.plusSeconds(minutes*60L);
   eq(i,ScheduleWindow.selection(minutes));eq(true,ScheduleWindow.visible(start,before,minutes));
   eq(true,ScheduleWindow.visible(start,start,minutes));eq(true,ScheduleWindow.visible(start,end.minusMillis(1),minutes));
   eq(false,ScheduleWindow.visible(start,end,minutes));eq(false,ScheduleWindow.visible(start,end.plusSeconds(1),minutes));
   eq(start,ScheduleWindow.nextTransition(start,before,minutes));
   eq(end,ScheduleWindow.nextTransition(start,start,minutes));eq(Instant.MAX,ScheduleWindow.nextTransition(start,end,minutes));
  }
  Instant midnight=Instant.parse("2026-12-16T00:10:00Z");
  eq(true,ScheduleWindow.visible(start,midnight,60));eq(false,ScheduleWindow.visible(start,midnight,15));
  eq("https://calendar.priyom.org/events?timeMin=2026-12-15T00:00:00Z&timeMax=2026-12-19T00:00:00Z",ScheduleWindow.calendarUrl(midnight));
  eq("https://calendar.priyom.org/events?timeMin=2026-12-31T00:00:00Z&timeMax=2027-01-04T00:00:00Z",ScheduleWindow.calendarUrl(Instant.parse("2027-01-01T00:00:00Z")));
  for(String key:new String[]{"started","past_retention","past_retention_hint"}){String[] a=Lang.WORDS.get(key);eq(6,a.length);for(String v:a)eq(false,v.isBlank());}
  System.out.println("Schedule retention regression tests passed.");
 }
}
