package pl.priyom;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.*;
import java.util.zip.*;

/** Versioned, portable UTF-8 archive backup. Local row IDs are deliberately not exported. */
final class ArchiveBackup {
 private static final long MAGIC=0x505249594f4d4152L; // PRIYOMAR
 private static final int VERSION=2,MAX_ENTRIES=100000,MAX_FIELD=4*1024*1024,MAX_BYTES=64*1024*1024;
 private static final class Budget {
  int left=MAX_BYTES;
  void take(int n)throws IOException{if(n<0||n>left)throw new IOException("Backup too large");left-=n;}
 }
 static List<Object> identity(ArchiveEntry e){
  return Arrays.<Object>asList(e.event.id,e.event.station,e.event.khz,e.event.mode,e.event.desc,e.event.time.toEpochMilli(),e.country,e.target,e.gc,e.message);
 }
 private static void validate(ArchiveEntry e)throws IOException{
  if(e.event.id.isEmpty()||e.event.station.isEmpty()||e.event.mode.isEmpty()||!Double.isFinite(e.event.khz)||e.event.khz<0||e.event.khz>3000000||!ArchiveEntry.validCount(e.gc))throw new IOException("Invalid archive entry");
 }
 private static void writeText(DataOutputStream out,Budget budget,String s)throws IOException{
  byte[] bytes=s.getBytes(StandardCharsets.UTF_8);
  if(bytes.length>MAX_FIELD)throw new IOException("Field too large");
  budget.take(4+bytes.length);out.writeInt(bytes.length);out.write(bytes);
 }
 private static String readText(DataInputStream in,Budget budget)throws IOException{
  budget.take(4);int n=in.readInt();if(n<0||n>MAX_FIELD)throw new IOException("Invalid field size");
  budget.take(n);byte[] bytes=new byte[n];in.readFully(bytes);
  return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
 }
 static void write(OutputStream stream,List<ArchiveEntry> entries)throws IOException{
  if(entries.size()>MAX_ENTRIES)throw new IOException("Too many entries");
  CRC32 crc=new CRC32();DataOutputStream out=new DataOutputStream(new CheckedOutputStream(new BufferedOutputStream(stream),crc));
  Budget b=new Budget();b.take(24);
  int version=1;for(ArchiveEntry e:entries)if(e.groupMode!=MessageGroups.AUTO){version=VERSION;break;}
  out.writeLong(MAGIC);out.writeInt(version);out.writeInt(entries.size());
  for(ArchiveEntry e:entries){
   validate(e);b.take(16);out.writeLong(e.event.time.toEpochMilli());out.writeDouble(e.event.khz);
   for(String value:new String[]{e.event.id,e.event.station,e.event.mode,e.event.desc,e.country,e.target,e.gc,e.message})writeText(out,b,value);
   if(version>=2){b.take(4);out.writeInt(e.groupMode);}
  }
  long checksum=crc.getValue();out.writeLong(checksum);out.flush();
 }
 static List<ArchiveEntry> read(InputStream stream)throws IOException{
  CRC32 crc=new CRC32();DataInputStream in=new DataInputStream(new CheckedInputStream(new BufferedInputStream(stream),crc));
  Budget b=new Budget();b.take(24);
  if(in.readLong()!=MAGIC)throw new IOException("Unknown backup format");int version=in.readInt();if(version!=1&&version!=VERSION)throw new IOException("Unknown backup format");
  int count=in.readInt();if(count<0||count>MAX_ENTRIES)throw new IOException("Invalid record count");
  List<ArchiveEntry> result=new ArrayList<>(Math.min(count,1024));
  for(int i=0;i<count;i++){
   b.take(16);long utc=in.readLong();double khz=in.readDouble();
   String id=readText(in,b),station=readText(in,b),mode=readText(in,b),desc=readText(in,b),country=readText(in,b),target=readText(in,b),gc=readText(in,b),message=readText(in,b);
   try{
    int groupMode=MessageGroups.AUTO;if(version>=2){b.take(4);groupMode=in.readInt();}
    ArchiveEntry entry=ArchiveEntry.restored(0,id,station,khz,mode,desc,utc,country,target,gc,message,groupMode);validate(entry);result.add(entry);
   }catch(IllegalArgumentException ex){throw new IOException("Invalid archive entry",ex);}
  }
  long checksum=crc.getValue();if(in.readLong()!=checksum||in.read()!=-1)throw new IOException("Invalid backup checksum or trailing data");
  return result;
 }
}
