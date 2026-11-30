package dev.montana.gui;
import dev.montana.modules.Emotes;
import dev.montana.cosmetics.EmoteWheelMath;
import dev.montana.cosmetics.EmoteCatalog;
import dev.montana.render.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
/** Eight large radial targets; no tiny rectangular buttons or inherited scale/hitbox mismatch. */
public final class EmoteWheelScreen extends Screen {
 private int page;
 private int pages(){return (EmoteCatalog.size()+7)/8;}
 private String name(int slot){return EmoteCatalog.at(page*8+slot);}
 private void turn(int by){page=Math.floorMod(page+by,pages());hovered=-1;}
 private final float[] hoverAnim=new float[8];private float entrance;
 private int hovered=-1;private float cx,cy,r,inner;
 public EmoteWheelScreen(){super(Text.literal("Эмоции"));}
 @Override public boolean shouldPause(){return false;}
 @Override public void renderBackground(DrawContext c,int x,int y,float d){}
 @Override protected void applyBlur(){}
 @Override public void render(DrawContext c,int mouseX,int mouseY,float delta){
  R2D.uiScale=1;float previousAlpha=R2D.alpha;R2D.begin(c);entrance=Anim.to(entrance,1,18);R2D.alpha=previousAlpha*entrance;
  try{
   float w=R2D.width(),h=R2D.height();cx=w/2;cy=h/2;r=Math.min(215,Math.min(w*.32f,h*.35f));inner=r*.37f;
   hovered=EmoteWheelMath.slot(R2D.mx(mouseX)-cx,R2D.my(mouseY)-cy,inner,r);
   R2D.rect(0,0,w,h,0,0x88060a11);R2D.circle(cx,cy,r+2,0xee10151f);
   for(int i=0;i<8;i++){
    double mid=-Math.PI/2+i*Math.PI/4,a0=mid-Math.PI/8+.025,a1=mid+Math.PI/8-.025;
    hoverAnim[i]=Anim.to(hoverAnim[i],i==hovered?1:0,20);int col=Colors.lerp(0xff202936,0xff657185,hoverAnim[i]);
    R2D.sector(cx,cy,inner+3,r-3,a0,a1,col);
    float iconR=r*.68f,x=cx+(float)Math.cos(mid)*iconR,y=cy+(float)Math.sin(mid)*iconR;
    figure(i,x,y-3,r*.12f,i==hovered?0xffffffff:0xffd2d8e2);
    Font.MEDIUM.drawMidCentered(Integer.toString(i+1),cx+(float)Math.cos(mid)*r*.89f,cy+(float)Math.sin(mid)*r*.89f,9,0xffc2cad6);
   }
   R2D.circle(cx,cy,inner-2,0xff111720);R2D.ring(cx,cy,inner-2,1,0x33ffffff);
   Font.SEMIBOLD.drawMidCentered("СТОП",cx,cy-5,11,0xffffffff);Font.MEDIUM.drawMidCentered("клик",cx,cy+10,9,0xffaab4c3);
   Font.BOLD.drawMidCentered("ЭМОЦИИ · "+(page+1)+"/"+pages(),cx,cy-r-20,14,0xffffffff);
   String name=hovered<0?"Выбери жест":name(hovered);Font.SEMIBOLD.drawMidCentered(name,cx,cy+r+18,13,0xffffffff);
   Font.MEDIUM.drawMidCentered("1–8 / клик · Tab / ← → / колесо мыши — страницы · Esc — назад",cx,cy+r+36,9,0xffbdc5d1);
  }finally{R2D.alpha=previousAlpha;R2D.end();}
 }
 private static final float[][] ARMS={{-.7f,.2f,.6f,-1f},{-.7f,.5f,.7f,-.2f},{-.7f,-.3f,.7f,-.3f},{-.65f,-1f,.65f,-1f},{-.4f,.5f,.4f,.5f},{-.9f,-.3f,.9f,-.3f},{-.9f,-.8f,.55f,-.6f},{-.7f,-.9f,.7f,-.7f}};
 private static void figure(int slot,float x,float y,float s,int color){
  R2D.circle(x,y-s*.9f,s*.22f,color);R2D.line(x,y-s*.55f,x,y+s*.2f,2,color);
  R2D.line(x,y+s*.2f,x-s*.35f,y+s*.82f,2,color);R2D.line(x,y+s*.2f,x+s*.35f,y+s*.82f,2,color);

  float[] a=ARMS[slot];R2D.line(x,y-s*.35f,x+s*a[0],y+s*a[1],2,color);R2D.line(x,y-s*.35f,x+s*a[2],y+s*a[3],2,color);
 }
 private boolean chooseAt(double x,double y){int slot=EmoteWheelMath.slot(R2D.mx(x)-cx,R2D.my(y)-cy,inner,r);if(slot>=0){Emotes.choose(name(slot));return true;}return false;}
 @Override public boolean mouseClicked(double x,double y,int button){if(button==0){if(chooseAt(x,y))return true;if(Math.hypot(R2D.mx(x)-cx,R2D.my(y)-cy)<inner){if(Emotes.I!=null)Emotes.I.stop();close();return true;}}return super.mouseClicked(x,y,button);}
 @Override public boolean keyPressed(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_TAB||key==GLFW.GLFW_KEY_RIGHT){turn(1);return true;}if(key==GLFW.GLFW_KEY_LEFT){turn(-1);return true;}if(key>=GLFW.GLFW_KEY_1&&key<=GLFW.GLFW_KEY_8){Emotes.choose(name(key-GLFW.GLFW_KEY_1));return true;}return super.keyPressed(key,scan,mods);}
 @Override public boolean keyReleased(int key,int scan,int mods){if(Emotes.I!=null&&Emotes.I.isWheelKey(key)){if(hovered>=0)Emotes.choose(name(hovered));else close();return true;}return super.keyReleased(key,scan,mods);}
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){if(vertical!=0){turn(vertical<0?1:-1);return true;}return false;}
 @Override public void close(){if(client!=null)client.setScreen(null);}
}
