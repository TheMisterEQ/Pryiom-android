package pl.priyom;
import java.time.Instant;
import java.time.Duration;
import java.time.temporal.ChronoUnit;

/** Rolling symmetric 72-hour calendar, using scheduled (not verified) end times. */
final class ScheduleWindow {
 static final Duration SPAN=Duration.ofDays(3);
 static boolean started(Instant start,Instant now){return !start.isAfter(now);}
 static boolean upcoming(Instant start,Instant end,Instant now){return end.isAfter(now)&&start.isBefore(now.plus(SPAN));}
 static boolean completed(Instant start,Instant end,Instant now){return !end.isAfter(now)&&!start.isBefore(now.minus(SPAN));}
 static Instant nextTransition(Instant start,Instant end,Instant now){
  Instant next=Instant.MAX;
  Instant enters=start.minus(SPAN).plusMillis(1);
  Instant expires=start.plus(SPAN).plusMillis(1);
  for(Instant t:new Instant[]{enters,start,end,expires})if(t.isAfter(now)&&t.isBefore(next))next=t;
  return next;
 }
 static long secondsUntil(Instant start,Instant now){
  if(started(start,now))return 0;
  Duration d=Duration.between(now,start);return d.getSeconds()+(d.getNano()>0?1:0);
 }
 static String elapsedLabel(Instant end,Instant now){
  long elapsed=Math.max(0,Duration.between(end,now).getSeconds());
  return String.format(java.util.Locale.ROOT,"-%02d:%02d:%02d",elapsed/3600,(elapsed/60)%60,elapsed%60);
 }
 static String url(Instant from,Instant to){return "https://calendar.priyom.org/events?timeMin="+from+"&timeMax="+to;}
 static String[] calendarUrls(Instant now){
  Instant anchor=now.truncatedTo(ChronoUnit.SECONDS);
  return new String[]{url(anchor.minus(SPAN),anchor),url(anchor,anchor.plus(SPAN))};
 }
}
