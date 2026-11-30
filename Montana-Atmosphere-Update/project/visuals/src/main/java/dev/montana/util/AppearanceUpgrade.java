package dev.montana.util;
import java.nio.file.*;
import dev.montana.Montana;
import dev.montana.modules.ThemeModule;
import dev.montana.core.ConfigManager;
/** One-time appearance migration requested for this release. No world/account/key edits. */
public final class AppearanceUpgrade {
 public static void apply(){
  if(!dev.montana.License.allowed())return;
  Path flag=Montana.dir().resolve("appearance-delivery-v1.applied");
  try{if(Files.exists(flag))return;var theme=ThemeModule.I;if(theme==null)return;
   theme.applyMontanaLook();ConfigManager.saveState();Files.createDirectories(flag.getParent());
   Files.writeString(flag,"Minecraft morning; silent hover; soft UI profile.\n",StandardOpenOption.CREATE_NEW);
  }catch(Exception e){Montana.LOG.warn("Could not persist appearance upgrade",e);}
 }
 private AppearanceUpgrade(){}
}
