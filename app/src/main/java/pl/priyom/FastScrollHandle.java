package pl.priyom;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;

/** Narrow touch gutter, independent of pager swipes and row action buttons. */
final class FastScrollHandle extends View implements AbsListView.OnScrollListener {
 private final ListView list;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final float density;private int total,first,visible;private boolean dragging;private float grab;
 private final Runnable refreshTask=this::syncFromList;
 FastScrollHandle(Context c,ListView list){super(c);this.list=list;density=getResources().getDisplayMetrics().density;list.setOnScrollListener(this);setFocusable(true);}
 private void syncFromList(){total=list.getCount();first=list.getFirstVisiblePosition();visible=list.getChildCount();invalidate();}
 void refresh(){removeCallbacks(refreshTask);post(refreshTask);}
 @Override protected void onDetachedFromWindow(){removeCallbacks(refreshTask);super.onDetachedFromWindow();}
 private float length(){return Math.min(getHeight(),Math.max(28*density,getHeight()*Math.min(1f,(float)Math.max(1,visible)/Math.max(1,total))));}
 private float range(){return Math.max(0,getHeight()-length());}
 private float top(){return total<=visible?0:range()*Math.min(1f,Math.max(0f,(float)first/Math.max(1,total-visible)));}
 private boolean scrollable(){return total>visible&&visible>0&&getHeight()>0;}
 @Override protected void onDraw(Canvas c){super.onDraw(c);if(!scrollable())return;float width=Math.min(getWidth(),(dragging?7:4)*density),x=(getWidth()-width)/2,y=top();paint.setColor(dragging?0xff00e0e9:0x9900e0e9);c.drawRoundRect(x,y,x+width,y+length(),3*density,3*density,paint);}
 @Override public boolean onTouchEvent(MotionEvent e){
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:if(!scrollable())return false;dragging=true;getParent().requestDisallowInterceptTouchEvent(true);float y=e.getY();grab=y>=top()&&y<=top()+length()?y-top():length()/2;move(y);return true;
   case MotionEvent.ACTION_MOVE:if(dragging)move(e.getY());return dragging;
   case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:if(dragging){dragging=false;getParent().requestDisallowInterceptTouchEvent(false);invalidate();performClick();return true;}return false;
   default:return dragging;
  }
 }
 private void move(float y){int count=list.getCount();if(count==0){syncFromList();return;}int max=Math.max(0,count-visible);int pos=TableGeometry.safePosition(Math.round(Math.max(0,Math.min(1,(y-grab)/Math.max(1,range())))*max),count);if(pos>=0&&pos!=first){list.setSelectionFromTop(pos,0);first=pos;invalidate();}}
 @Override public boolean performClick(){super.performClick();return true;}
 @Override public void onScrollStateChanged(AbsListView view,int state){invalidate();}
 @Override public void onScroll(AbsListView view,int first,int visible,int total){this.first=first;this.visible=visible;this.total=total;invalidate();}
}
