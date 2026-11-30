package dev.montana.cosmetics;
/** Preserve rotations past +/-pi rather than clipping a moving joint at a hard limit. */
public final class EmotePoseMath{private EmotePoseMath(){}public static float angle(float value){return Float.isFinite(value)?(float)Math.IEEEremainder(value,Math.PI*2):0;}}
