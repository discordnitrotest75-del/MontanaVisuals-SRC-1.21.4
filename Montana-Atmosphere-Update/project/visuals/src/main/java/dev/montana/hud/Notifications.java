package dev.montana.hud;
import dev.montana.core.Module;
import dev.montana.render.*;
import java.util.*;
public final class Notifications {
 private record Note(String text,long start,long until){} private static final Deque<Note> NOTES=new ArrayDeque<>();
 public static void add(String text){long now=System.currentTimeMillis();NOTES.addFirst(new Note(text,now,now+3500));while(NOTES.size()>4)NOTES.removeLast();}
 public static void moduleToggled(Module m){if(m.name.equals("Zoom")||m.name.equals("Free Look")||DynamicIsland.toggled(m))return;add(m.name+(m.isEnabled()?" включён":" выключен"));}
 public static String currentText(){long now=System.currentTimeMillis();NOTES.removeIf(n->n.until<now);return NOTES.isEmpty()?null:NOTES.peekFirst().text;}
 public static void render(){if(DynamicIsland.I!=null&&DynamicIsland.I.showsNotifications())return;long now=System.currentTimeMillis();NOTES.removeIf(n->n.until<now);float y=35;for(Note n:NOTES){
  float enter=Anim.easeOutCubic((now-n.start)*Anim.speedMul/250f),exit=Anim.easeOutCubic((n.until-now)*Anim.speedMul/300f),a=enter*exit;
  float w=Math.max(155,Font.MEDIUM.width(n.text,15)+38),x=R2D.width()-w-25+(1-a)*18;
  float old=R2D.alpha;R2D.alpha*=a;HudStyle.panel(x,y,w,34,9);R2D.circle(x+10,y+17,3,0xffffffff);Font.MEDIUM.drawMid(n.text,x+19,y+17,15,0xffecf3ff);R2D.alpha=old;y+=40*a;
 }}
}
