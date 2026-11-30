package dev.montana.gui;
import dev.montana.core.ConfigManager;
import dev.montana.modules.CustomHand;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
/** Transparent in-world editor. Drag the actual first-person model, not a placeholder. */
public final class HandPositionScreen extends Screen {
 private final Screen parent; private final CustomHand hand; private boolean dragging;
 public HandPositionScreen(Screen parent,CustomHand hand){super(Text.literal("Положение рук"));this.parent=parent;this.hand=hand;}
 @Override public boolean shouldPause(){return false;}
 @Override public void renderBackground(DrawContext ctx,int x,int y,float delta){}
 @Override protected void applyBlur(){}
 @Override public void render(DrawContext ctx,int x,int y,float delta){
  ctx.fill(12,12,Math.min(width-12,330),65,0xcc111820);
  ctx.drawTextWithShadow(textRenderer,Text.literal("Положение рук и предметов"),22,20,0xffffffff);
  ctx.drawTextWithShadow(textRenderer,Text.literal("ЛКМ: перетащить  •  Колесо: глубина"),22,35,0xffe2e9f2);
  ctx.drawTextWithShadow(textRenderer,Text.literal("R: сбросить положение  •  Esc: готово"),22,49,0xffc5cfdb);
 }
 @Override public boolean mouseClicked(double x,double y,int button){if(button==0){dragging=true;return true;}return super.mouseClicked(x,y,button);}
 @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(dragging&&button==0){hand.moveBy(dx/Math.max(1,width)*2.4,-dy/Math.max(1,height)*2.4);return true;}return super.mouseDragged(x,y,button,dx,dy);}
 @Override public boolean mouseReleased(double x,double y,int button){if(button==0){dragging=false;return true;}return super.mouseReleased(x,y,button);}
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){hand.moveDepth(vertical*.04);return true;}
 @Override public boolean keyPressed(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_R){hand.resetPosition();return true;}return super.keyPressed(key,scan,mods);}
 @Override public void close(){ConfigManager.saveState();if(client!=null)client.setScreen(parent);}
}
