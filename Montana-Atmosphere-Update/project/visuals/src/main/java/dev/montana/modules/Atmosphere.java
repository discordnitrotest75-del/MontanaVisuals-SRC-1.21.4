package dev.montana.modules;

import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.world.World;

/** Визуальные настройки не изменяют состояние мира и не перезаписывают сетевые данные. */
public final class Atmosphere extends Module {
 public static Atmosphere I;
 private final BoolSetting timeOn=bool("Менять время",false);
 private final NumberSetting time=num("Время суток",0,23999,100,13000);
 private final ModeSetting weather=mode("Погода","Не менять","Не менять","Ясно","Дождь","Гроза");
 private final ModeSetting skyQuality=mode("Качество неба","Сбалансированное","Экономное","Сбалансированное","Высокое");
 private final BoolSetting skyTint=bool("Цвет неба",false);
 private final ColorSetting skyColor=color("Палитра неба",ColorSetting.Mode.CUSTOM,0xff8fbfff);
 private final NumberSetting skyMix=num("Сила цвета неба",0,1,.05,.5);
 private final ModeSetting skyShader=mode("Шейдер неба","Выключен","Выключен","Галактика","Аврора","Закат","Космос","Туманность","Облака: рассвет","Облака: день","Облака: закат","Метель: серое небо","Золотая дымка","Красный сумрак","Холодный закат");
 private final NumberSetting skyShaderStrength=num("Яркость шейдера неба",0,1,.05,.6);
 private final NumberSetting skyAnimationSpeed=num("Скорость анимации неба",0,3,.05,.65);
 private final NumberSetting skySaturation=num("Насыщенность неба",0,1,.05,.65),skyHorizon=num("Мягкий горизонт",0,1,.05,.7),skyStars=num("Яркость звёзд",0,1,.05,.6);
 private final BoolSetting fog=bool("Мягкий туман",false);
 private final ColorSetting fogColor=color("Цвет тумана",ColorSetting.Mode.CUSTOM,0xffa8bed7);
 private final NumberSetting fogStart=num("Начало тумана",0,96,1,18),fogEnd=num("Дальность тумана",12,160,1,72),fogMix=num("Насыщенность тумана",0,1,.05,.35);
 private final BoolSetting realFog=bool("Реалистичный туман",true);
 private long skyClock;private double skyPhase;
 private final org.joml.Matrix4f inverseViewProjection=new org.joml.Matrix4f();
 public Atmosphere(){super("Atmosphere","Локальное время, погода и мягкий туман",Category.VISUALS,"sunrise");I=this;button("Пресет: метель по референсу",()->reference("winter"));button("Пресет: золотая дымка",()->reference("gold"));button("Пресет: красный сумрак",()->reference("red"));button("Пресет: холодный закат",()->reference("cold"));button("Пресет: розовый туман",()->{fog.set(true);fogColor.set(0xffff6fae);fogStart.set(5.0);fogEnd.set(40.0);fogMix.set(.9);skyTint.set(true);skyColor.set(0xffff78b5);skyMix.set(.7);setEnabled(true);dev.montana.core.ConfigManager.saveState();});button("Пресет: зимний вечер",()->{skyShader.set("Облака: день");skyShaderStrength.set(.55);fog.set(true);fogColor.set(0xffaab2e4);fogStart.set(4.0);fogEnd.set(60.0);fogMix.set(.6);skyTint.set(true);skyColor.set(0xff9aa3de);skyMix.set(.45);realFog.set(true);setEnabled(true);dev.montana.core.ConfigManager.saveState();});skyShaderStrength.visibleIf(()->!skyShader.is("Выключен"));skyAnimationSpeed.visibleIf(()->!skyShader.is("Выключен"));skySaturation.visibleIf(()->!skyShader.is("Выключен"));skyHorizon.visibleIf(()->!skyShader.is("Выключен"));skyStars.visibleIf(()->skyShader.is("Галактика")||skyShader.is("Аврора")||skyShader.is("Космос")||skyShader.is("Туманность")||skyShader.is("Закат"));skyColor.visibleIf(skyTint::on);skyMix.visibleIf(skyTint::on);fogColor.visibleIf(fog::on);fogStart.visibleIf(fog::on);fogEnd.visibleIf(fog::on);fogMix.visibleIf(fog::on);}
 public void reference(String preset){
  timeOn.set(true);time.set(preset.equals("winter")?6000.0:preset.equals("red")?13500.0:12200.0);
  skyShader.set(switch(preset){case "gold"->"Золотая дымка";case "red"->"Красный сумрак";case "cold"->"Холодный закат";default->"Метель: серое небо";});
  skyShaderStrength.set(.95);skyAnimationSpeed.set(.45);skySaturation.set(preset.equals("red")?.85:.65);skyStars.set(preset.equals("red")?.35:.15);skyHorizon.set(.85);skyTint.set(false);weather.set("Ясно");fog.set(true);realFog.set(true);fogStart.set(5.0);fogEnd.set(preset.equals("winter")?64.0:96.0);fogMix.set(.68);
  fogColor.set(switch(preset){case "gold"->0xffd7c396;case "red"->0xff583024;case "cold"->0xffadb7d4;default->0xffb6c4d7;});
  if(Snowfall.I!=null){if(preset.equals("winter"))Snowfall.I.reference();else Snowfall.I.setEnabled(false);}
  if(ScreenBokeh.I!=null){if(preset.equals("gold"))ScreenBokeh.I.golden();else ScreenBokeh.I.setEnabled(false);}
  setEnabled(true);dev.montana.core.ConfigManager.saveState();
 }
 public void onRender3D(float td){
  long nano=System.nanoTime();double seconds=skyClock==0?0:Math.max(0,(nano-skyClock)/1_000_000_000.0);skyClock=nano;skyPhase=dev.montana.fx.SkyMotion.advance(skyPhase,seconds,skyAnimationSpeed.f());
  var mc=MinecraftClient.getInstance();if(skyShader.is("Выключен")||mc.world==null||mc.world.getRegistryKey()!=World.OVERWORLD||mc.gameRenderer.getCamera().getSubmersionType()!=CameraSubmersionType.NONE)return;
  if(dev.montana.render.Shaders.program(dev.montana.render.Shaders.SKY)==null)return;
  var inv=inverseViewProjection.set(com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix()).mul(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix()).invert();
  com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();com.mojang.blaze3d.systems.RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);com.mojang.blaze3d.systems.RenderSystem.depthMask(false);com.mojang.blaze3d.systems.RenderSystem.disableCull();com.mojang.blaze3d.systems.RenderSystem.enableBlend();com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
  try{
   var p=dev.montana.render.Shaders.use(dev.montana.render.Shaders.SKY);dev.montana.render.Shaders.set(p,"InvViewProj",inv);dev.montana.render.Shaders.set(p,"SkyParams",(float)skyPhase,skyShader.index()-1,skyShaderStrength.f(),skyAnimationSpeed.f());dev.montana.render.Shaders.setColor(p,"SkyTint",skyColor.get());dev.montana.render.Shaders.set(p,"SkyVisual",skySaturation.f(),skyHorizon.f(),skyStars.f(),Math.min(dev.montana.modules.Optimization.fxScale(),skyQuality.is("Высокое")?1f:skyQuality.is("Экономное")?.25f:.65f));
   var b=net.minecraft.client.render.Tessellator.getInstance().begin(net.minecraft.client.render.VertexFormat.DrawMode.QUADS,net.minecraft.client.render.VertexFormats.POSITION_TEXTURE_COLOR);
   b.vertex(-1,-1,1).texture(0,0).color(-1);b.vertex(1,-1,1).texture(1,0).color(-1);b.vertex(1,1,1).texture(1,1).color(-1);b.vertex(-1,1,1).texture(0,1).color(-1);net.minecraft.client.render.BufferRenderer.drawWithGlobalProgram(b.end());
  } finally {com.mojang.blaze3d.systems.RenderSystem.depthMask(true);com.mojang.blaze3d.systems.RenderSystem.enableCull();com.mojang.blaze3d.systems.RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();com.mojang.blaze3d.systems.RenderSystem.disableBlend();}
 }
 public int skyColor(int original){if(!isEnabled()||!skyTint.on())return original;return dev.montana.render.Colors.lerp(original|0xff000000,skyColor.get()|0xff000000,skyMix.f());}
 public boolean visualTime(){return isEnabled()&&timeOn.on();}
 public long timeOfDay(){return time.i();}
 public float rain(float original){if(!isEnabled())return original;return switch(weather.get()){case "Ясно"->0;case "Дождь","Гроза"->1;default->original;};}
 public float thunder(float original){if(!isEnabled())return original;return switch(weather.get()){case "Ясно","Дождь"->0;case "Гроза"->1;default->original;};}
 public org.joml.Vector4f fogColor(org.joml.Vector4f original,Camera camera) {
  var mc=MinecraftClient.getInstance();
  if(!isEnabled()||!fog.on()||mc.world==null||mc.world.getRegistryKey()!=World.OVERWORLD||camera.getSubmersionType()!=CameraSubmersionType.NONE)return original;
  if(camera.getFocusedEntity() instanceof net.minecraft.entity.LivingEntity living && (living.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS)||living.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.DARKNESS)))return original;
  float a=fogMix.f();int c=fogColor.get();
  return new org.joml.Vector4f(original.x+(((c>>16)&255)/255f-original.x)*a,original.y+(((c>>8)&255)/255f-original.y)*a,original.z+((c&255)/255f-original.z)*a,original.w);
 }
 public Fog fog(Fog original,Camera camera,BackgroundRenderer.FogType type){
  var mc=MinecraftClient.getInstance();
  if(!isEnabled()||!fog.on()||mc.world==null||mc.world.getRegistryKey()!=World.OVERWORLD||camera.getSubmersionType()!=CameraSubmersionType.NONE||type!=BackgroundRenderer.FogType.FOG_TERRAIN||original.end()<12)return original;
  float storm=Snowfall.storm();
  float end=Math.min(original.end(),Math.max(fogEnd.f(),fogStart.f()+8));end=Math.max(16,end*(1-storm*.16f));
  float start=Math.min(fogStart.f(),end-8);
  if(realFog.on()){float r=mc.world.getRainGradient(1f),th=mc.world.getThunderGradient(1f);float hf=(float)Math.max(0,Math.min(1,(camera.getPos().y-62)/80));end=Math.max(16,end*(1f-.30f*r-.15f*th)*(1f+hf*.8f));start=Math.min(start,end*.06f);}
  return new Fog(start,end,original.shape(),original.red(),original.green(),original.blue(),original.alpha());
 }
}
