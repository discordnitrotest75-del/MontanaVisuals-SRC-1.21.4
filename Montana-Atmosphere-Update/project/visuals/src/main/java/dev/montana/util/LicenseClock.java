package dev.montana.util;
/** Monotonic session floor. Does not pretend an offline client can enforce remote revocation. */
public final class LicenseClock {
 private static final long START_EPOCH=System.currentTimeMillis()/1000,START_NANO=System.nanoTime();
 private static long latest=START_EPOCH;
 private LicenseClock(){}
 public static synchronized long now(){long floor=START_EPOCH+Math.max(0,(System.nanoTime()-START_NANO)/1_000_000_000L);latest=Math.max(latest,Math.max(System.currentTimeMillis()/1000,floor));return latest;}
}
