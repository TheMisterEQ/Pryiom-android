package pl.priyom;
import java.util.*;
import java.util.regex.*;

/** Payload transcription, not a decoder. Never removes or invents received symbols. */
final class MessageGroups {
 static final int AUTO=-1,OFF=0;
 private static final Set<String> FIVE=new HashSet<>(Arrays.asList("E11","S11A","G11","M03","E06","G06","S06","S06S","M14","E07","M12","M01","XPA","XPA2","F01","F06","F11"));
 // Payload widths documented by Priyom. No inference from a station's prefix.
 static int automatic(String station){String id=station.toUpperCase(Locale.ROOT);return id.equals("V13")?4:FIVE.contains(id)?5:0;}
 static int width(String station,int mode){return mode==AUTO?automatic(station):mode;}
 private static boolean digit(char c){return c>='0'&&c<='9';}
 private static boolean symbol(char c){return digit(c)||c=='?';}
 static final class Edit {
  final String text;final int cursor;
  Edit(String text,int cursor){this.text=text;this.cursor=cursor;}
 }
 /** Only touched whitespace-delimited numeric tokens are formatted. Existing separators,
  * annotations, and untouched imported text remain byte-for-byte identical. */
 static Edit formatEdit(String text,int width,int start,int count,int cursor){
  if(width<3||width>6||count<=0||text.isEmpty())return new Edit(text,cursor);
  int lo=Math.max(0,Math.min(start,text.length())),hi=(int)Math.min(text.length(),(long)lo+count);
  while(lo>0&&!Character.isWhitespace(text.charAt(lo-1)))lo--;
  while(hi<text.length()&&!Character.isWhitespace(text.charAt(hi)))hi++;
  StringBuilder out=null;int copied=lo,added=0;
  for(int i=lo;i<hi;){
   if(Character.isWhitespace(text.charAt(i))){i++;continue;}
   int end=i;boolean numeric=true,hasDigit=false;
   while(end<hi&&!Character.isWhitespace(text.charAt(end))){char ch=text.charAt(end++);numeric&=symbol(ch);hasDigit|=digit(ch);}
   if(numeric&&hasDigit&&end-i>width&&i<start+count&&end>start){
    if(out==null)out=new StringBuilder(text.length()+16).append(text,0,lo);
    out.append(text,copied,i);
    for(int j=i;j<end;j++){if(j>i&&(j-i)%width==0){out.append(' ');if(j<cursor)added++;}out.append(text.charAt(j));}
    copied=end;
   }
   i=end;
  }
  if(out==null)return new Edit(text,cursor);
  out.append(text,copied,text.length());return new Edit(out.toString(),Math.min(out.length(),cursor+added));
 }
 static final class Result {
  final int full,incomplete,unknown,expected,width;final boolean checked;
  Result(int full,int incomplete,int unknown,int expected,int width,boolean checked){this.full=full;this.incomplete=incomplete;this.unknown=unknown;this.expected=expected;this.width=width;this.checked=checked;}
  boolean mismatch(){return checked&&(incomplete>0||unknown>0||(expected>=0&&expected!=full));}
 }
 /** Numeric / question-mark tokens only; standalone notes aren't counted as received groups.
  * Unknown Auto profiles have no trustworthy grouping rule, so validation is disabled. */
 static Result inspect(String station,int mode,String body,String gc){
  int width=width(station,mode);int expected=-1;
  if(gc!=null&&!gc.isEmpty())try{expected=Integer.parseInt(gc);}catch(NumberFormatException ignored){}
  if(width==0)return new Result(0,0,0,expected,width,false);
  int full=0,partial=0,unknown=0;
  for(int i=0;i<body.length();){
   if(Character.isWhitespace(body.charAt(i))){i++;continue;}
   int end=i;boolean numeric=true,question=false;
   while(end<body.length()&&!Character.isWhitespace(body.charAt(end))){char c=body.charAt(end++);numeric&=symbol(c);question|=c=='?';}
   if(numeric){if(question)unknown++;else if(end-i==width)full++;else partial++;}
   i=end;
  }
  return new Result(full,partial,unknown,expected,width,true);
 }
 private MessageGroups(){}
}
