package pl.priyom;

/** Pure paging decisions, independent of screen size and Android's touch APIs. */
final class PagerMotion {
 private PagerMotion(){}
 static float clamp(float value,int count){return Math.max(0f,Math.min(count-1f,value));}
 static boolean horizontal(float dx,float dy,float slop){return Math.abs(dx)>slop&&Math.abs(dx)>Math.abs(dy)*1.25f;}
 static int target(int selected,float position,float fingerVelocity,float minimumVelocity,int count){
  float delta=position-selected;
  int direction=0;
  if(Math.abs(delta)>=0.04f&&Math.abs(fingerVelocity)>=minimumVelocity){
   int fling=fingerVelocity<0?1:-1;
   if(Math.signum(delta)==fling)direction=fling;
   else return selected;
  }else if(Math.abs(delta)>=0.33f)direction=delta>0?1:-1;
  return Math.max(0,Math.min(count-1,selected+direction));
 }
 static long duration(float distance){return Math.round(160+120*Math.min(1f,Math.abs(distance)));}
}
