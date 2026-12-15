package pl.priyom;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;
import android.view.animation.DecelerateInterpolator;

/** Three real pages in one viewport. Horizontal motion is a scroll, not a layout rebuild. */
final class SmoothPager extends ViewGroup {
 interface Listener {
  void onProgress(float position);
  void onSelected(int index);
  boolean canDrag(float screenX,float screenY);
  void onDragStarted();
 }
 private final Listener listener;
 private final int slop,minimumVelocity,maximumVelocity;
 private int selected=0,target=0,pointerId=-1;
 private float position=0f,downX,downY;
 private boolean candidate,dragging,blocked;
 private VelocityTracker velocity;
 private ValueAnimator animator;
 SmoothPager(Context context,Listener listener){
  super(context);this.listener=listener;
  ViewConfiguration config=ViewConfiguration.get(context);
  slop=config.getScaledTouchSlop();minimumVelocity=Math.max(config.getScaledMinimumFlingVelocity(),(int)(500*getResources().getDisplayMetrics().density));maximumVelocity=config.getScaledMaximumFlingVelocity();
  setClipChildren(true);setClipToPadding(true);
 }
 float position(){return position;}
 boolean isPageVisible(int page){return Math.abs(position-page)<1f;}
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  int w=MeasureSpec.getSize(widthSpec),h=MeasureSpec.getSize(heightSpec);
  setMeasuredDimension(w,h);
  int exactW=MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),exactH=MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY);
  for(int i=0;i<getChildCount();i++)getChildAt(i).measure(exactW,exactH);
 }
 @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
  int w=r-l,h=b-t;for(int i=0;i<getChildCount();i++)getChildAt(i).layout(i*w,0,(i+1)*w,h);
  scrollTo(Math.round(position*w),0);listener.onProgress(position);
 }
 private void dragTo(float dx){setPosition(Math.max(selected-1f,Math.min(selected+1f,selected-dx/Math.max(1f,getWidth()))));}
 private void setPosition(float next){position=PagerMotion.clamp(next,Math.max(1,getChildCount()));scrollTo(Math.round(position*getWidth()),0);listener.onProgress(position);}
 private void updateAccessibility(){
  for(int i=0;i<getChildCount();i++){
   View child=getChildAt(i);boolean active=i==selected;
   child.setImportantForAccessibility(active?IMPORTANT_FOR_ACCESSIBILITY_AUTO:IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
   if(child instanceof ViewGroup)((ViewGroup)child).setDescendantFocusability(active?FOCUS_AFTER_DESCENDANTS:FOCUS_BLOCK_DESCENDANTS);
  }
 }
 void setPageImmediately(int page){
  cancelAnimator();selected=target=Math.max(0,Math.min(getChildCount()-1,page));setPosition(selected);updateAccessibility();listener.onSelected(selected);
 }
 private void cancelAnimator(){
  if(animator!=null){ValueAnimator old=animator;animator=null;old.removeAllListeners();old.removeAllUpdateListeners();old.cancel();}
 }
 void animateTo(int page){
  if(getChildCount()==0)return;
  page=Math.max(0,Math.min(getChildCount()-1,page));cancelAnimator();target=page;
  if(Math.abs(position-page)<0.001f||getWidth()==0||!ValueAnimator.areAnimatorsEnabled()){setPageImmediately(page);return;}
  final int destination=page;ValueAnimator value=ValueAnimator.ofFloat(position,page);animator=value;
  value.setDuration(PagerMotion.duration(page-position));value.setInterpolator(new DecelerateInterpolator(1.7f));
  value.addUpdateListener(a->setPosition((Float)a.getAnimatedValue()));
  value.addListener(new AnimatorListenerAdapter(){@Override public void onAnimationEnd(Animator ignored){
   if(animator!=value)return;animator=null;selected=target=destination;setPosition(destination);updateAccessibility();listener.onSelected(destination);sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SCROLLED);
  }});value.start();
 }
 private void recycleVelocity(){if(velocity!=null){velocity.recycle();velocity=null;}}
 private void resetTouch(){candidate=false;dragging=false;pointerId=-1;recycleVelocity();}
 void finishMotion(){int next=animator!=null?target:selected;resetTouch();blocked=false;setPageImmediately(next);}
 void dispose(){resetTouch();blocked=false;cancelAnimator();}
 @Override public boolean dispatchTouchEvent(MotionEvent event){
  int action=event.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){
   resetTouch();blocked=animator!=null;
   if(blocked)return true;
   pointerId=event.getPointerId(0);downX=event.getX();downY=event.getY();
   candidate=getWidth()>0&&listener.canDrag(event.getRawX(),event.getRawY());
   velocity=VelocityTracker.obtain();
  }
  if(blocked){if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){blocked=false;resetTouch();}return true;}
  if(velocity!=null)velocity.addMovement(event);
  if(action==MotionEvent.ACTION_POINTER_DOWN&&dragging){animateTo(selected);resetTouch();blocked=true;return true;}
  if(action==MotionEvent.ACTION_POINTER_DOWN)candidate=false;
  boolean handled=super.dispatchTouchEvent(event);
  if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)resetTouch();
  return handled;
 }
 private boolean tryDrag(MotionEvent event){
  if(!candidate||pointerId<0)return false;int index=event.findPointerIndex(pointerId);if(index<0)return false;
  float dx=event.getX(index)-downX,dy=event.getY(index)-downY;
  if(Math.abs(dy)>slop&&Math.abs(dy)>Math.abs(dx)){candidate=false;return false;}
  if(!PagerMotion.horizontal(dx,dy,slop))return false;
  // Do not steal a gesture directed beyond the first/last page.
  if((selected==0&&dx>0)||(selected==getChildCount()-1&&dx<0))return false;
  dragging=true;listener.onDragStarted();if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);
  dragTo(dx);return true;
 }
 @Override public boolean onInterceptTouchEvent(MotionEvent event){
  if(event.getActionMasked()==MotionEvent.ACTION_MOVE)return dragging||tryDrag(event);
  return dragging;
 }
 @Override public boolean onTouchEvent(MotionEvent event){
  switch(event.getActionMasked()){
   case MotionEvent.ACTION_DOWN:return true;
   case MotionEvent.ACTION_MOVE:
    if(!dragging&&!tryDrag(event))return true;
    int index=event.findPointerIndex(pointerId);
    if(index>=0)dragTo(event.getX(index)-downX);
    return true;
   case MotionEvent.ACTION_UP:
    if(dragging){float vx=0;if(velocity!=null){velocity.computeCurrentVelocity(1000,maximumVelocity);vx=velocity.getXVelocity(pointerId);}animateTo(PagerMotion.target(selected,position,vx,minimumVelocity,getChildCount()));}
    return true;
   case MotionEvent.ACTION_CANCEL:if(dragging)animateTo(selected);return true;
   default:return true;
  }
 }
}
