package pl.priyom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Visibility policy for scheduled starts, not a claim about actual broadcast duration. */
final class ScheduleWindow {
 static final int DEFAULT_MINUTES=30;
 static final int[] OPTIONS={15,30,60,120,360,1440};
 static int validated(int minutes){
  for(int option:OPTIONS)if(option==minutes)return minutes;
  return DEFAULT_MINUTES;
 }
 static int selection(int minutes){
  int value=validated(minutes);
  for(int i=0;i<OPTIONS.length;i++)if(OPTIONS[i]==value)return i;
  return 1;
 }
 static boolean started(Instant start,Instant now){return !start.isAfter(now);}
 static Instant expiry(Instant start,int minutes){return start.plusSeconds(validated(minutes)*60L);}
 static boolean visible(Instant start,Instant now,int minutes){return now.isBefore(expiry(start,minutes));}
 static Instant nextTransition(Instant start,Instant now,int minutes){
  if(!visible(start,now,minutes))return Instant.MAX;
  return started(start,now)?expiry(start,minutes):start;
 }
 static long secondsUntil(Instant start,Instant now){
  if(started(start,now))return 0;
  java.time.Duration d=java.time.Duration.between(now,start);
  return d.getSeconds()+(d.getNano()>0?1:0);
 }
 static String calendarUrl(Instant now){
  LocalDate day=now.atZone(ZoneOffset.UTC).toLocalDate();
  return "https://calendar.priyom.org/events?timeMin="+day.minusDays(1)+"T00:00:00Z&timeMax="+day.plusDays(3)+"T00:00:00Z";
 }
}
