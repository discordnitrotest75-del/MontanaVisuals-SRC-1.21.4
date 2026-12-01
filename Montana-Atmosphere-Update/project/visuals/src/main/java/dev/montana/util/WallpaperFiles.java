package dev.montana.util;
import java.io.*;
import java.nio.file.*;
/** The custom menu wallpaper is montana/wallpaper.png, .jpg or .gif (only one exists at a time). */
public final class WallpaperFiles {
 public static final String[] EXT={"png","jpg","gif"};
 private static final long IMAGE_MAX=16L<<20,GIF_MAX=5L<<20;
 private WallpaperFiles(){}
 public static Path current(Path dir){for(String e:EXT){Path p=dir.resolve("wallpaper."+e);if(Files.isRegularFile(p))return p;}return null;}
 /** File type by magic bytes: png, jpg, gif, or an exception with a message for the user. */
 public static String type(Path path)throws IOException{
  if(!Files.isRegularFile(path))throw new IOException("Файл не найден");
  long size=Files.size(path);
  try(var in=new DataInputStream(Files.newInputStream(path))){
   int head=in.readInt();
   if(head==0x89504e47){if(size>IMAGE_MAX)throw new IOException("PNG: максимум 16 МБ");return "png";}
   if((head>>>8)==0xffd8ff){if(size>IMAGE_MAX)throw new IOException("JPG: максимум 16 МБ");return "jpg";}
   if(head==0x47494638){if(size>GIF_MAX)throw new IOException("GIF: максимум 5 МБ");return "gif";}
  }catch(EOFException e){throw new IOException("Файл повреждён");}
  throw new IOException("Нужен PNG, JPG или GIF");
 }
 public static void validate(Path path)throws IOException{
  if(!type(path).equals("png"))return;
  try(var in=new DataInputStream(Files.newInputStream(path))){if(in.readLong()!=0x89504e470d0a1a0aL||in.readInt()!=13||in.readInt()!=0x49484452)throw new IOException("Нужен PNG файл");int w=in.readInt(),h=in.readInt();if(w<1||h<1||w>4096||h>4096)throw new IOException("PNG: максимум 4096×4096");}
 }
 /** Copy source into dir as wallpaper.<type>, replacing any previous custom wallpaper. */
 public static void install(Path source,Path dir)throws IOException{
  String ext=type(source);validate(source);
  Files.createDirectories(dir);Path target=dir.resolve("wallpaper."+ext),temp=Files.createTempFile(dir,".wallpaper-","."+ext);
  try{Files.copy(source,temp,StandardCopyOption.REPLACE_EXISTING);validate(temp);
   try{Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING);}
  }finally{Files.deleteIfExists(temp);}
  for(String e:EXT)if(!e.equals(ext))Files.deleteIfExists(dir.resolve("wallpaper."+e));
 }
}
