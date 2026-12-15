package pl.priyom;
import java.util.*;
/** Selection is scoped to the currently filtered schedule, never a station-wide preference. */
final class EventSelection {
 private final Set<String> keys=new HashSet<>();
 boolean active;
 void start(String key){active=true;keys.add(key);}
 boolean contains(String key){return keys.contains(key);}
 void toggle(String key){if(!keys.remove(key))keys.add(key);}
 int size(){return keys.size();}
 void clear(){keys.clear();active=false;}
 void retain(Collection<String> visible){keys.retainAll(visible);}
 void toggleAll(Collection<String> visible){if(!visible.isEmpty()&&keys.containsAll(visible))keys.clear();else{keys.clear();keys.addAll(visible);}}
 int state(int visibleCount){return keys.isEmpty()?0:keys.size()==visibleCount?2:1;}
}
/** Match actual calendar emissions, not date-only external historical records. */
final class ArchiveMatch {
 static String key(Store.Event event){return event.station.toUpperCase(Locale.ROOT)+"|"+Double.toString(event.khz)+"|"+event.mode.toUpperCase(Locale.ROOT)+"|"+event.time.toEpochMilli();}
 static String key(ArchiveEntry entry){
  if(entry.event.id.startsWith("priyom-log:")&&(entry.event.khz==0||entry.message.contains("UTC time unknown;")))return null;
  return key(entry.event);
 }
}
