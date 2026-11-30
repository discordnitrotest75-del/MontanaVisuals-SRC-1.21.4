package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import java.util.*;
public final class SpatialModules {
 public static void register(){ModuleManager.register(new HitBubble());}
 static final class HitBubble extends Module {
  final ModeSetting style=mode("Стиль","Сфера","Сфера","Кольца","Галактика");final ColorSetting color=color("Цвет");final NumberSetting size=num("Размер",.2,3,.1,1),duration=num("Длительность",.2,3,.1,.8);
  final Deque<Bubble> bubbles=new ArrayDeque<>();record Bubble(double x,double y,double z,long at){}
  HitBubble(){super("Hit Bubble","Сферы, кольца и галактика при ударе",Category.VISUALS,"circle");}
  public void onDisable(){bubbles.clear();}
  public void onAttack(Entity e){bubbles.add(new Bubble(e.getX(),e.getY()+e.getHeight()*.55,e.getZ(),System.currentTimeMillis()));while(bubbles.size()>25)bubbles.removeFirst();}
  public void onRender3D(float delta){long now=System.currentTimeMillis();bubbles.removeIf(b->now-b.at>duration.d()*1000);for(Bubble b:bubbles){float t=(float)((now-b.at)/(duration.d()*1000)),ease=1-(float)Math.pow(1-t,3);double r=(.15+ease*.9)*size.d();int c=Colors.mulAlpha(color.get(),1-t);if(style.is("Сфера"))W3D.dotSphere(b.x,b.y,b.z,r,8,16,.045f,now/1000.,c,0);else if(style.is("Галактика")){float gs=(float)((.25+.55*ease)*size.d());W3D.galaxy(b.x,b.y,b.z,gs,(float)(now*.004),c);}else for(int i=0;i<3;i++)W3D.ringH(b.x,b.y+(i-1)*.12,b.z,r*(.65+i*.17),.04f,40,0,c);}}
 }
}
