package pl.priyom;
import java.time.Instant;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Classify the original common Priyom calendar by scheduled (not verified) end times. */
final class ScheduleWindow {
 static final Duration SPAN=Duration.ofDays(3);
 static Instant displayEnd(Instant start){return start.plusSeconds(60);}
 static boolean highlighted(Instant start,Instant now){return !now.isBefore(start)&&now.isBefore(displayEnd(start));}
 static boolean started(Instant start,Instant now){return !start.isAfter(now);}
 static boolean upcoming(Instant start,Instant end,Instant now){return end.isAfter(now)&&start.isBefore(now.plus(SPAN));}
 static boolean completed(Instant start,Instant end,Instant now){return !end.isAfter(now)&&!end.isBefore(now.minus(SPAN));}
 static Instant nextTransition(Instant start,Instant end,Instant now,boolean completedTab){
  if(completedTab){
   if(end.isAfter(now))return end;
   if(completed(start,end,now))return end.plus(SPAN).plusNanos(1);
   return Instant.MAX;
  }
  if(!end.isAfter(now))return Instant.MAX;
  if(!upcoming(start,end,now))return start.minus(SPAN).plusNanos(1);
  return start.isAfter(now)?start:end;
 }
 static long secondsUntil(Instant start,Instant now){
  if(started(start,now))return 0;
  Duration d=Duration.between(now,start);return d.getSeconds()+(d.getNano()>0?1:0);
 }
 /** Chronometer uses MM:SS below an hour, H:MM:SS below ten hours. */
 static String nativeTimerFormat(long seconds){
  return seconds<3600?"00:%s":seconds<36000?"0%s":"%s";
 }
 static String secondCountdown(Instant start,Instant now){
  long s=secondsUntil(start,now);return pad(s/3600)+":"+pad((s/60)%60)+":"+pad(s%60);
 }
 /** Round up so an upcoming event never shows zero minutes before it starts. */
 static String minuteCountdown(Instant start,Instant now){
  long minutes=(secondsUntil(start,now)+59)/60;
  return pad(minutes/60)+":"+pad(minutes%60);
 }
 static Instant nextMinuteCountdown(Instant start,Instant now){
  long minutes=(secondsUntil(start,now)+59)/60;
  return minutes==0?Instant.MAX:start.minusSeconds((minutes-1)*60);
 }
 static String elapsedLabel(Instant end,Instant now){
  long elapsed=Math.max(0,Duration.between(end,now).getSeconds());
  return "-"+pad(elapsed/3600)+":"+pad((elapsed/60)%60)+":"+pad(elapsed%60);
 }
 private static String pad(long n){return n<10?"0"+n:Long.toString(n);}
 static String calendarUrl(Instant now){
  LocalDate day=now.atZone(ZoneOffset.UTC).toLocalDate();
  return "https://calendar.priyom.org/events?timeMin="+day+"T00:00:00Z&timeMax="+day.plusDays(3)+"T00:00:00Z";
 }
}
