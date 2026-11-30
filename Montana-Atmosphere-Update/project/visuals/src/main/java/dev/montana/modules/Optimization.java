package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GraphicsMode;
/** Reversible performance controls; does not invent frame rates. */
public final class Optimization extends Module {
 private static Optimization I;
 private final BoolSetting limit=bool("Ограничить FPS в мире",false);
 private final BoolSetting noVsync=bool("Выключить VSync в мире",false);
 private final NumberSetting fps=num("Лимит FPS",30,240,5,60);
 private final ModeSetting quality=mode("Нагрузка эффектов","Средняя","Низкая","Средняя","Высокая");
 {group("Speed Mode");}
 private final BoolSetting speed=bool("Speed Mode",false),unlimited=bool("Без лимита FPS",true),fast=bool("Быстрая графика",true),lowerChunks=bool("Ограничить дальность",false);
 private final NumberSetting chunks=num("Максимум чанков",2,32,1,8);
 private Boolean savedVsync=null;private int saved=-1,applied=-1,savedChunks=-1,appliedChunks=-1;private GraphicsMode savedGraphics=null;
 public Optimization(){super("Optimization","Реальные настройки производительности и бюджета эффектов",Category.UTILITIES,"gauge");I=this;fps.visibleIf(limit::on);unlimited.visibleIf(speed::on);fast.visibleIf(speed::on);lowerChunks.visibleIf(speed::on);chunks.visibleIf(()->speed.on()&&lowerChunks.on());}
 private static boolean speedActive(){return I!=null&&I.isEnabled()&&I.speed.on();}
 public static float fxScale(){if(speedActive()||HighFps.max())return .25f;if(HighFps.active())return HighFps.soft()?.65f:.4f;return I==null||!I.isEnabled()?1f:switch(I.quality.get()){case "Низкая"->.35f;case "Средняя"->.65f;default->1f;};}
 public static boolean lowQuality(){return speedActive()||(HighFps.active()&&!HighFps.soft())||I!=null&&I.isEnabled()&&I.quality.is("Низкая");}
 public void onTick(){var mc=MinecraftClient.getInstance();boolean inWorld=mc.player!=null,boost=inWorld&&speed.on();syncVsync(inWorld&&(noVsync.on()||boost));syncGraphics(boost&&fast.on());syncChunks(boost&&lowerChunks.on());
  if(!inWorld||(!limit.on()&&!(boost&&unlimited.on()))){restoreFps();return;}var option=mc.options.getMaxFps();if(saved<0)saved=option.getValue();else if(applied>=0&&option.getValue()!=applied)saved=option.getValue();int next=boost&&unlimited.on()?260:fps.i();if(option.getValue()!=next)option.setValue(next);applied=next;}
 private void syncVsync(boolean apply){var option=MinecraftClient.getInstance().options.getEnableVsync();if(apply){if(savedVsync==null)savedVsync=option.getValue();else if(option.getValue())savedVsync=true;if(option.getValue())option.setValue(false);}else if(savedVsync!=null){if(!option.getValue())option.setValue(savedVsync);savedVsync=null;}}
 private void syncGraphics(boolean apply){var o=MinecraftClient.getInstance().options.getGraphicsMode();if(apply){if(savedGraphics==null)savedGraphics=o.getValue();else if(o.getValue()!=GraphicsMode.FAST)savedGraphics=o.getValue();if(o.getValue()!=GraphicsMode.FAST)o.setValue(GraphicsMode.FAST);}else if(savedGraphics!=null){if(o.getValue()==GraphicsMode.FAST)o.setValue(savedGraphics);savedGraphics=null;}}
 private void syncChunks(boolean apply){var o=MinecraftClient.getInstance().options.getViewDistance();if(apply){if(savedChunks<0)savedChunks=o.getValue();else if(appliedChunks>=0&&o.getValue()!=appliedChunks)savedChunks=o.getValue();int n=Math.min(savedChunks,chunks.i());if(o.getValue()!=n)o.setValue(n);appliedChunks=n;}else if(savedChunks>=0){if(o.getValue()==appliedChunks)o.setValue(savedChunks);savedChunks=appliedChunks=-1;}}
 private void restoreFps(){if(saved>=0){var option=MinecraftClient.getInstance().options.getMaxFps();if(option.getValue()==applied)option.setValue(saved);saved=applied=-1;}}
 public void onDisable(){restoreFps();syncVsync(false);syncGraphics(false);syncChunks(false);}
}
