import dev.montana.fx.AtmosphereMath;
import dev.montana.util.DiscordArtwork;
public class AtmosphereSelfTest{
 static int checks;static void ok(boolean v){if(!v)throw new AssertionError("check "+checks);checks++;}
 public static void main(String[] args){
  for(int i=0;i<5000;i++){
   float q=(i%101)/100f;int n=AtmosphereMath.target(i*.13,8+i%33,q,(i&1)==0);ok(n>=0&&n<=1536);
   float g=AtmosphereMath.gust(i*.033,.8f);ok(g>.5f&&g<1.5f);ok(Math.abs(g-AtmosphereMath.gust(i*.033+.001,.8f))<.001f);
   int slot=AtmosphereMath.columnSlot(i*7919-30000000,30000000-i*6151);ok(slot>=0&&slot<2048);
   float x=AtmosphereMath.lensX(i),y=AtmosphereMath.lensY(i);ok(x>=0&&x<=1&&y>=0&&y<=1);ok(x==AtmosphereMath.lensX(i)&&y==AtmosphereMath.lensY(i));
  }
  ok(AtmosphereMath.target(Double.NaN,24,1,true)==0);ok(AtmosphereMath.target(240,40,Float.NaN,true)==0);ok(AtmosphereMath.target(240,40,1,true)==1536);
  ok(AtmosphereMath.smooth(0,1,-1)==0);ok(AtmosphereMath.smooth(0,1,2)==1);
  ok(DiscordArtwork.normalize(" Montana_Logo ").equals("montana_logo"));
  String url="https://example.com/CaseSensitive/"+"a".repeat(190)+".png";ok(DiscordArtwork.normalize(url).equals(url));
  for(String bad:new String[]{"file:///C:/logo.png","C:\u005c\u005clogo.png","http://example.com/a.png","https://user:password@example.com/a.png","https://example.com/a.png#secret","https://","a".repeat(301),"logo name","https://example.com/a\n.png"})ok(DiscordArtwork.normalize(bad).isEmpty());
  ok(DiscordArtwork.normalize(null).isEmpty());ok(DiscordArtwork.normalize("").isEmpty());
  System.out.println("PASS atmosphere/artwork checks="+checks);
 }
}