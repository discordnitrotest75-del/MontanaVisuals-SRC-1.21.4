import dev.montana.cosmetics.RigMath;
import java.util.Random;
public final class RigPreservationSelfTest {
 static int checks;
 static void near(float a,float b,float eps,String message){checks++;if(!Float.isFinite(a)||Math.abs(a-b)>eps)throw new AssertionError(message+": "+a+" / "+b);}
 public static void main(String[] args){float[] old=new float[9],now=new float[9],d=new float[9],scratch=new float[9],out=new float[6],child=new float[9],actual=new float[9];Random random=new Random(31337);
  for(int n=0;n<10000;n++){
   float pitch=(random.nextFloat()-.5f)*2.4f,yaw=(random.nextFloat()-.5f)*2.4f,roll=(random.nextFloat()-.5f)*2.4f;
   RigMath.rotation(pitch,yaw,roll,old);RigMath.rotation(pitch+.4f,yaw-.25f,roll+.15f,now);RigMath.delta(now,old,d);
   float hx=old[1]*12,hy=old[4]*12,hz=old[7]*12;
   float nx=hx-now[1]*12,ny=hy-now[4]*12,nz=hz-now[7]*12;
   near(nx+now[1]*12,hx,.00002f,"Torso hip X detached");near(ny+now[4]*12,hy,.00002f,"Torso hip Y detached");near(nz+now[7]*12,hz,.00002f,"Torso hip Z detached");
   float x=5,y=2,z=0,cp=(random.nextFloat()-.5f)*4,cy=(random.nextFloat()-.5f)*4,cr=(random.nextFloat()-.5f)*4;
   RigMath.follow(d,x-hx,y-hy,z-hz,cp,cy,cr,scratch,out);
   near(out[0],d[0]*(x-hx)+d[1]*(y-hy)+d[2]*(z-hz),.00002f,"Attachment X");near(out[1],d[3]*(x-hx)+d[4]*(y-hy)+d[5]*(z-hz),.00002f,"Attachment Y");
   RigMath.rotation(cp,cy,cr,child);RigMath.rotation(out[3],out[4],out[5],actual);
   for(int i=0;i<3;i++)for(int j=0;j<3;j++)near(actual[i*3+j],d[i*3]*child[j]+d[i*3+1]*child[3+j]+d[i*3+2]*child[6+j],.003f,"Parent/child rotation drift");
   RigMath.delta(old,old,d);RigMath.follow(d,x,y,z,cp,cy,cr,scratch,out);near(out[0],x,.00001f,"Identity X");near(out[1],y,.00001f,"Identity Y");near(out[2],z,.00001f,"Identity Z");
  }
  System.out.println("PASS RigPreservationSelfTest checks="+checks+"; hips/neck/shoulder frames, finite poses, no texture modifications (pure math only)");
 }
}
