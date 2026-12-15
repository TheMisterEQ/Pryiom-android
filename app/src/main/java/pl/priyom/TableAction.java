package pl.priyom;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageButton;

/** Each recycled button owns a centered vector and an independent reusable outline. */
final class TableAction extends ImageButton {
 private final float density;
 private final GradientDrawable outline=new GradientDrawable();
 private int lastId=-1,lastTint=0,lastStroke=0;
 private String description="";
 TableAction(Context context,boolean framed){
  super(context);density=getResources().getDisplayMetrics().density;
  setScaleType(ScaleType.CENTER_INSIDE);setPadding(px(4),px(4),px(4),px(4));
  setMinimumWidth(0);setMinimumHeight(0);setFocusable(true);
  if(framed){outline.setColor(Color.TRANSPARENT);outline.setCornerRadius(px(6));setBackground(outline);}
  else setBackgroundColor(Color.TRANSPARENT);
 }
 private int px(int dp){return Math.round(dp*density);}
 void symbol(int id,int tint){
  if(id==lastId&&tint==lastTint)return;
  Drawable d=getContext().getDrawable(id).mutate();
  if(tint!=0)d.setTint(tint);
  setImageDrawable(d);lastId=id;lastTint=tint;
 }
 void stroke(int color){if(lastStroke!=color){outline.setStroke(px(1),color);lastStroke=color;}}
 void describe(String value){if(!description.equals(value)){description=value;setContentDescription(value);}}
}
