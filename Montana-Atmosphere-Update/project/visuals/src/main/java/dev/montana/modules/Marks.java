package dev.montana.modules;
import com.google.gson.*;
import dev.montana.Montana;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;
public final class Marks extends Module {
 record Mark(String context,String dimension,String name,double x,double y,double z){}
 final BoolSetting mouse=bool("Средняя кнопка мыши",true),death=bool("Метка смерти",true),list=bool("Список меток справа",false);
 final ColorSetting color=color("Цвет");final NumberSetting distance=num("Дальность отображения",16,512,16,256);final ArrayList<Mark> marks=new ArrayList<>();boolean wasDead,loaded;
 public Marks(){super("Marks","Метки в мире и место смерти",Category.UTILITIES,"map-pin");button("Удалить метки текущего мира",this::clearCurrent);}
 String context(){var mc=MinecraftClient.getInstance();if(mc.getServer()!=null)return "local:"+mc.getServer().getSavePath(WorldSavePath.ROOT).normalize().toString();var server=mc.getCurrentServerEntry();return server==null?"unknown":"server:"+server.address.toLowerCase(Locale.ROOT);}
 String dimension(){return MinecraftClient.getInstance().world.getRegistryKey().getValue().toString();}
 void load(){if(loaded)return;loaded=true;try{var file=Montana.dir().resolve("marks.json");if(!Files.exists(file))return;JsonArray a=JsonParser.parseString(Files.readString(file)).getAsJsonArray();for(JsonElement e:a){var o=e.getAsJsonObject();marks.add(new Mark(o.get("context").getAsString(),o.get("dimension").getAsString(),o.get("name").getAsString(),o.get("x").getAsDouble(),o.get("y").getAsDouble(),o.get("z").getAsDouble()));}}catch(Exception e){Montana.LOG.warn("Cannot read marks",e);}}
 void save(){try{Files.createDirectories(Montana.dir());Files.writeString(Montana.dir().resolve("marks.json"),new GsonBuilder().setPrettyPrinting().create().toJson(marks));}catch(Exception e){Montana.LOG.warn("Cannot save marks",e);}}
 void add(String name,double x,double y,double z){load();if(marks.size()>=300)marks.remove(0);marks.add(new Mark(context(),dimension(),name,x,y,z));save();dev.montana.hud.Notifications.add(name+": "+(int)x+" "+(int)y+" "+(int)z);dev.montana.util.Sounds.play("mark",1);}
 void clearCurrent(){var mc=MinecraftClient.getInstance();if(mc.world==null)return;load();String scope=context();marks.removeIf(m->m.context.equals(scope));save();}
 public void onTick(){var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null){wasDead=false;return;}load();boolean dead=mc.player.isDead();if(dead&&!wasDead&&death.on())add("Смерть",mc.player.getX(),mc.player.getY(),mc.player.getZ());wasDead=dead;}
 public boolean onMouse(int b,int action){var mc=MinecraftClient.getInstance();if(b!=GLFW.GLFW_MOUSE_BUTTON_MIDDLE||action!=GLFW.GLFW_PRESS||!mouse.on()||mc.world==null||mc.crosshairTarget==null||mc.crosshairTarget.getType()==HitResult.Type.MISS)return false;var p=mc.crosshairTarget.getPos();add("Метка",p.x,p.y,p.z);return true;}
 List<Mark> visible(){var mc=MinecraftClient.getInstance();if(mc.world==null||mc.player==null)return List.of();load();String scope=context(),dim=dimension();double max=distance.d()*distance.d();return marks.stream().filter(m->m.context.equals(scope)&&m.dimension.equals(dim)&&mc.player.squaredDistanceTo(m.x,m.y,m.z)<max).toList();}
 public void onRender3D(float td){
  var mc=MinecraftClient.getInstance();if(mc.player==null)return;
  for(Mark m:visible()){
   double dist=Math.sqrt(mc.player.squaredDistanceTo(m.x,m.y,m.z));double size=Math.max(.10,Math.min(.36,dist*.008));double cy=m.y+.65;
   int c=Colors.withAlpha(color.get(),210);
   double rx=W3D.rx*size,ry=W3D.ry*size,rz=W3D.rz*size,ux=W3D.ux*size,uy=W3D.uy*size,uz=W3D.uz*size;
   W3D.line(m.x+ux,cy+uy,m.z+uz,m.x+rx,cy+ry,m.z+rz,.015f,c,c);
   W3D.line(m.x+rx,cy+ry,m.z+rz,m.x-ux,cy-uy,m.z-uz,.015f,c,c);
   W3D.line(m.x-ux,cy-uy,m.z-uz,m.x-rx,cy-ry,m.z-rz,.015f,c,c);
   W3D.line(m.x-rx,cy-ry,m.z-rz,m.x+ux,cy+uy,m.z+uz,.015f,c,c);
  }
 }
 public void renderWorldLabels(float td){
  var mc=MinecraftClient.getInstance();if(mc.player==null)return;
  for(Mark m:visible()){
   double dist=Math.sqrt(mc.player.squaredDistanceTo(m.x,m.y,m.z));float size=(float)Math.max(.11,Math.min(.32,dist*.006));
   String label=m.name+"  "+(int)dist+" м";
   Font.SEMIBOLD.drawWorld(label,m.x+W3D.ux*size*2,m.y+.65+W3D.uy*size*2,m.z+W3D.uz*size*2,size,0xffeef3fb,0xffeef3fb,0,0,0,false);
  }
 }
 public void onRender2D(float td){if(!list.on())return;var mc=MinecraftClient.getInstance();if(mc.currentScreen!=null)return;var shown=visible();float y=R2D.height()*.22f;for(int i=0;i<Math.min(5,shown.size());i++){Mark m=shown.get(shown.size()-1-i);int dist=(int)Math.sqrt(mc.player.squaredDistanceTo(m.x,m.y,m.z));String s=m.name+"  "+(int)m.x+" "+(int)m.y+" "+(int)m.z+"  "+dist+" м";float w=Font.MEDIUM.width(s,13)+25;R2D.rect(R2D.width()-w-15,y,w,25,7,0xd018202c);Font.MEDIUM.drawMid(s,R2D.width()-w-4,y+12.5f,13,0xffeef4ff);y+=30;}}
}
