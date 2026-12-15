package pl.priyom;
import java.time.Instant;
import java.util.Objects;

/** Immutable archive record; stored metadata is independent of the live calendar. */
final class ArchiveEntry {
 final long id;
 final Store.Event event;
 final String country,target,gc,message;
 ArchiveEntry(long id,Store.Event event,String country,String target,String gc,String message){
  this.id=id;this.event=Objects.requireNonNull(event);this.country=Objects.requireNonNull(country);
  this.target=Objects.requireNonNull(target).trim();this.gc=Objects.requireNonNull(gc).trim();this.message=Objects.requireNonNull(message);
  if(!validCount(this.gc))throw new IllegalArgumentException("Invalid group count");
 }
 static boolean validCount(String value){return value!=null&&(value.isEmpty()||value.matches("[0-9]{1,9}"));}
 ArchiveEntry edited(String target,String gc,String message){return new ArchiveEntry(id,event,country,target,gc,message);}
 static ArchiveEntry restored(long id,String eventId,String station,double khz,String mode,String desc,long utcMillis,String country,String target,String gc,String message){
  return new ArchiveEntry(id,new Store.Event(eventId,station,khz,mode,desc,Instant.ofEpochMilli(utcMillis)),country,target,gc,message);
 }
 String searchText(){return target+" "+gc+" "+message;}
}
