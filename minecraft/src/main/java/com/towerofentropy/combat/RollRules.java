package com.towerofentropy.combat;
/** Pure server policy, independent of either visual backend. */
public final class RollRules {
 public static final double BASE_DISTANCE=3.75, DEFAULT_MULTIPLIER=1.5, DISTANCE=BASE_DISTANCE*DEFAULT_MULTIPLIER;
 public static final int MOVE_TICKS=14, INVULNERABLE_FROM=3, INVULNERABLE_UNTIL=17,
         RECOVERY_TICKS=INVULNERABLE_UNTIL;
 public static boolean invulnerable(long elapsed) {
  return elapsed >= INVULNERABLE_FROM && elapsed < INVULNERABLE_UNTIL;
 }
 public static final double SPEED=DISTANCE/MOVE_TICKS;
 public record Direction(double x,double z){}
 public static double maximumStep(double distance) {
  // Two client movement steps can reach the server in the same tick.
  return Math.max(.8, 2 * distance / MOVE_TICKS + .12);
 }
 public static boolean movementAllowed(double progress,double lateral,double step,double rise,double maxDistance){return Double.isFinite(progress)&&Double.isFinite(lateral)&&Double.isFinite(step)&&Double.isFinite(rise)&&progress<=maxDistance+.15&&progress>=-.35&&lateral>=0&&lateral<=.35&&step>=0&&step<=maximumStep(maxDistance)&&rise<=.7;}
 public static Direction direction(float left,float forward,float yaw){
  if(!Float.isFinite(left)||!Float.isFinite(forward)||!Float.isFinite(yaw)||Math.abs(left)>1||Math.abs(forward)>1)return null;
  double length=Math.hypot(left,forward);if(length<1e-5){forward=1;length=1;}
  double r=Math.toRadians(yaw),x=(left*Math.cos(r)-forward*Math.sin(r))/length,z=(forward*Math.cos(r)+left*Math.sin(r))/length;
  return new Direction(x,z);
 }
}
