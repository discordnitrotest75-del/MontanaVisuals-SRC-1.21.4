package dev.montana.util;
import java.nio.file.*;
/** One-time requested visual preset only; never modifies worlds, accounts or licence data. */
public final class AtmosphereUpgrade {
 public static void apply(){
  if(!dev.montana.License.allowed()||dev.montana.modules.Atmosphere.I==null)return;
  Path flag=dev.montana.Montana.dir().resolve("atmosphere-0.10.1.applied");
  try{if(Files.exists(flag))return;
   Path configs=dev.montana.Montana.dir().resolve("configs"),backup=dev.montana.Montana.dir().resolve("backups/atmosphere-0.10.1");
   if(Files.isDirectory(configs)){Files.createDirectories(backup);try(var files=Files.newDirectoryStream(configs,"*.json")){for(Path old:files){Path target=backup.resolve(old.getFileName());if(!Files.exists(target))Files.copy(old,target);}}}
   dev.montana.modules.Atmosphere.I.reference("winter");Files.createDirectories(flag.getParent());Files.writeString(flag,"Reference winter preset applied once. User changes are preserved afterwards.\n",StandardOpenOption.CREATE_NEW);}
  catch(Exception e){dev.montana.Montana.LOG.warn("Could not save atmosphere preset marker",e);}
 }
 private AtmosphereUpgrade(){}
}
