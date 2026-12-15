package pl.priyom;
import java.io.*;
import java.time.Instant;
import java.util.*;
public final class ArchiveQualityTest {
 static void eq(Object a,Object b){if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
 static int status(String station,int mode,String body,String gc){return ArchiveQuality.status(MessageGroups.inspect(station,mode,body,gc));}
 public static void main(String[] args)throws Exception{
  eq(1,status("E11",-1,"00001 12345","2"));eq(2,status("E11",-1,"00001","2"));eq(2,status("E11",-1,"1234","1"));eq(2,status("E11",-1,"1234?","1"));eq(3,status("E11",-1,"12345",""));eq(3,status("P03",-1,"12345","1"));eq(3,status("E11",0,"12345","1"));eq(1,status("P03",4,"0123","1"));eq(1,status("E11",-1,"","0"));
  Store.Event event=new Store.Event("test","E11",5432,"USB","",Instant.parse("2026-12-15T12:00:00Z"));
  ArchiveEntry a=new ArchiveEntry(1,event,"Poland","001","1","1234",4);
  eq(1,a.quality());eq(true,a.validation()==a.validation());eq(2,a.edited("001","1","123").quality());
  ByteArrayOutputStream out=new ByteArrayOutputStream();ArchiveBackup.write(out,Arrays.asList(a));byte[] raw=out.toByteArray();eq(2,(int)raw[11]);
  ArchiveEntry copy=ArchiveBackup.read(new ByteArrayInputStream(raw)).get(0);eq(4,copy.groupMode);eq(1,copy.quality());eq(a.message,copy.message);
  out.reset();ArchiveBackup.write(out,Arrays.asList(a.edited("001","1","12345",-1)));raw=out.toByteArray();eq(1,(int)raw[11]);eq(-1,ArchiveBackup.read(new ByteArrayInputStream(raw)).get(0).groupMode);
  for(String key:new String[]{"quality_status","quality_good","quality_warning","quality_unknown","quality_no_gc","quality_note"})eq(6,Lang.WORDS.get(key).length);
  System.out.println("Archive quality, cached validation, format persistence and v1/v2 backup tests passed.");
 }
}
