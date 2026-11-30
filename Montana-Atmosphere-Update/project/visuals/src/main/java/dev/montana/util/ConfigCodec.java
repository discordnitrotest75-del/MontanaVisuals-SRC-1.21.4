package dev.montana.util;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Base64;
import java.util.zip.*;
/** Bounded MV1/MV2 codec. Raw JSON string whitespace must NEVER be stripped. */
public final class ConfigCodec {
 public static final int MAX_RAW=2*1024*1024,MAX_CODE=MAX_RAW*2+64;
 private ConfigCodec(){}
 public static String filename(String input){if(input==null)return "config";String value=input.replaceAll("[^\\p{L}\\p{N}_\\- ]","").trim();if(value.isEmpty())return "config";if(value.codePointCount(0,value.length())>60)value=value.substring(0,value.offsetByCodePoints(0,60));if(value.matches("(?i)CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9]"))value="_"+value;return value;}

 public static String read(Path path,int limit)throws IOException{if(limit<1||limit>MAX_CODE)throw new IllegalArgumentException();if(Files.size(path)>limit)throw new IOException("File exceeds limit");try(InputStream in=Files.newInputStream(path)){byte[] bytes=in.readNBytes(limit+1);if(bytes.length>limit)throw new IOException("File exceeds limit");return nesting(new String(bytes,StandardCharsets.UTF_8));}}
 private static String nesting(String text){int depth=0;boolean quoted=false,escaped=false;for(int i=0;i<text.length();i++){char c=text.charAt(i);if(quoted){if(escaped)escaped=false;else if(c=='\\')escaped=true;else if(c=='"')quoted=false;}else if(c=='"')quoted=true;else if(c=='{'||c=='['){if(++depth>64)throw new IllegalArgumentException("Config nesting exceeds 64");}else if(c=='}'||c==']')depth--;}return text;}
 private static String checked(byte[] bytes){if(bytes.length>MAX_RAW)throw new IllegalArgumentException("Config exceeds 2 MiB");return nesting(new String(bytes,StandardCharsets.UTF_8));}
 public static String encode(String json){byte[] bytes=json.getBytes(StandardCharsets.UTF_8);if(bytes.length>MAX_RAW)throw new IllegalArgumentException("Config exceeds 2 MiB");Deflater d=new Deflater(Deflater.DEFAULT_COMPRESSION,true);
  try{d.setInput(bytes);d.finish();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];while(!d.finished()){int n=d.deflate(buffer);if(n==0)throw new IllegalArgumentException("Compression stalled");out.write(buffer,0,n);}return "MV2-"+Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());}finally{d.end();}}
 public static String decode(String input)throws IOException,DataFormatException{
  if(input==null||input.length()>MAX_CODE)throw new IllegalArgumentException("Config code exceeds limit");String text=input.trim();
  if(text.startsWith("MV2-")){String code=text.substring(4).replaceAll("\\s+","");byte[] bytes=Base64.getUrlDecoder().decode(code);Inflater inf=new Inflater(true);
   try{inf.setInput(bytes);ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];while(!inf.finished()){int n=inf.inflate(buffer);if(n==0){if(inf.finished())break;throw new DataFormatException("Truncated or stalled config stream");}if(out.size()+n>MAX_RAW)throw new IOException("Inflated config exceeds 2 MiB");out.write(buffer,0,n);}if(inf.getRemaining()!=0)throw new DataFormatException("Trailing compressed data");return checked(out.toByteArray());}finally{inf.end();}
  }
  if(text.startsWith("MV1:"))return checked(Base64.getDecoder().decode(text.substring(4).replaceAll("\\s+","")));
  return checked(text.getBytes(StandardCharsets.UTF_8));
 }
}
