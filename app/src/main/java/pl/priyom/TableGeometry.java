package pl.priyom;
/** Header and rows share a fixed action slot and a non-overlapping scroll gutter. */
final class TableGeometry {
 static final int GUTTER_DP=12,PADDING_DP=3,ACTION_MARGIN_DP=2;
 static final float STATION=0.84f,QTH=1.04f,FREQ=1.20f,UTC=1.04f,LAST=1.46f;
 static int actionSize(boolean landscape){return landscape?34:40;}
 static int actionSlot(boolean landscape){return actionSize(landscape)+2*ACTION_MARGIN_DP;}
 static int headerHeight(boolean landscape){return landscape?26:34;}
 static int contentHeight(boolean landscape){return landscape?38:49;}
 private TableGeometry(){}
}
