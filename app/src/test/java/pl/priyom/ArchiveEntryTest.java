package pl.priyom;
import java.time.Instant;
import java.util.Objects;
public final class ArchiveEntryTest {
 static void eq(Object a,Object b){if(!Objects.equals(a,b))throw new AssertionError("Expected "+a+" got "+b);}
 public static void main(String[] args){
  Instant utc=Instant.parse("2026-12-15T12:05:00Z");
  Store.Event event=new Store.Event("E11|11559.0|USB","E11",11559,"USB","",utc);
  ArchiveEntry e=new ArchiveEntry(7,event,"Poland"," 007 "," 04 ","01234 56789\n00001 99999\n");
  eq("007",e.target);eq("04",e.gc);eq("01234 56789\n00001 99999\n",e.message);
  ArchiveEntry restored=ArchiveEntry.restored(e.id,event.id,event.station,event.khz,event.mode,event.desc,event.time.toEpochMilli(),e.country,e.target,e.gc,e.message);
  eq(e.event.key(),restored.event.key());eq(e.event.time,restored.event.time);eq(e.country,restored.country);eq(e.message,restored.message);
  ArchiveEntry edited=restored.edited("000","0","new\nmessage");
  eq(7L,edited.id);eq(restored.event,edited.event);eq("Poland",edited.country);eq("000",edited.target);eq("0",edited.gc);eq("new\nmessage",edited.message);eq("007",restored.target);
  eq(true,ArchiveEntry.validCount(""));eq(true,ArchiveEntry.validCount("0"));eq(false,ArchiveEntry.validCount("-1"));eq(false,ArchiveEntry.validCount("2.5"));eq(false,ArchiveEntry.validCount("1000000000"));
  eq(true,e.searchText().contains("00001 99999"));
  for(String key:new String[]{"archive_tab","archive_search","saved_count","archive_empty","archive_no_results","archive_add","archive_edit","archive_delete","archive_confirm","archive_added","archive_saved","archive_deleted","archive_error","target","group_count","message","message_hint","invalid_gc","delete","close"}){
   String[] words=Lang.WORDS.get(key);eq(6,words.length);for(String word:words)eq(false,word.isBlank());
  }
  System.out.println("Archive regression tests passed.");
 }
}
