package dev.montana.modules;
import dev.montana.core.Category;
import dev.montana.core.Module;
/** Suppresses only the camera tilt from taking damage. */
public final class NoHurtCam extends Module {
 public static NoHurtCam I;
 public NoHurtCam(){super("No HurtCam","Убирает наклон камеры при получении урона",Category.VISUALS,"eye-off");I=this;}
}
