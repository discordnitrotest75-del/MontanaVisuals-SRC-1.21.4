package dev.montana.cosmetics;
/** Original fashion-inspired designs; no brand logos, affiliation or copied fabric artwork. */
public final class CapeCatalog {
 private CapeCatalog(){}
 private static final String[] LUX={"Atelier: Milano Oro","Atelier: Verde Rosso","Atelier: Paris Noir","Atelier: Riviera","Atelier: Eclat","Atelier: Rouge"};
 private static final String[] FILES={"cape_atelier_milano","cape_atelier_verde","cape_atelier_paris","cape_atelier_riviera","cape_atelier_eclat","cape_atelier_rouge"};
 public static String[] styles(){return new String[]{"Серебряный","Тёмный","Крылья: Север","Крылья: Тень","Крылья: Север +","Крылья: Тень +","Нет",LUX[0],LUX[1],LUX[2],LUX[3],LUX[4],LUX[5]};}
 public static String[] choices(){String[] all=styles(),out=new String[all.length];out[0]="Нет";int n=1;for(String s:all)if(!s.equals("Нет"))out[n++]=s;return out;}
 public static String texture(String name){if("Серебряный".equals(name))return "textures/cosmetics/cape_silver.png";if("Тёмный".equals(name))return "textures/cosmetics/cape_dark.png";for(int i=0;i<LUX.length;i++)if(LUX[i].equals(name))return "textures/cosmetics/"+FILES[i]+".png";return null;}
 public static String next(String current,boolean backwards){int index=-1;for(int i=0;i<LUX.length;i++)if(LUX[i].equals(current))index=i;return LUX[index<0?(backwards?LUX.length-1:0):Math.floorMod(index+(backwards?-1:1),LUX.length)];}
}
