package pl.priyom;
public final class StatusFilterTest {
 static void check(boolean yes){if(!yes)throw new AssertionError();}
 public static void main(String[] args){
  check(StatusFilter.quickToggle(0)==1&&StatusFilter.quickToggle(1)==2&&StatusFilter.quickToggle(2)==0);
  for(int initial=0;initial<=2;initial++){int state=initial;for(int click=0;click<3;click++){state=StatusFilter.quickToggle(state);check(state==(initial+click+1)%3);}check(state==initial);}
  for(int state=0;state<=2;state++){check(StatusFilter.matches(state,true)==(state!=2));check(StatusFilter.matches(state,false)==(state!=1));}
  for(int state=0;state<=3;state++)for(int quality=1;quality<=3;quality++)check(StatusFilter.qualityMatches(state,quality)==(state==0||state==quality));
  for(String key:new String[]{"archive_filter","archived","not_archived","notification_settings","exact_alarm_settings"}){String[] values=Lang.WORDS.get(key);check(values.length==6);for(String v:values)check(!v.isBlank());}
  EventSelection selection=new EventSelection();selection.start("one");selection.toggleAll(java.util.Arrays.asList("one","two"));check(selection.size()==2);selection.toggleAll(java.util.Arrays.asList("one","two"));check(selection.active&&selection.size()==0);
  // A quick filter can change a populated adapter into an empty one.
  for(boolean present:new boolean[]{false,true}){
   int state=StatusFilter.quickToggle(StatusFilter.ALL);
   int count=StatusFilter.matches(state,present)?12:0;
   check(TableGeometry.safePosition(0,count)==(present?0:-1));
   check(TableGeometry.safePosition(11,count)==(present?11:-1));
   check(TableGeometry.safePosition(0,12)==0);
   state=StatusFilter.quickToggle(state);check(state==StatusFilter.NO);
   count=StatusFilter.matches(state,present)?12:0;
   check(TableGeometry.safePosition(0,count)==(present?-1:0));
   check(StatusFilter.quickToggle(state)==StatusFilter.ALL);
  }
  check(TableGeometry.safePosition(10,1)==0);
  check(TableGeometry.safePosition(-1,12)==-1);
  check(TableGeometry.safePosition(0,0)==-1);
  System.out.println("Shared status predicates, empty-result scroll guard, localization and selection regression passed.");
 }
}
