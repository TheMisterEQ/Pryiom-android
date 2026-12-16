package pl.priyom;
import java.io.*;
import java.time.Instant;
import java.util.*;
public final class ArchiveBackupTest {
 static void eq(Object expected,Object actual){if(!Objects.equals(expected,actual))throw new AssertionError("Expected "+expected+" got "+actual);}
 static void invalid(byte[] bytes)throws Exception{
  try{ArchiveBackup.read(new ByteArrayInputStream(bytes));throw new AssertionError("Invalid backup accepted");}catch(IOException expected){}
 }
 static byte[] encode(List<ArchiveEntry> entries)throws Exception{ByteArrayOutputStream out=new ByteArrayOutputStream();ArchiveBackup.write(out,entries);return out.toByteArray();}
 public static void main(String[] args)throws Exception{
  Store.Event e=new Store.Event("E11|11559.0|USB","E11",11559,"USB","Zażółć",Instant.parse("2026-12-15T12:05:00Z"));
  ArchiveEntry first=new ArchiveEntry(44,e,"Poland","007","004","01234 56789\n00001 99999\nПривет 😀\n");
  ArchiveEntry second=first.edited("007","005","different");
  byte[] bytes=encode(Arrays.asList(first,second));
  List<ArchiveEntry> loaded=ArchiveBackup.read(new ByteArrayInputStream(bytes));eq(2,loaded.size());
  eq(ArchiveBackup.identity(first),ArchiveBackup.identity(loaded.get(0)));eq(ArchiveBackup.identity(second),ArchiveBackup.identity(loaded.get(1)));eq(0L,loaded.get(0).id);
  eq(2,new HashSet<>(Arrays.asList(ArchiveBackup.identity(first),ArchiveBackup.identity(loaded.get(0)),ArchiveBackup.identity(second))).size());
  List<ArchiveEntry> selected=ArchiveBackup.read(new ByteArrayInputStream(encode(Collections.singletonList(second))));
  eq(1,selected.size());eq(ArchiveBackup.identity(second),ArchiveBackup.identity(selected.get(0)));
  eq(0,ArchiveBackup.read(new ByteArrayInputStream(encode(Collections.emptyList()))).size());
  for(int i=0;i<bytes.length;i++)invalid(Arrays.copyOf(bytes,i));
  byte[] corrupted=bytes.clone();corrupted[corrupted.length-10]^=1;invalid(corrupted);
  byte[] trailing=Arrays.copyOf(bytes,bytes.length+1);invalid(trailing);
  byte[] version=bytes.clone();version[11]=99;invalid(version);
  byte[] count=bytes.clone();count[12]=(byte)255;invalid(count);
  for(String key:new String[]{"backup_import","backup_export","backup_export_selected","backup_working","backup_imported","backup_exported","backup_skipped","backup_picker_error","backup_import_error","backup_export_error"}){String[] a=Lang.WORDS.get(key);eq(6,a.length);for(String v:a)eq(false,v.isBlank());}
  System.out.println("Archive backup round-trip, duplicate identity and corruption regression tests passed.");
 }
}
