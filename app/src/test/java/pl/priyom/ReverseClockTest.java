package pl.priyom;
import java.time.*;
import java.util.TimeZone;

public final class ReverseClockTest {
 public static void main(String[] args){
  int checks=0;
  // Every UTC minute, non-zero seconds, and month/year rollover including leap day.
  for(String date:new String[]{"2026-03-01","2024-03-01","2026-01-01","2026-12-17","2026-03-31"}){
   Instant midnight=LocalDate.parse(date).atStartOfDay().toInstant(ZoneOffset.UTC);
   for(int minute=0;minute<1440;minute++){
    Instant start=midnight.plusSeconds(minute*60L+43);
    ReverseClock c=new ReverseClock(start);
    int offset=TimeZone.getTimeZone(c.zone).getOffset(start.toEpochMilli())/1000;
    OffsetDateTime t=start.atOffset(ZoneOffset.ofTotalSeconds(offset));
    if(t.getHour()!=0||t.getMinute()!=0||t.getSecond()!=43)throw new AssertionError(c.zone);
    int prev=t.toLocalDate().withDayOfMonth(1).minusDays(1).getDayOfMonth();
    char marker=(char)(0x100+(t.getDayOfMonth()-1)*4+prev-28);
    if(!c.format.equals("dd'"+marker+"'HH'h'mm'm'ss'"+(char)(0x180+43)+"'"))throw new AssertionError(c.format);
    checks++;
   }
  }
  System.out.println(checks+" reverse clock format/zone checks passed");
 }
}
