package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
public final class ItemPhysics extends Module {
 public static ItemPhysics I;
 public final BoolSetting spin=bool("Вращение в воздухе",true);
 public final NumberSetting speed=num("Скорость вращения",0.1,3.0,0.1,1.0);
 public ItemPhysics(){super("Item Physics","Положение и вращение выброшенных предметов",Category.VISUALS,"box");I=this;}
}
