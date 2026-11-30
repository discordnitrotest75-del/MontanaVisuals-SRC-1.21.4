package dev.montana.util;
import java.util.Locale;
/** Keyboard-layout tolerant substring matching; preserves the original search text. */
public final class LayoutSearch {
 private static final String EN="`qwertyuiop[]asdfghjkl;'zxcvbnm,.";
 private static final String RU="ёйцукенгшщзхъфывапролджэячсмитьбю";
 private static final String UK="ґйцукенгшщзхїфівапролджєячсмитьбю";
 private LayoutSearch(){}
 public static String keyForm(String text){
  StringBuilder out=new StringBuilder();
  for(char c:text.toLowerCase(Locale.ROOT).toCharArray()){
   int i=RU.indexOf(c); if(i<0)i=UK.indexOf(c);
   out.append(i<0?c:EN.charAt(i));
  }
  return out.toString();
 }
 public static boolean matches(String text,String query){
  String t=text.toLowerCase(Locale.ROOT),q=query.toLowerCase(Locale.ROOT);
  return t.contains(q)||keyForm(t).contains(keyForm(q));
 }
}
