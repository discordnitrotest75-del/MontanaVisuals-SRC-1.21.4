package dev.montana.hud;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.montana.core.BoolSetting;
import dev.montana.core.Category;
import dev.montana.core.Module;
import dev.montana.core.ModuleManager;

/** One master switch and individual controls for the existing movable stat widgets. */
public final class HudIndicators extends Module {
 public static final String[] NAMES={"FPS","CPS","Ping","Clock","Speed","Direction","Server IP","Memory","Reach","Item Counter","Resource Pack"};
 public HudIndicators(){
  super("HUD Indicators","Информационные виджеты: FPS, CPS, время и другие",Category.HUD,"activity");
  for(String name:NAMES)add(new IndicatorSetting(name));
 }
 public static boolean visible(HudStats stat){
  HudIndicators group=ModuleManager.get(HudIndicators.class);
  return group!=null&&group.isEnabled()&&stat.isEnabled();
 }
 /** The original child modules remain the single source of truth for state, position and bindings. */
 private static final class IndicatorSetting extends BoolSetting {
  private final String widget;
  IndicatorSetting(String widget){super(widget,false);this.widget=widget;}
  private Module child(){return ModuleManager.get(widget);}
  @Override public Boolean get(){return on();}
  @Override public boolean on(){Module m=child();return m!=null&&m.isEnabled();}
  @Override public void set(Boolean value){Module m=child();if(m!=null)m.setEnabledSilent(Boolean.TRUE.equals(value));}
  @Override public void toggle(){set(!on());}
  @Override public JsonElement save(){return new JsonPrimitive(on());}
  @Override public void load(JsonElement e){if(e!=null&&e.isJsonPrimitive())set(e.getAsBoolean());toggleAnim=on()?1:0;}
  @Override public void reset(){set(false);}
 }
}
