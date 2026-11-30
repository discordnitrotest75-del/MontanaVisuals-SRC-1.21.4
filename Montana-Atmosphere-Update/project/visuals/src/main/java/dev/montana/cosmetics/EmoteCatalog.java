package dev.montana.cosmetics;
/** Original local animation catalog; stable ordering preserves old saved selections. */
public final class EmoteCatalog {
 private EmoteCatalog(){}
 private static final String[] NAMES={"Волна","Шаффл","Робот","Победа","Поклон","Разминка","Даб","Дирижёр","Sturby","Руки влево-вправо","Мельница","Снежный грув","Пружина","Скользящий шаг","Аплодисменты","Сердце"};
 public static String[] names(){return NAMES.clone();}
 public static int size(){return NAMES.length;}
 public static String at(int index){return NAMES[Math.floorMod(index,NAMES.length)];}
 public static String[] choices(){String[] a=new String[NAMES.length+1];a[0]="Нет";System.arraycopy(NAMES,0,a,1,NAMES.length);return a;}
}
