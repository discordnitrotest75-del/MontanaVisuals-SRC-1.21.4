package dev.montana;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Properties;
/** Local owner-signed keys. No server, HWID, installation binding or runtime expiry. */
public final class License {
 private static final String PUBLIC_KEY="MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA3tEpsR4PI4U6NhyNeUQngeBkenZJ9URTZY9F1fQnTH7sfGH2vU7BvlY95wCbwyi+///qygsfcp2OHVuDrx/EKq8ie2IHM4CaV23TTzNii3DQtfEUDeArxIv+meAkzZtY6iJ46OGlIoP3qjPZKoqw0gnDHOfTw3/kjVMJ9pRKvCd2UQTMB2FuIPpGdY6+J18wMrhnXJw7Rbx2ojq3QtNoLHv/KiD4OfAJgqQ3J45qWyMgHGgmDCWkQf+OPmi11QC17LJnxeJYYcM9/f2DBdPGXN+w++WiDfs4rZM+joaSMwj0q+E8PfSmWOAl1e7ptPDQH+TmL+3mSEyGpLatsalI/QIDAQAB";
 private static final boolean REQUIRE_LICENSE=true;
 private static volatile boolean active=false;
 private static long expires=0;
 private static String message="Лицензия не найдена или недействительна";
 public static boolean allowed(){return Mf0bd75af0e.p(1,active?1:0,253402214400L,0);}
 public static String message(){return message;}
 static long validate(String text,long now)throws Exception{
  String[] parts=text.trim().split("\\.",-1);if(parts.length!=2||text.length()>4096)throw new Exception("format");
  Base64.Decoder decoder=Base64.getUrlDecoder();byte[] payload=decoder.decode(parts[0]),sig=decoder.decode(parts[1]);
  PublicKey pub=KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY)));
  Signature verifier=Signature.getInstance("SHA256withRSA");verifier.initVerify(pub);verifier.update(payload);if(!verifier.verify(sig))throw new Exception("signature");
  String[] f=new String(payload,StandardCharsets.UTF_8).split("\\|",-1);
  for(byte value:payload)if((value&255)>127)throw new Exception("encoding");
  boolean legacy=f.length==3&&f[0].equals("MONTANA1");
  boolean portable=f.length==4&&(f[0].equals("MONTANA2")||f[0].equals("MONTANA4"));
  boolean migrated=f.length==5&&(f[0].equals("MONTANA3")||f[0].equals("MONTANA5"))&&f[4].matches("[0-9a-f]{64}");
  if(!(legacy||portable||migrated)||!f[1].matches("[1-9][0-9]{0,11}")||!f[2].matches("[0-9a-f]{32}")||(!legacy&&!f[3].equals("STANDARD")&&!f[3].equals("MEDIA")))throw new Exception("schema");
  if(Long.parseLong(f[1])>253402214400L)throw new Exception("timestamp");
  if(!Mf0bd75af0e.p(0,legacy?1:0,legacy?0:1,1,253402214400L,0))throw new Exception("policy");
  return 253402214400L;

 }
 public static void load(Path gameDir){
  if(!REQUIRE_LICENSE){active=true;expires=Long.MAX_VALUE;message="Owner build: license not required";return;}
  active=false;expires=0;try{
  Path file=gameDir.resolve("montana").resolve("license.key");
  if(Files.size(file)>8192)throw new Exception("license size");
  String text=Files.readString(file,StandardCharsets.UTF_8);
  expires=validate(text,dev.montana.util.LicenseClock.now());
  active=true;message="Лицензия активна";
 }catch(Exception e){message="Ключ Montana не найден или недействителен";}}
}
