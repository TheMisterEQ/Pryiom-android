package pl.priyom;
import java.time.*;
import java.util.Locale;

/** LAB10: a wall-clock with a shifted midnight and a contextual countdown font.
 *  Date, hour, minute and second markers are interpreted by the font's GSUB.
 *  No application timer is needed. The clock uses a fixed UTC offset (no DST).
 */
final class ReverseClock {
 static final int LIMIT=10;
 final String zone,format;
 ReverseClock(Instant start){
  // TextClock has whole-second precision; round fractional start times up.
  if(start.getNano()!=0)start=Instant.ofEpochSecond(start.getEpochSecond()+1);
  // Move the event to 00:00:ss in a fixed-offset virtual time zone.
  int offset=-(int)(Math.floorMod(start.getEpochSecond(),86400L)/60);
  if(offset < -720)offset+=1440;
  int absolute=Math.abs(offset);
  zone=String.format(Locale.ROOT,"GMT%s%02d:%02d",offset<0?"-":"+",absolute/60,absolute%60);
  OffsetDateTime target=start.atOffset(ZoneOffset.ofTotalSeconds(offset*60));
  LocalDate day=target.toLocalDate();
  int previousLength=day.withDayOfMonth(1).minusDays(1).getDayOfMonth();
  char dateMarker=(char)(0x100+(day.getDayOfMonth()-1)*4+previousLength-28);
  char secondMarker=(char)(0x180+target.getSecond());
  // Android DateFormat preserves quoted literals. All markers are Latin letters
  // so the digits and markers are shaped in the same LTR font run.
  format="dd'"+dateMarker+"'HH'h'mm'm'ss'"+secondMarker+"'";
 }
}
