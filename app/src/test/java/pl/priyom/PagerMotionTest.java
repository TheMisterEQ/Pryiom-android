package pl.priyom;
public final class PagerMotionTest {
 static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError(expected+" != "+actual);}
 static void yes(boolean value){if(!value)throw new AssertionError("Pager condition failed");}
 public static void main(String[] args){
  yes(PagerMotion.horizontal(30,4,8));yes(!PagerMotion.horizontal(7,1,8));yes(!PagerMotion.horizontal(20,50,8));
  eq(0,PagerMotion.target(0,0.2f,0,500,3));eq(1,PagerMotion.target(0,0.4f,0,500,3));
  eq(1,PagerMotion.target(0,0.12f,-900,500,3));eq(0,PagerMotion.target(0,0.12f,900,500,3));
  eq(0,PagerMotion.target(1,0.5f,0,500,3));eq(2,PagerMotion.target(1,1.5f,0,500,3));
  eq(2,PagerMotion.target(2,2.4f,-900,500,3));eq(0,PagerMotion.target(0,-0.5f,900,500,3));
  yes(PagerMotion.clamp(-2,3)==0);yes(PagerMotion.clamp(4,3)==2);
  yes(PagerMotion.duration(0.1f)<PagerMotion.duration(1f));
  System.out.println("Pager motion regression tests passed.");
 }
}
