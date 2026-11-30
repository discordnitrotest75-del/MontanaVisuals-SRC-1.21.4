package dev.montana.util;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
/** Historical API name retained. Reads random installation data, never hardware. */
public final class DeviceIdentity {
 private DeviceIdentity(){}
 public static String read(Path gameDir)throws Exception{
  Path file=gameDir.resolve("montana").resolve("installation.id");
  if(!Files.isRegularFile(file)||Files.size(file)!=64)throw new Exception("Installation activation missing");
  String id=Files.readString(file,StandardCharsets.US_ASCII);
  if(!id.matches("[0-9a-f]{64}"))throw new Exception("Invalid installation identifier");return id;
 }
 public static String current()throws Exception{return read(Path.of(System.getProperty("user.dir")));}
 public static void main(String[] args)throws Exception{if(args.length!=1)throw new Exception("Output path required");Files.writeString(Path.of(args[0]),"MIN1-"+current(),StandardCharsets.US_ASCII,StandardOpenOption.CREATE_NEW);}
}
