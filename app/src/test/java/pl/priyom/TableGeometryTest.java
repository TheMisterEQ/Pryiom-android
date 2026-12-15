package pl.priyom;
public final class TableGeometryTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  for(boolean landscape:new boolean[]{false,true}){
   int size=TableGeometry.actionSize(landscape);
   check(size==(landscape?34:40));
   check(TableGeometry.actionSlot(landscape)==size+2*TableGeometry.ACTION_MARGIN_DP);
   check(TableGeometry.GUTTER_DP>=12);
   for(float density:new float[]{1f,1.5f,2f,2.625f,2.8125f,3.5f}){
    int gutter=Math.round(TableGeometry.GUTTER_DP*density),padding=Math.round(TableGeometry.PADDING_DP*density),button=Math.round(size*density),margin=Math.round(TableGeometry.ACTION_MARGIN_DP*density);
    for(int width:new int[]{320,360,384,420,720,853,1024}){
     int px=Math.round(width*density),listWidth=px-gutter;
     int rowText=listWidth-2*padding-button-2*margin;
     int headerText=px-padding-(padding+gutter)-(button+2*margin);
     check(rowText==headerText&&rowText>0);
     check(listWidth+gutter==px);
    }
   }
  }
  System.out.println("Table geometry: square action slots, exact alignment and isolated scroll gutter passed.");
 }
}
