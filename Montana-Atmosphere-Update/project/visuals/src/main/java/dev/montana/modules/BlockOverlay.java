package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
public final class BlockOverlay extends Module {
 final ModeSetting pattern=mode("Узор","Gradient","Gradient","Space","Web","Waves","Grid","Hex","Aurora","Plasma","Scan","Galaxy","Fire","Matrix","Marble","Doppler","Tiger","Fade","Carbon","Rainbow","Crystal");
 final ColorSetting color=color("Цвет"),color2=color("Второй цвет",ColorSetting.Mode.CUSTOM,0xff22d3ee),color3=color("Третий цвет",ColorSetting.Mode.CUSTOM,0xfff0d8ff);
 final BoolSetting readable=bool("Различимость узоров",true);
 final NumberSetting opacity=num("Прозрачность",0,1,.05,.35),scale=num("Масштаб узора",.2,5,.1,1),speed=num("Скорость",0,4,.1,1),line=num("Толщина контура",.005,.06,.005,.015);
 final BoolSetting outline=bool("Контур",true),wave=bool("Пульсация",false),running=bool("Бегущий свет",false);
 public BlockOverlay(){super("Block Overlay","Шейдерные узоры на гранях блока",Category.VISUALS,"box");color.set(0xff508dff);color2.set(0xff22d3ee);color3.set(0xfff0d8ff);button("Восстановить контрастную палитру",()->{color.set(0xff508dff);color2.set(0xff22d3ee);color3.set(0xfff0d8ff);readable.set(true);});}
 public void onRender3D(float delta){var mc=MinecraftClient.getInstance();if(mc.world==null||!(mc.crosshairTarget instanceof BlockHitResult hit)||hit.getType()!=HitResult.Type.BLOCK)return;var pos=hit.getBlockPos();if(mc.world.getBlockState(pos).isAir())return;int c=color.get(),c2=dev.montana.fx.PatternPalette.secondary(c,color2.get(),readable.on());W3D.patternBox(pos.getX(),pos.getY(),pos.getZ(),pattern.index(),scale.f(),speed.f(),opacity.f(),c,c2,color3.get(),running.on(),wave.on());if(outline.on())W3D.boxEdges(pos.getX()-.005,pos.getY()-.005,pos.getZ()-.005,pos.getX()+1.005,pos.getY()+1.005,pos.getZ()+1.005,line.f(),c);}
}
