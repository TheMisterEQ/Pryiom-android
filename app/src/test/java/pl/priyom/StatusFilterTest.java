package pl.priyom;
public final class StatusFilterTest {
 static void check(boolean yes){if(!yes)throw new AssertionError();}
 public static void main(String[] args){
  check(StatusFilter.quickToggle(0)==1&&StatusFilter.quickToggle(1)==0&&StatusFilter.quickToggle(2)==0);
  for(int state=0;state<=2;state++){check(StatusFilter.matches(state,true)==(state!=2));check(StatusFilter.matches(state,false)==(state!=1));}
  for(int state=0;state<=3;state++)for(int quality=1;quality<=3;quality++)check(StatusFilter.qualityMatches(state,quality)==(state==0||state==quality));
  for(String key:new String[]{"archive_filter","archived","not_archived","notification_settings","exact_alarm_settings"}){String[] values=Lang.WORDS.get(key);check(values.length==6);for(String v:values)check(!v.isBlank());}
  EventSelection selection=new EventSelection();selection.start("one");selection.toggleAll(java.util.Arrays.asList("one","two"));check(selection.size()==2);selection.toggleAll(java.util.Arrays.asList("one","two"));check(selection.active&&selection.size()==0);
  System.out.println("Shared status predicates, quick toggles, localization and selection regression passed.");
 }
}
