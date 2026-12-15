package pl.priyom;
import java.util.*;
import java.time.Instant;
public final class EventSelectionTest {
 static void check(boolean yes){if(!yes)throw new AssertionError();}
 public static void main(String[] args){
  EventSelection s=new EventSelection();s.start("a");check(s.active&&s.state(3)==1);s.toggle("b");check(s.size()==2);s.toggleAll(Arrays.asList("a","b","c"));check(s.state(3)==2);s.toggleAll(Arrays.asList("a","b","c"));check(s.active&&s.size()==0);s.toggle("a");s.retain(Arrays.asList("b","c"));check(s.size()==0);s.clear();check(!s.active);
  Instant t=Instant.parse("2026-12-15T17:10:00Z");
  Store.Event e=new Store.Event("calendar","E11",5432,"USB","",t);
  ArchiveEntry a=new ArchiveEntry(1,e,"Poland","001","02","12345");
  check(ArchiveMatch.key(e).equals(ArchiveMatch.key(a)));
  Store.Event e2=new Store.Event("another","E11",5432,"USB","",t);
  check(ArchiveMatch.key(e).equals(ArchiveMatch.key(e2)));
  Store.Event e3=new Store.Event("priyom-log:date","E11",0,"USB","",t);
  check(ArchiveMatch.key(new ArchiveEntry(2,e3,"Poland","","","UTC time unknown;"))==null);
  for(String k:new String[]{"selected_count","select_all","manage_selected","save_all","all_archived","archive_clear_title","archive_clear_confirm","archive_cleared"})check(Lang.WORDS.get(k).length==6);
  System.out.println("Selection, archive matching and localization tests passed.");
 }
}
