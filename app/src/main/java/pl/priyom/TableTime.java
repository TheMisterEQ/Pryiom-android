package pl.priyom;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Presentation only: never changes an event's stored Instant, ID, or alarm time. */
final class TableTime {
 static final String UNKNOWN="—";
 private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT);
 private static final DateTimeFormatter SHORT_DATE=DateTimeFormatter.ofPattern("dd.MM",Locale.ROOT);
 private static final DateTimeFormatter FULL_DATE=DateTimeFormatter.ofPattern("dd.MM.yyyy",Locale.ROOT);
 private static final DateTimeFormatter DATE_ONLY=FULL_DATE.withZone(ZoneOffset.UTC);
 static final TableTime UTC=new TableTime(false,ZoneOffset.UTC);
 final boolean local;
 final ZoneId zone;
 private final DateTimeFormatter clock,shortDate,fullDate;
 TableTime(boolean local,ZoneId deviceZone){
  this.local=local;zone=local?deviceZone:ZoneOffset.UTC;
  clock=TIME.withZone(zone);shortDate=SHORT_DATE.withZone(zone);fullDate=FULL_DATE.withZone(zone);
 }
 String label(){return local?"LOCAL":"UTC";}
 String time(Instant instant,boolean dateOnly){return dateOnly?UNKNOWN:clock.format(instant);}
 String date(Instant instant,boolean archive,boolean dateOnly){return dateOnly?DATE_ONLY.format(instant):(archive?fullDate:shortDate).format(instant);}
 String searchDate(Instant instant,boolean dateOnly){return date(instant,true,dateOnly);}
 static boolean dateOnly(String id,String description,String message){
  return id.startsWith("priyom-log:")&&(description.contains("UTC time unknown;")||message.contains("UTC time unknown; 00:00 is a date-only placeholder."));
 }
 static boolean inRange(String time,String from,String to){
  if(from.isEmpty()&&to.isEmpty())return true;
  if(time.isEmpty()||UNKNOWN.equals(time))return false;
  if(!from.isEmpty()&&!to.isEmpty()&&from.compareTo(to)>0)return time.compareTo(from)>=0||time.compareTo(to)<=0;
  return (from.isEmpty()||time.compareTo(from)>=0)&&(to.isEmpty()||time.compareTo(to)<=0);
 }
}
