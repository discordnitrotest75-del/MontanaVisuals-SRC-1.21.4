package dev.montana.modules;

import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.util.Identifier;

/** Original local cape textures and pixel-model wings. */
public final class Cosmetics extends Module {
 private final BoolSetting userBadge=bool("Значок M в Tab (локально)",true);
 private final BoolSetting featherDetail=bool("Крылья: дополнительная детализация",false);
 private final ModeSetting coat=mode("Верхняя одежда","Нет","Нет","Дождевик: Лёд","Дождевик: Графит","Парка: Север");
 public boolean badge(){return isEnabled()&&userBadge.on();}
 public boolean detailedWings(){return isEnabled()&&(featherDetail.on()||style.get().endsWith(" +"));}
 public String coat(){return isEnabled()?coat.get():"Нет";}

 private final ModeSetting style=mode("Вариант косметики","Серебряный",dev.montana.cosmetics.CapeCatalog.styles());
 private final ModeSetting head=mode("Головной убор","Нет","Нет","Кепка","Корона","Венок","Шляпа","Кошачьи ушки","Кроличьи ушки","Рожки","Шапка","Шапка Санты","Рожки оленя","Наушники","Шляпа мага","Снежная корона","Колпак эльфа","Снеговик на голове");
 private final ModeSetting glasses=mode("Очки","Нет","Нет","Тёмные","Фиолетовые","Защитные");
 private final ModeSetting backpack=mode("Рюкзак","Нет","Нет","Классический","Кристалл","Мини-рюкзак","Техно","Подарок","Мини-ёлка","Гирлянда","Шарф","Шарф: Север","Крипер-рюкзак","Пчела","Снеговик-рюкзак","Праздничные сани","Колокольчики");
 public String selectedSlot(int slot){return switch(slot){case 1->head();case 2->glasses();case 3->backpack();case 6->coat();default->selectedStyle();};}
 public String head(){return isEnabled()?head.get():"Нет";} public String glasses(){return isEnabled()?glasses.get():"Нет";} public String backpack(){return isEnabled()?backpack.get():"Нет";}
 public void chooseSlot(int slot,String value){switch(slot){case 1->head.set(value);case 2->glasses.set(value);case 3->backpack.set(value);case 6->coat.set(value);}if(!value.equals("Нет"))setEnabled(true);}
 public Cosmetics(){super("Cosmetics","Локальные плащи и крылья в стиле Minecraft",Category.COSMETICS,"sparkles");}
 public String selectedStyle(){return isEnabled()?style.get():"Нет";}
 public void choose(String value){if(value.equals("Нет")){style.set("Нет");return;}for(String v:dev.montana.cosmetics.CapeCatalog.styles())if(v.equals(value)){style.set(value);setEnabled(true);return;}}
 public boolean wings(){return style.get().startsWith("Крылья:");}
 public boolean shadowWings(){return style.get().startsWith("Крылья: Тень");}
 public Identifier capeTexture(){String path=dev.montana.cosmetics.CapeCatalog.texture(style.get());return path==null?null:Identifier.of("montana",path);}
}
