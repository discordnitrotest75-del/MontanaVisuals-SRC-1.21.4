package dev.montana.fx;
import java.util.Arrays;
/** Bounded 25x25 monochrome glyph; colour/opacity are independent module settings. */
public final class PixelCrosshair {
 public static final int N=25;private final boolean[] cells=new boolean[N*N];
 public boolean get(int x,int y){return x>=0&&y>=0&&x<N&&y<N&&cells[y*N+x];}
 public void set(int x,int y,boolean value){if(x>=0&&y>=0&&x<N&&y<N)cells[y*N+x]=value;}
 public void paint(int x,int y,boolean value,boolean mirrorX,boolean mirrorY){set(x,y,value);if(mirrorX)set(N-1-x,y,value);if(mirrorY)set(x,N-1-y,value);if(mirrorX&&mirrorY)set(N-1-x,N-1-y,value);}
 public void stroke(int x0,int y0,int x1,int y1,boolean value,boolean mx,boolean my){if(x0<0||x0>=N||y0<0||y0>=N||x1<0||x1>=N||y1<0||y1>=N)return;int dx=Math.abs(x1-x0),sx=x0<x1?1:-1,dy=-Math.abs(y1-y0),sy=y0<y1?1:-1,e=dx+dy;for(int i=0;i<N*2;i++){paint(x0,y0,value,mx,my);if(x0==x1&&y0==y1)break;int e2=2*e;if(e2>=dy){e+=dy;x0+=sx;}if(e2<=dx){e+=dx;y0+=sy;}}}
 public String encode(){StringBuilder b=new StringBuilder("MCP1:");for(boolean v:cells)b.append(v?'1':'0');return b.toString();}
 public static PixelCrosshair decode(String code){if(code==null||code.length()>4096)return null;String s=code.trim();if(s.startsWith("MCP1:"))s=s.substring(5);if(s.length()!=N*N)return null;PixelCrosshair p=new PixelCrosshair();for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c!='0'&&c!='1')return null;p.cells[i]=c=='1';}return p;}
 public void clear(){Arrays.fill(cells,false);}
 public void rotate(){boolean[] old=cells.clone();for(int y=0;y<N;y++)for(int x=0;x<N;x++)cells[y*N+x]=old[(N-1-x)*N+y];}
 public int[] runs(){int[] a=new int[N*N*3];int k=0;for(int y=0;y<N;y++)for(int x=0;x<N;){if(!get(x,y)){x++;continue;}int first=x;while(x<N&&get(x,y))x++;a[k++]=y;a[k++]=first;a[k++]=x-first;}return Arrays.copyOf(a,k);}
 public static PixelCrosshair preset(int index){PixelCrosshair p=new PixelCrosshair();for(int y=0;y<N;y++)for(int x=0;x<N;x++){int dx=x-12,dy=y-12;double r=Math.hypot(dx,dy);boolean v=switch(Math.floorMod(index,5)){case 1->dx==0&&dy==0;case 2->r>=5.5&&r<6.5;case 3->Math.abs(dx)+Math.abs(dy)==7;case 4->Math.abs(dx)==Math.abs(dy)&&Math.abs(dx)>=3&&Math.abs(dx)<=8;default->(dx==0&&Math.abs(dy)>=3&&Math.abs(dy)<=9)||(dy==0&&Math.abs(dx)>=3&&Math.abs(dx)<=9);};p.set(x,y,v);}return p;}
 public static boolean perspective(boolean first,int choice){return choice==0||(choice==1&&first)||(choice==2&&!first);}
}
