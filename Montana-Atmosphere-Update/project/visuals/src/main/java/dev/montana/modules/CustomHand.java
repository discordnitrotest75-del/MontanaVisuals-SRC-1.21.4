package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.MinecraftClient;
import dev.montana.gui.HandPositionScreen;
import net.minecraft.util.Hand;
import org.joml.Quaternionf;
public final class CustomHand extends Module {
 public static CustomHand I;
 final BoolSetting showHands=bool("Отображать руки и предметы",true),emptyHand=bool("Пустые руки",true),heldItem=bool("Предметы в руках",true),bright=bool("Яркость руки и предмета",false);
 final NumberSetting x=num("Смещение X",-1,1,.01,0),y=num("Смещение Y",-1,1,.01,0),z=num("Смещение Z",-1,1,.01,0),scale=num("Масштаб",.3,2,.01,1),rx=num("Поворот X",-180,180,1,0),ry=num("Поворот Y",-180,180,1,0),rz=num("Поворот Z",-180,180,1,0);
 final ButtonSetting positionEditor=button("Перетащить положение",()->{var mc=MinecraftClient.getInstance();if(mc.player!=null){setEnabled(true);mc.setScreen(new HandPositionScreen(mc.currentScreen,this));}});
 public void moveBy(double dx,double dy){x.set(x.d()+dx);y.set(y.d()+dy);}
 public void moveDepth(double dz){z.set(z.d()+dz);}
 public void resetPosition(){x.reset();y.reset();z.reset();}
 public CustomHand(){super("Custom Hand","Положение, размер и поворот руки",Category.VISUALS,"hand");I=this;}
 public static boolean hideHands(){return I!=null&&I.isEnabled()&&!I.showHands.on();}
 public static int light(int light){return I!=null&&I.isEnabled()&&I.bright.on()?15728880:light;}
 public static void apply(MatrixStack m,Hand h,boolean empty){var c=I;if(c==null||!c.isEnabled()||(empty?!c.emptyHand.on():!c.heldItem.on()))return;float side=h==Hand.MAIN_HAND?1:-1;m.translate(c.x.f()*side,c.y.f(),c.z.f());m.scale(c.scale.f(),c.scale.f(),c.scale.f());m.multiply(new Quaternionf().rotateXYZ((float)Math.toRadians(c.rx.d()),(float)Math.toRadians(c.ry.d()*side),(float)Math.toRadians(c.rz.d()*side)));}
}
