package pl.priyom;
import java.time.Instant;
import java.util.Objects;

/** Immutable archive record; stored metadata is independent of the live calendar. */
final class ArchiveEntry {
 final long id;
 final Store.Event event;
 final String country,target,gc,message;
 final int groupMode; final boolean dateOnly; private volatile MessageGroups.Result validation;
 ArchiveEntry(long id,Store.Event event,String country,String target,String gc,String message){
  this(id,event,country,target,gc,message,MessageGroups.AUTO);
 }
 ArchiveEntry(long id,Store.Event event,String country,String target,String gc,String message,int groupMode){
  this.groupMode=groupMode;if(!validMode(groupMode))throw new IllegalArgumentException("Invalid group format");
  this.id=id;this.event=Objects.requireNonNull(event);this.country=Objects.requireNonNull(country);
  this.target=Objects.requireNonNull(target).trim();this.gc=Objects.requireNonNull(gc).trim();this.message=Objects.requireNonNull(message);
  if(!validCount(this.gc))throw new IllegalArgumentException("Invalid group count");
  dateOnly=TableTime.dateOnly(event.id,event.desc,this.message);
 }
 static boolean validCount(String value){return value!=null&&(value.isEmpty()||value.matches("[0-9]{1,9}"));}
 static boolean validMode(int mode){return mode==MessageGroups.AUTO||mode==MessageGroups.OFF||mode>=3&&mode<=6;}
 MessageGroups.Result validation(){MessageGroups.Result result=validation;if(result==null){result=MessageGroups.inspect(event.station,groupMode,message,gc);validation=result;}return result;}
 int quality(){return ArchiveQuality.status(validation());}
 ArchiveEntry edited(String target,String gc,String message){return edited(target,gc,message,groupMode);}
 ArchiveEntry edited(String target,String gc,String message,int mode){return new ArchiveEntry(id,event,country,target,gc,message,mode);}
 static ArchiveEntry restored(long id,String eventId,String station,double khz,String mode,String desc,long utcMillis,String country,String target,String gc,String message){
  return restored(id,eventId,station,khz,mode,desc,utcMillis,country,target,gc,message,MessageGroups.AUTO);
 }
 static ArchiveEntry restored(long id,String eventId,String station,double khz,String mode,String desc,long utcMillis,String country,String target,String gc,String message,int groupMode){
  return new ArchiveEntry(id,new Store.Event(eventId,station,khz,mode,desc,Instant.ofEpochMilli(utcMillis)),country,target,gc,message,groupMode);
 }
 String searchText(){return target+" "+gc+" "+message;}
}
