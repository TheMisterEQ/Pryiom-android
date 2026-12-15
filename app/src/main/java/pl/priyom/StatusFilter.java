package pl.priyom;
/** The same filter value drives the header, advanced dialog and predicate. */
final class StatusFilter {
 static final int ALL=0,YES=1,NO=2;
 static int quickToggle(int value){return value==ALL?YES:value==YES?NO:ALL;}
 static boolean matches(int value,boolean present){return value==ALL||value==(present?YES:NO);}
 static boolean qualityMatches(int value,int quality){return value==ALL||value==quality;}
 private StatusFilter(){}
}
