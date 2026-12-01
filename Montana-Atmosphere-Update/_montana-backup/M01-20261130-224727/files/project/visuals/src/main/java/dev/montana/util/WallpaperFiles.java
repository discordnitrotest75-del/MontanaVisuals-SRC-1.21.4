package dev.montana.util;
import java.io.*;
import java.nio.file.*;
public final class WallpaperFiles {
 private WallpaperFiles(){}
 public static void validate(Path path)throws IOException{
  if(!Files.isRegularFile(path)||Files.size(path)>16L*1024*1024)throw new IOException("PNG: максимум 16 МБ");
  try(var in=new DataInputStream(Files.newInputStream(path))){if(in.readLong()!=0x89504e470d0a1a0aL||in.readInt()!=13||in.readInt()!=0x49484452)throw new IOException("Нужен PNG файл");int w=in.readInt(),h=in.readInt();if(w<1||h<1||w>4096||h>4096)throw new IOException("PNG: максимум 4096×4096");}
 }
 public static void install(Path source,Path target)throws IOException{
  Files.createDirectories(target.toAbsolutePath().getParent());Path temp=Files.createTempFile(target.toAbsolutePath().getParent(),".wallpaper-",".png");
  try{try(var in=Files.newInputStream(source);var out=Files.newOutputStream(temp)){byte[] b=in.readNBytes(16*1024*1024+1);if(b.length>16*1024*1024)throw new IOException("PNG: максимум 16 МБ");out.write(b);}validate(temp);
   try{Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING);}
  }finally{Files.deleteIfExists(temp);}
 }
}
