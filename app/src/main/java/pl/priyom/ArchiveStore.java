package pl.priyom;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

/** Local-only user archive. A calendar refresh never writes to this database. */
final class ArchiveStore extends SQLiteOpenHelper {
 static final String TABLE="transmissions";
 private static final String[] COLUMNS={"_id","event_id","station","khz","mode","description","utc_ms","country","target","gc","message","group_mode"};
 ArchiveStore(Context context){super(context.getApplicationContext(),"transmission_archive.db",null,2);}
 @Override public void onCreate(SQLiteDatabase db){
  db.execSQL("CREATE TABLE transmissions (_id INTEGER PRIMARY KEY AUTOINCREMENT, event_id TEXT NOT NULL, station TEXT NOT NULL, khz REAL NOT NULL, mode TEXT NOT NULL, description TEXT NOT NULL, utc_ms INTEGER NOT NULL, country TEXT NOT NULL, target TEXT NOT NULL, gc TEXT NOT NULL, message TEXT NOT NULL, group_mode INTEGER NOT NULL DEFAULT -1)");
  db.execSQL("CREATE INDEX archive_time ON transmissions(utc_ms DESC, _id DESC)");
 }
 @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){if(oldVersion==1&&newVersion==2){db.execSQL("ALTER TABLE transmissions ADD COLUMN group_mode INTEGER NOT NULL DEFAULT -1");return;}throw new IllegalStateException("Unsupported archive migration");}
 List<ArchiveEntry> load(){
  List<ArchiveEntry> entries=new ArrayList<>();
  try(Cursor c=getReadableDatabase().query(TABLE,COLUMNS,null,null,null,null,"utc_ms DESC, _id DESC")){
   while(c.moveToNext())entries.add(ArchiveEntry.restored(c.getLong(0),c.getString(1),c.getString(2),c.getDouble(3),c.getString(4),c.getString(5),c.getLong(6),c.getString(7),c.getString(8),c.getString(9),c.getString(10),c.getInt(11)));
  }
  return entries;
 }
 /** Export only the explicitly selected IDs, in bounded SQL batches. */
 List<ArchiveEntry> loadSelected(long[] ids){
  List<ArchiveEntry> entries=new ArrayList<>(ids.length);Set<Long> unique=new HashSet<>();
  for(long id:ids)if(id>0)unique.add(id);if(unique.size()!=ids.length||ids.length==0)throw new IllegalArgumentException("Invalid selected archive IDs");
  SQLiteDatabase db=getReadableDatabase();db.beginTransactionNonExclusive();
  try{
   for(int offset=0;offset<ids.length;offset+=500){
    int size=Math.min(500,ids.length-offset);String[] args=new String[size];StringBuilder where=new StringBuilder("_id IN (");
    for(int i=0;i<size;i++){if(i>0)where.append(',');where.append('?');args[i]=Long.toString(ids[offset+i]);}where.append(')');
    try(Cursor c=db.query(TABLE,COLUMNS,where.toString(),args,null,null,null)){
     while(c.moveToNext())entries.add(ArchiveEntry.restored(c.getLong(0),c.getString(1),c.getString(2),c.getDouble(3),c.getString(4),c.getString(5),c.getLong(6),c.getString(7),c.getString(8),c.getString(9),c.getString(10),c.getInt(11)));
    }
   }
   if(entries.size()!=ids.length)throw new IllegalStateException("Selected archive entry missing");
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
  entries.sort(java.util.Comparator.comparing((ArchiveEntry e)->e.event.time).reversed().thenComparing(java.util.Comparator.comparingLong((ArchiveEntry e)->e.id).reversed()));
  return entries;
 }
 long insert(ArchiveEntry e){
  ContentValues v=new ContentValues();v.put("event_id",e.event.id);v.put("station",e.event.station);v.put("khz",e.event.khz);v.put("mode",e.event.mode);v.put("description",e.event.desc);v.put("utc_ms",e.event.time.toEpochMilli());v.put("country",e.country);v.put("target",e.target);v.put("gc",e.gc);v.put("message",e.message);v.put("group_mode",e.groupMode);
  return getWritableDatabase().insertOrThrow(TABLE,null,v);
 }
 /** All entries are validated before this method. A failure rolls back the entire import. */
 int merge(List<ArchiveEntry> incoming){
  SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
  try{
   Set<List<Object>> known=new HashSet<>();for(ArchiveEntry e:load())known.add(ArchiveBackup.identity(e));
   int added=0;
   for(ArchiveEntry e:incoming)if(known.add(ArchiveBackup.identity(e))){insert(e);added++;}
   db.setTransactionSuccessful();return added;
  }finally{db.endTransaction();}
 }
 int insertNewEmissions(List<ArchiveEntry> incoming){
  if(incoming.isEmpty())return 0;
  SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
  try{
   Set<String> existing=new HashSet<>();
   try(Cursor c=db.query(TABLE,new String[]{"event_id","station","khz","mode","utc_ms"},null,null,null,null,null)){
    while(c.moveToNext()){
     if(c.getString(0).startsWith("priyom-log:"))continue;
     existing.add(c.getString(1).toUpperCase(java.util.Locale.ROOT)+"|"+Double.toString(c.getDouble(2))+"|"+c.getString(3).toUpperCase(java.util.Locale.ROOT)+"|"+c.getLong(4));
    }
   }
   int count=0;for(ArchiveEntry e:incoming)if(existing.add(ArchiveMatch.key(e.event))){insert(e);count++;}
   db.setTransactionSuccessful();return count;
  }finally{db.endTransaction();}
 }
 void updateAll(List<ArchiveEntry> entries){
  if(entries.isEmpty())return;
  SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
  try{for(ArchiveEntry e:entries)update(e);db.setTransactionSuccessful();}finally{db.endTransaction();}
 }
 void removeAll(List<ArchiveEntry> entries){
  if(entries.isEmpty())return;
  SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
  try{for(ArchiveEntry e:entries)remove(e.id);db.setTransactionSuccessful();}finally{db.endTransaction();}
 }
 int clearAll(){return getWritableDatabase().delete(TABLE,null,null);}
 void update(ArchiveEntry e){
  ContentValues v=new ContentValues();v.put("target",e.target);v.put("gc",e.gc);v.put("message",e.message);v.put("group_mode",e.groupMode);
  if(getWritableDatabase().update(TABLE,v,"_id=?",new String[]{Long.toString(e.id)})!=1)throw new IllegalStateException("Archive entry not found");
 }
 void remove(long id){
  if(getWritableDatabase().delete(TABLE,"_id=?",new String[]{Long.toString(id)})!=1)throw new IllegalStateException("Archive entry not found");
 }
}
