package pl.priyom;
public final class MessageGroupsTest {
 static void check(boolean value){if(!value)throw new AssertionError();}
 static void eq(String a,String b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
 static String format(String text,int width){return MessageGroups.formatEdit(text,width,0,text.length(),text.length()).text;}
 public static void main(String[] args){
  check(MessageGroups.automatic("e11")==5);check(MessageGroups.automatic("V13")==4);check(MessageGroups.automatic("V32")==0);check(MessageGroups.automatic("F06a")==0);
  eq(format("001234567890123",5),"00123 45678 90123");
  eq(format("00123456",4),"0012 3456");
  eq(format("123456789",3),"123 456 789");
  eq(format("123456789012",6),"123456 789012");
  eq(format("0000012345",0),"0000012345");
  eq(format("00000\n123  45678 [note] A123456 123?567890",5),"00000\n123  45678 [note] A123456 123?5 67890");
  eq(MessageGroups.formatEdit("12345678 old 123456",5,15,4,19).text,"12345678 old 12345 6");
  eq(MessageGroups.formatEdit("123456",5,4,0,4).text,"123456");
  MessageGroups.Edit edit=MessageGroups.formatEdit("123456",5,5,1,6);eq(edit.text,"12345 6");check(edit.cursor==7);
  check(!MessageGroups.inspect("E11",-1,"00000 12345","02").mismatch());
  check(MessageGroups.inspect("E11",-1,"00000 12345","03").mismatch());
  check(MessageGroups.inspect("E11",-1,"00000 12345","01").mismatch());
  check(MessageGroups.inspect("E11",-1,"00000 123","02").incomplete==1);
  check(MessageGroups.inspect("E11",-1,"00000 12?45","02").unknown==1);
  check(!MessageGroups.inspect("E11",-1,"00000 12345","").mismatch());
  check(!MessageGroups.inspect("V32",-1,"1234 12345","09").mismatch());
  check(!MessageGroups.inspect("E11",0,"1 2 3","99").mismatch());
  check(MessageGroups.inspect("E11",-1,"","2").mismatch());
  check(!MessageGroups.inspect("E11",-1,"","0").mismatch());
  check(MessageGroups.inspect("E11",-1,"12345 12345","1").full==2);
  check(MessageGroups.inspect("E11",4,"0000 1234","2").full==2);
  eq(MessageGroups.formatEdit("12345 note 6789012345",5,11,10,21).text,"12345 note 67890 12345");
  eq(format("a1234567 001234 12:34 12345\n67890",5),"a1234567 00123 4 12:34 12345\n67890");
  for(String k:new String[]{"group_format","group_auto","group_off","group_full","group_incomplete","group_unknown","group_unchecked","group_auto_unknown","group_warning","group_warning_question","group_save_anyway","group_return","group_missing","group_extra"})check(Lang.WORDS.get(k).length==6);
  System.out.println("Message group formatting, cursor, preserved notes, mismatch and localization tests passed.");
 }
}
