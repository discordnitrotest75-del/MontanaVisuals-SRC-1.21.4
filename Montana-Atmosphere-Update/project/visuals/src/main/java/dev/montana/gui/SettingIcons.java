package dev.montana.gui;
import dev.montana.core.*;
import dev.montana.render.*;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.client.MinecraftClient;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
/** Native item models from the active resource pack; text labels remain present. */
final class SettingIcons {
 private SettingIcons(){}
 private static final Map<Item,ItemStack> CACHE=new HashMap<>();
 static String setting(Setting<?> s){return s instanceof ColorSetting?"palette":s instanceof KeySetting?"keyboard":s instanceof NumberSetting?"sliders-horizontal":s instanceof BoolSetting?"toggle-right":s instanceof TextSetting?"type":s instanceof MultiSetting?"boxes":s instanceof ButtonSetting?"mouse-pointer-click":"list";}
 static ItemStack item(String option){if(option==null)return ItemStack.EMPTY;String name=option.toLowerCase(Locale.ROOT);
  Item item=switch(name){case "лук"->Items.BOW;case "арбалет"->Items.CROSSBOW;case "трезубец"->Items.TRIDENT;case "жемчуг","эндер-жемчуг"->Items.ENDER_PEARL;case "снежки","снежок"->Items.SNOWBALL;case "яйца","яйцо"->Items.EGG;case "зелья","зелье"->Items.SPLASH_POTION;case "опыт"->Items.EXPERIENCE_BOTTLE;case "заряд ветра"->Items.WIND_CHARGE;case "трапка"->Items.NETHERITE_SCRAP;case "пласт"->Items.DRIED_KELP;case "явная пыль"->Items.SUGAR;case "меч"->Items.NETHERITE_SWORD;case "топор"->Items.NETHERITE_AXE;case "щит"->Items.SHIELD;case "тотем"->Items.TOTEM_OF_UNDYING;case "элитры"->Items.ELYTRA;case "золотое яблоко"->Items.GOLDEN_APPLE;default->null;};
  if(item==null)return ItemStack.EMPTY;
  var player=MinecraftClient.getInstance().player;
  if(player!=null)for(var hand:net.minecraft.util.Hand.values()){
   var held=player.getStackInHand(hand);String display=held.getName().getString().toLowerCase(Locale.ROOT);
   if(held.isOf(item)||name.equals("трапка")&&display.contains("трап")||name.equals("пласт")&&display.contains("пласт")||name.equals("явная пыль")&&display.contains("явная"))return held;
  }
  return CACHE.computeIfAbsent(item,Item::getDefaultStack);
 }
 static void choice(String name,float cx,float cy,int color){
  ItemStack stack=item(name);if(!stack.isEmpty()){
   R2D.itemNoOverlay(stack,cx-8,cy-8,16);com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();return;
  }
  if(name.equals("Евро")||name.equals("Доллары")){Font.SEMIBOLD.drawMidCentered(name.equals("Евро")?"€":"$",cx,cy,15,color);return;}
  String n=name.toLowerCase(Locale.ROOT);String icon=n.contains("галакт")?"orbit":n.contains("серд")?"heart":n.contains("звезд")||n.contains("звёзд")?"star":n.contains("снег")||n.contains("новогод")?"snowflake":n.contains("midnight")?"moon":n.contains("цвет")?"palette":n.contains("блок")?"box":n.contains("полос")?"grid-3x3":n.contains("модель")||n.contains("брон")?"shirt":n.contains("волна")?"hand":n.contains("робот")?"cpu":n.contains("побед")?"trophy":n.contains("обыч")?"sun":"circle-dot";
  Icons.draw(icon,cx,cy,13,color);
 }

 // Static atlas generated from the original model geometry and textures, never rendered in 3D per frame.
 private static final net.minecraft.util.Identifier COSMETIC_ATLAS=net.minecraft.util.Identifier.of("montana","textures/cosmetics/cosmetic_previews.png");
 private static final java.util.List<Map<String,Integer>> COSMETIC_INDEX=java.util.List.of(
 Map.ofEntries(Map.entry("Крылья: Север",35),Map.entry("Крылья: Север +",36),Map.entry("Крылья: Тень",37),Map.entry("Крылья: Тень +",38),Map.entry("Серебряный",39),Map.entry("Тёмный",40),Map.entry("Atelier: Milano Oro",41),Map.entry("Atelier: Verde Rosso",42),Map.entry("Atelier: Paris Noir",43),Map.entry("Atelier: Riviera",44),Map.entry("Atelier: Eclat",45),Map.entry("Atelier: Rouge",46)),
 Map.ofEntries(Map.entry("Кепка",0),Map.entry("Корона",1),Map.entry("Венок",2),Map.entry("Шляпа",3),Map.entry("Кошачьи ушки",4),Map.entry("Кроличьи ушки",5),Map.entry("Рожки",6),Map.entry("Шапка",7),Map.entry("Шапка Санты",8),Map.entry("Рожки оленя",9),Map.entry("Наушники",10),Map.entry("Шляпа мага",11),Map.entry("Снежная корона",12),Map.entry("Колпак эльфа",13),Map.entry("Снеговик на голове",14)),
 Map.ofEntries(Map.entry("Тёмные",15),Map.entry("Фиолетовые",16),Map.entry("Защитные",17)),
 Map.ofEntries(Map.entry("Классический",18),Map.entry("Кристалл",19),Map.entry("Мини-рюкзак",20),Map.entry("Техно",21),Map.entry("Подарок",22),Map.entry("Мини-ёлка",23),Map.entry("Гирлянда",24),Map.entry("Шарф",25),Map.entry("Шарф: Север",26),Map.entry("Крипер-рюкзак",27),Map.entry("Пчела",28),Map.entry("Снеговик-рюкзак",29),Map.entry("Праздничные сани",30),Map.entry("Колокольчики",31)),
 Map.ofEntries(Map.entry("Керамбит",47),Map.entry("Бабочка",48),Map.entry("Штык M9",49),Map.entry("Охотничий",50),Map.entry("Стилет",51),Map.entry("Леденец",52),Map.entry("Ледяной меч",53),Map.entry("Молот подарков",54),Map.entry("Посох снежинки",55)),
 Map.ofEntries(Map.entry("Волна",56),Map.entry("Шаффл",57),Map.entry("Робот",58),Map.entry("Победа",59),Map.entry("Поклон",60),Map.entry("Разминка",61),Map.entry("Даб",62),Map.entry("Дирижёр",63),Map.entry("Sturby",64),Map.entry("Руки влево-вправо",65),Map.entry("Мельница",66),Map.entry("Снежный грув",67),Map.entry("Пружина",68),Map.entry("Скользящий шаг",69),Map.entry("Аплодисменты",70),Map.entry("Сердце",71)),
 Map.ofEntries(Map.entry("Дождевик: Лёд",32),Map.entry("Дождевик: Графит",33),Map.entry("Парка: Север",34)));
 static boolean cosmetic(int tab,String choice,float cx,float cy){
  if(tab<0||tab>=COSMETIC_INDEX.size())return false;
  Integer index=COSMETIC_INDEX.get(tab).get(choice);if(index==null)return false;
  int col=index%8,row=index/8;
  // Half-texel inset keeps adjacent cells out when the texture is filtered.
  R2D.spritesBegin(COSMETIC_ATLAS);
  R2D.sprite(cx,cy,24,0,.75f,(col*128+.5f)/1024,(row*96+.5f)/864,((col+1)*128-.5f)/1024,((row+1)*96-.5f)/864,0xffffffff);
  R2D.spritesEnd();return true;
 }
}
