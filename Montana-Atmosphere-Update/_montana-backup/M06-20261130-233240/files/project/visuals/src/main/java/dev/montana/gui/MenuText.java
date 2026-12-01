package dev.montana.gui;

import dev.montana.modules.ThemeModule;
import dev.montana.render.Font;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Texts, date/time formats and fonts of the welcome screens for the menu language (RU / EN / JP). */
final class MenuText {
 private static final Map<String,String[]> T=new HashMap<>();
 private static final Locale[] LOCALES={Locale.forLanguageTag("ru"),Locale.ENGLISH,Locale.JAPANESE};
 private static final String[] DATE={"EEEE, d MMMM","EEEE, MMMM d","M月d日 EEEE"};
 static final String[] CODES={"RU","EN","JP"},HELLO={"Привет","Hello","こんにちは"};
 private MenuText(){}
 private static void put(String key,String ru,String en,String jp){T.put(key,new String[]{ru,en,jp});}
 static{
  put("single","Одиночная","Singleplayer","シングル");put("multi","Сетевая","Multiplayer","マルチ");
  put("options","Настройки","Options","設定");put("quit","Выход","Quit","終了");
  put("settings","Настройки","Settings","設定");put("done","Готово","Done","完了");
  put("tab.wallpaper","Обои","Wallpaper","壁紙");put("tab.time","Время и регион","Time & region","時刻と地域");
  put("tab.fonts","Шрифты","Fonts","フォント");put("tab.anim","Анимации","Animations","アニメーション");put("tab.lang","Язык","Language","言語");
  put("wp.Снегопад","Снегопад","Snowfall","雪の森");put("wp.Тёмная дымка","Тёмная дымка","Dark haze","ダークヘイズ");put("wp.Зимняя деревня","Зимняя деревня","Winter village","冬の村");
  put("wp.Свой файл","Свой файл","Custom file","カスタム");
  put("wp.motion","Движение картинки","Picture motion","画像の動き");put("wp.dim","Затемнение","Dim","暗さ");
  put("wp.import","Свой файл: путь из буфера (PNG, JPG, GIF)","Custom file: path from clipboard (PNG, JPG, GIF)","カスタム: コピーしたパス (PNG, JPG, GIF)");
  put("wp.hint","PNG/JPG до 16 МБ · GIF до 5 МБ","PNG/JPG up to 16 MB · GIF up to 5 MB","PNG/JPG 16 MB まで · GIF 5 MB まで");
  put("wp.ok","Обои установлены","Wallpaper set","壁紙を設定しました");
  put("wp.badpath","Скопируйте путь к файлу, не саму картинку","Copy the file path, not the image","画像ではなくファイルのパスをコピー");
  put("wp.folder","Открыть папку обоев","Open wallpaper folder","壁紙フォルダを開く");
  put("time.zone","Часовой пояс","Time zone","タイムゾーン");put("time.system","Системный","System","システム");
  put("time.24","24-часовой формат","24-hour clock","24時間表示");put("time.city","Город для погоды","Weather city","天気の都市");
  put("time.edit","Введите город, Enter — сохранить","Type a city, Enter to save","都市を入力、Enterで保存");
  put("font.clock","Шрифт часов","Clock font","時計のフォント");put("font.hello","Шрифт приветствия","Greeting font","あいさつのフォント");
  put("anim.level","Анимации","Animations","アニメーション");put("anim.speed","Скорость переходов","Transition speed","切り替え速度");
  put("anim.Высокая","Высокая","High","高");put("anim.Средняя","Средняя","Medium","中");put("anim.Низкая","Низкая","Low","低");put("anim.Выкл","Выкл","Off","オフ");
  put("anim.hello","Приветствие Hello","Hello greeting","Hello あいさつ");put("anim.helloSound","Звук приветствия","Greeting sound","あいさつの音");
  put("anim.snow","Снег в меню","Menu snow","メニューの雪");
  put("lang.note","Язык меню и приветствия Hello","Menu and Hello language","メニューと Hello の言語");put("lang.replay","Показать Hello","Play Hello","Hello を再生");
  put("w.set","Погода · нажмите, чтобы указать город","Weather · click to set a city","天気 · クリックで都市を設定");
  put("w.loading","Погода · загрузка…","Weather · loading…","天気 · 読み込み中…");
  put("w.notfound","Город не найден · нажмите, чтобы изменить","City not found · click to change","都市が見つかりません · クリックで変更");
  put("w.error","Погода недоступна · нажмите для повтора","Weather unavailable · click to retry","天気を取得できません · クリックで再試行");
  put("w.0","ясно","clear","晴れ");put("w.1","облачно","cloudy","曇り");put("w.2","туман","fog","霧");put("w.3","дождь","rain","雨");
  put("w.4","снег","snow","雪");put("w.5","гроза","thunderstorm","雷雨");put("w.6","переменная облачность","partly cloudy","晴れ時々曇り");
 }
 static int lang(){var t=ThemeModule.I;return t==null?0:t.menuLanguage.index();}
 static String t(String key){String[] v=T.get(key);return v==null?key:v[lang()];}
 static String code(){return CODES[lang()];}
 static Locale locale(){return LOCALES[lang()];}
 static ZonedDateTime now(){
  var t=ThemeModule.I;
  if(t==null||t.timeZone.index()==0)return ZonedDateTime.now();
  return ZonedDateTime.now(ZoneId.from(ZoneOffset.ofHours(t.timeZone.index()-13)));
 }
 static String clock(ZonedDateTime now){
  boolean h24=ThemeModule.I==null||ThemeModule.I.clock24.on();
  return now.format(DateTimeFormatter.ofPattern(h24?"HH:mm":"h:mm",Locale.ROOT))+(h24?"":now.getHour()<12?" AM":" PM");
 }
 static String date(ZonedDateTime now){String d=now.format(DateTimeFormatter.ofPattern(DATE[lang()],locale()));return d.substring(0,1).toUpperCase(locale())+d.substring(1);}
 static String zoneName(int index){return index==0?t("time.system"):"UTC"+(index==13?"":String.format(Locale.ROOT,"%+d",index-13));}
 static Font font(String name){return switch(name){case "Inter"->Font.MEDIUM;case "Inter Semibold"->Font.SEMIBOLD;case "Inter Bold"->Font.BOLD;default->Font.ROUNDED;};}
}
