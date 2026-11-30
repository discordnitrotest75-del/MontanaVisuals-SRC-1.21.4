import dev.montana.util.DeviceIdentity;
import java.nio.file.*;
public class IdentityMathTest{
 public static void main(String[]args)throws Exception{
  Path root=Files.createTempDirectory("montana-install-test-");Path dir=root.resolve("montana");Files.createDirectories(dir);Path id=dir.resolve("installation.id");
  try{
   boolean denied=false;try{DeviceIdentity.read(root);}catch(Exception e){denied=true;}if(!denied)throw new AssertionError("missing ID accepted");
   String expected="a".repeat(64);Files.writeString(id,expected);if(!DeviceIdentity.read(root).equals(expected))throw new AssertionError("saved ID mismatch");
   if(!DeviceIdentity.read(root).equals(expected))throw new AssertionError("restart persistence");
   for(String bad:new String[]{"","a".repeat(63),"a".repeat(65),"A".repeat(64),"g".repeat(64),expected+"\n"}){Files.writeString(id,bad);denied=false;try{DeviceIdentity.read(root);}catch(Exception e){denied=true;}if(!denied)throw new AssertionError("bad ID accepted");}
   Files.delete(id);denied=false;try{DeviceIdentity.read(root);}catch(Exception e){denied=true;}if(!denied)throw new AssertionError("uninstall ID accepted");
   System.out.println("PASS IdentityMathTest: persistent installation ID, missing/corrupt/oversized IDs rejected, deletion invalidates activation; no hardware access.");
  }finally{Files.deleteIfExists(id);Files.deleteIfExists(dir);Files.deleteIfExists(root);}
 }
}
