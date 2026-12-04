package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.Colors;
/** Shared appearance settings. Theme colors never recurse through the Client color mode. */
public class ThemeModule extends Module {
 public static ThemeModule I;
 public final ModeSetting wallpaper=mode("Фон меню", "Стандартные", "Стандартные", "Свой файл");
 public final NumberSetting wallpaperBlur=num("Размытие обоев",0,1,.05,0), wallpaperSpeed=num("Скорость обоев",.25,2,.05,1);
 public final ModeSetting animations=mode("Анимации меню","Высокая","Высокая","Средняя","Низкая","Выкл");
 public final ModeSetting menuLanguage=mode("Язык меню","RU","RU","EN","UK","DE","FR","ES","IT","PL","TR","JP");
 public final ModeSetting helloStyle=mode("Стиль приветствия","Буквы","Буквы","iOS");
 public final BoolSetting hoverGlow=bool("Свечение при наведении",true), clockGlow=bool("Свечение часов",false), islandWeather=bool("Погода в островке",true), islandMusic=bool("Музыка в островке",true);
 public final NumberSetting glowStrength=num("Сила свечения",.2,2,.05,1);
 public final BoolSetting hello=bool("Приветствие Hello",true), helloSound=bool("Звук приветствия",true), clock24=bool("24-часовой формат",true);
 public final ModeSetting timeZone=mode("Часовой пояс меню","Системный",zones()), clockFont=mode("Шрифт часов","Rounded","Rounded","Inter","Inter Bold","Unbounded","Mono","Pixel","Caveat"), helloFont=mode("Шрифт приветствия","Inter","Inter","Inter Semibold","Rounded","Unbounded","Caveat","Pacifico","Pixel");
 public final ModeSetting hudStyle=mode("Стиль HUD","Минимализм","Обычный","Минимализм");
 public final ModeSetting descriptionLanguage=mode("Язык описаний","Русский","Русский","English");
 public final ModeSetting preset=mode("Тема","Midnight","Обычная","Midnight","Новогодняя");
 public final ColorSetting primary=color("Основной акцент",ColorSetting.Mode.CUSTOM,0xffaaaaaa),secondary=color("Второй акцент",ColorSetting.Mode.CUSTOM,0xffffffff);
 public final TextSetting weatherCity=text("Город для погоды на экране входа", "");
 public final BoolSetting rememberMenu=bool("Запоминать место в меню",true);
 public final BoolSetting glass=bool("Liquid Glass",true), blur=bool("Размытие фона",true), hudGlass=bool("Размытие стекла HUD",true), sounds=bool("Звуки",true);
 public final BoolSetting hoverSounds=bool("Звук наведения",false);
 public final NumberSetting hudOpacity=num("Непрозрачность HUD",.4,1,.05,.85);
 public final BoolSetting hudSnow=bool("Снег на HUD",false), menuSnow=bool("Снег в меню и на обоях",false);
 public final NumberSetting snowAmount=num("Количество снега",.3,2,.1,1), snowWind=num("Ветер снега",0,1,.05,.3);
 public final NumberSetting panelOpacity=num("Прозрачность панелей",.25,1,.05,.6), dim=num("Затемнение за меню",0,.85,.05,.5), border=num("Яркость обводки",0,.6,.05,.25), rounded=num("Скругление панелей",.5,1.5,.05,1);
 public final NumberSetting volume=num("Громкость",0,1,0.05,0.2), scale=num("Масштаб HUD",0.5,2,0.05,1),menuScale=num("Масштаб меню",.7,1.6,.05,1),speed=num("Скорость анимаций",0.2,3,0.1,1);
 public ThemeModule(){super("Theme","Цвета, стекло, размеры и анимации интерфейса",Category.UTILITIES,"palette");I=this;settings.remove(wallpaper);settings.remove(helloStyle);settings.remove(helloFont);settings.remove(primary);settings.remove(secondary);button("Применить оформление Montana",this::applyMontanaLook);button("Все эффекты: белый цвет",()->{for(var module:dev.montana.core.ModuleManager.all())if(module!=this)for(var setting:module.settings)if(setting instanceof dev.montana.core.ColorSetting c)c.set(0xffffffff);dev.montana.core.ConfigManager.saveState();});setEnabledSilent(true);}
 public void applyMontanaLook(){wallpaper.set("Стандартные");preset.set("Midnight");hudSnow.set(false);menuSnow.set(false);hoverSounds.set(false);volume.set(Math.min(.2,volume.get()));}
 public int accent(){return preset.is("Новогодняя")?0xff5a6a:preset.is("Midnight")?0xf2f2f5:0x80b9dd;}
 public int accent2(){return preset.is("Новогодняя")?0xffd38a:preset.is("Midnight")?0xffffff:0xc9e5f7;}
 private static String[] zones(){String[] z=new String[28];z[0]="Системный";for(int i=1;i<28;i++)z[i]=String.format(java.util.Locale.ROOT,"UTC%+d",i-13);return z;}
 public float hudScale(){return scale.f();}
 /** Full menu motion; false for "Низкая"/"Выкл" and weak-PC settings, where the wallpaper switches to its lighter animation. */
 public boolean menuMotion(){return !animations.is("Низкая")&&!animations.is("Выкл")&&!Optimization.lowQuality();}
 public boolean needsHudBlur(){return glass.on()&&blur.on()&&!(Optimization.lowQuality()&&net.minecraft.client.MinecraftClient.getInstance().currentScreen==null);}
 public int panelTint(){return Colors.withAlphaF(preset.is("Новогодняя")?0x16233a:preset.is("Midnight")?0x0c0c0e:0x181d26,panelOpacity.f());}
 public int borderColor(){return Colors.withAlphaF(0xffffff,border.f());}
 public void onTick(){dev.montana.render.Anim.speedMul=speed.f();}
}
