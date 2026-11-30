package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
/** Client-only configurable previews: filled surfaces and outside edges, never a voxel grid. */
public final class ItemZones extends Module {
 private final ModeSetting kind=mode("Предмет","Автоматически","Автоматически","Трапка","Пласт","Явная пыль");
 private final ModeSetting trapOrientation=mode("Положение трапки","По взгляду","По взгляду","По стороне блока","Горизонтально","Боком X","Боком Z");
 private final ModeSetting orientation=mode("Положение пласта","По взгляду","По взгляду","По стороне блока","Горизонтально","Боком X","Боком Z");
 private final BoolSetting fill=bool("Заливка",true),edges=bool("Внешний контур",true);
 private final ColorSetting fillColor=color("Цвет заливки"),edgeColor=color("Цвет контура");
 private final NumberSetting fillOpacity=num("Непрозрачность заливки",.02,.65,.01,.14),edgeOpacity=num("Непрозрачность контура",.1,1,.05,.85),lineWidth=num("Толщина контура",.01,.15,.005,.035);
 {group("Размеры FunTime / скин трапки");}
 private final NumberSetting trapSize=num("Ширина трапки",3,11,1,5),trapHeight=num("Высота трапки",2,8,1,4),platformSize=num("Ширина пласта",3,11,1,5),dustRadius=num("Радиус пыли",1,20,1,10),reach=num("Дальность пласта",2,8,.5,4);
 private final NumberSetting dustHeight=num("Высота границы пыли",1,8,1,3);
 private final TextSetting trap=text("Название трапки","трап"),platform=text("Название пласта","пласт"),dust=text("Название пыли","явная");
 private final NumberSetting offsetX=num("Смещение зоны X",-6,6,1,0),offsetY=num("Смещение зоны Y",-6,6,1,0),offsetZ=num("Смещение зоны Z",-6,6,1,0);
 private final double[] cachedBounds=new double[6];private boolean haveBounds;private int bx,by,bz,bw,bh,bd,ba;
 public ItemZones(){super("Item Zones","FunTime: заливка и контур зон; размеры и ориентация настраиваются под скин",Category.VISUALS,"box");fillColor.visibleIf(fill::on);fillOpacity.visibleIf(fill::on);edgeColor.visibleIf(edges::on);edgeOpacity.visibleIf(edges::on);lineWidth.visibleIf(edges::on);}
 private int selected(){var p=MinecraftClient.getInstance().player;if(p==null)return -1;if(!kind.is("Автоматически"))return kind.index()-1;
  for(Hand hand:Hand.values()){ItemStack stack=p.getStackInHand(hand);if(stack.isEmpty())continue;String name=stack.getName().getString().replaceAll("§.","").toLowerCase(java.util.Locale.ROOT);
   String[] words={trap.get(),platform.get(),dust.get()};for(int i=0;i<words.length;i++)if(!words[i].isBlank()&&name.contains(words[i].toLowerCase(java.util.Locale.ROOT)))return i;}return -1;
 }
 private static int axis(ModeSetting mode,BlockHitResult hit,float pitch,float yaw){
  if(mode.is("Горизонтально"))return 1;if(mode.is("Боком X"))return 0;if(mode.is("Боком Z"))return 2;
  if(mode.is("По стороне блока")&&hit!=null)return switch(hit.getSide().getAxis()){case X->0;case Y->1;case Z->2;};
  if(Math.abs(pitch)>45)return 1;
  return Math.abs(Math.cos(Math.toRadians(yaw)))>=Math.abs(Math.sin(Math.toRadians(yaw)))?2:0;
 }
 @Override public void onRender3D(float td){var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null||(!fill.on()&&!edges.on()))return;int type=selected();if(type<0)return;
  var p=mc.player.getLerpedPos(td);int previous=W3D.blend;boolean previousSolid=W3D.solid;W3D.solid=false;W3D.blend=W3D.ALPHA;
  try{int fc=Colors.mulAlpha(fillColor.get(),fillOpacity.f()),ec=Colors.mulAlpha(edgeColor.get(),edgeOpacity.f());
   if(type==2){cylinder(p.x,p.y+.012,p.z,dustRadius.d(),dustHeight.d(),fc,ec);return;}
   var hit=mc.player.raycast(reach.d(),td,false);BlockHitResult block=hit instanceof BlockHitResult b&&hit.getType()==HitResult.Type.BLOCK?b:null;
   double x=Math.floor(p.x)+.5,y=Math.floor(p.y)-1+trapHeight.d()*.5,z=Math.floor(p.z)+.5;
   int width=trapSize.i(),height=trapHeight.i(),depth=width,a=axis(trapOrientation,block,mc.player.getPitch(td),mc.player.getYaw(td));
   if(type==1){width=depth=platformSize.i();height=1;a=axis(orientation,block,mc.player.getPitch(td),mc.player.getYaw(td));
    if(block!=null){var pos=block.getBlockPos().offset(block.getSide());x=pos.getX()+.5;y=pos.getY()+.5;z=pos.getZ()+.5;}
    else{var direction=mc.player.getRotationVec(td);x=Math.floor(p.x+direction.x*2)+.5;y=Math.floor(p.y)+1.5;z=Math.floor(p.z+direction.z*2)+.5;}
   }
   x+=offsetX.i();y+=offsetY.i();z+=offsetZ.i();
   int ix=(int)Math.floor(x),iy=(int)Math.floor(y),iz=(int)Math.floor(z);
   if(!haveBounds||ix!=bx||iy!=by||iz!=bz||width!=bw||height!=bh||depth!=bd||a!=ba){bx=ix;by=iy;bz=iz;bw=width;bh=height;bd=depth;ba=a;haveBounds=true;double[] value=dev.montana.fx.ZoneBounds.box(x,y,z,width,height,depth,a);System.arraycopy(value,0,cachedBounds,0,6);}
   double[] v=cachedBounds;double y0=v[1]+.012,y1=v[4]+.012;
   if(fill.on())box(v[0],y0,v[2],v[3],y1,v[5],fc);
   if(edges.on())W3D.boxEdges(v[0],y0,v[2],v[3],y1,v[5],lineWidth.f(),ec);
  }finally{W3D.blend=previous;W3D.solid=previousSolid;}
 }
 private static void box(double x,double y,double z,double X,double Y,double Z,int c){
  W3D.quad(x,y,z,X,y,z,X,y,Z,x,y,Z,c,c,c,c);W3D.quad(x,Y,z,x,Y,Z,X,Y,Z,X,Y,z,c,c,c,c);
  W3D.quad(x,y,z,x,Y,z,X,Y,z,X,y,z,c,c,c,c);W3D.quad(x,y,Z,X,y,Z,X,Y,Z,x,Y,Z,c,c,c,c);
  W3D.quad(x,y,z,x,y,Z,x,Y,Z,x,Y,z,c,c,c,c);W3D.quad(X,y,z,X,Y,z,X,Y,Z,X,y,Z,c,c,c,c);
 }
 private void cylinder(double x,double y,double z,double radius,double height,int fc,int ec){
  final int n=96;for(int i=0;i<n&&fill.on();i++){double a=Math.PI*2*i/n,b=Math.PI*2*(i+1)/n,x0=x+Math.cos(a)*radius,z0=z+Math.sin(a)*radius,x1=x+Math.cos(b)*radius,z1=z+Math.sin(b)*radius;
   W3D.quad(x0,y,z0,x0,y+height,z0,x1,y+height,z1,x1,y,z1,fc,fc,fc,fc);
   W3D.quad(x,y,z,x1,y,z1,x0,y,z0,x,y,z,fc,fc,fc,fc);W3D.quad(x,y+height,z,x0,y+height,z0,x1,y+height,z1,x,y+height,z,fc,fc,fc,fc);
  }if(edges.on()){W3D.ringH(x,y,z,radius,lineWidth.f(),n,0,ec);W3D.ringH(x,y+height,z,radius,lineWidth.f(),n,0,ec);}
 }
}
