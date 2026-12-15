package pl.priyom;
/** A structural check, never a guarantee of correct reception. Filter values use the same IDs. */
final class ArchiveQuality {
 static final int ALL=0,GOOD=1,WARNING=2,UNKNOWN=3;
 static int status(MessageGroups.Result result){
  if(!result.checked)return UNKNOWN;
  if(result.mismatch())return WARNING;
  return result.expected<0?UNKNOWN:GOOD;
 }
 private ArchiveQuality(){}
}
