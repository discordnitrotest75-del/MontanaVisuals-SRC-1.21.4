package dev.montana.cosmetics;
/** Row-major Rz*Ry*Rx attachment math; no texture, mesh, skin or scale changes. */
public final class RigMath {
 private RigMath(){}
 public static void rotation(float pitch,float yaw,float roll,float[] o){
  double x=Float.isFinite(pitch)?pitch:0,y=Float.isFinite(yaw)?yaw:0,z=Float.isFinite(roll)?roll:0;
  float sx=(float)Math.sin(x),cx=(float)Math.cos(x),sy=(float)Math.sin(y),cy=(float)Math.cos(y),sz=(float)Math.sin(z),cz=(float)Math.cos(z);
  o[0]=cy*cz;o[1]=cz*sy*sx-sz*cx;o[2]=cz*sy*cx+sz*sx;
  o[3]=cy*sz;o[4]=sz*sy*sx+cz*cx;o[5]=sz*sy*cx-cz*sx;
  o[6]=-sy;o[7]=cy*sx;o[8]=cy*cx;
 }
 public static void delta(float[] newer,float[] older,float[] out){for(int row=0;row<3;row++)for(int col=0;col<3;col++)out[row*3+col]=newer[row*3]*older[col*3]+newer[row*3+1]*older[col*3+1]+newer[row*3+2]*older[col*3+2];}
 public static void follow(float[] d,float x,float y,float z,float pitch,float yaw,float roll,float[] scratch,float[] out){
  out[0]=d[0]*x+d[1]*y+d[2]*z;out[1]=d[3]*x+d[4]*y+d[5]*z;out[2]=d[6]*x+d[7]*y+d[8]*z;
  rotation(pitch,yaw,roll,scratch);float m20=d[6]*scratch[0]+d[7]*scratch[3]+d[8]*scratch[6],m21=d[6]*scratch[1]+d[7]*scratch[4]+d[8]*scratch[7],m22=d[6]*scratch[2]+d[7]*scratch[5]+d[8]*scratch[8];
  float m10=d[3]*scratch[0]+d[4]*scratch[3]+d[5]*scratch[6],m00=d[0]*scratch[0]+d[1]*scratch[3]+d[2]*scratch[6];
  out[4]=(float)Math.asin(Math.max(-1,Math.min(1,-m20)));
  if(Math.abs(Math.cos(out[4]))>.0001){out[3]=(float)Math.atan2(m21,m22);out[5]=(float)Math.atan2(m10,m00);}
  else{float m12=d[3]*scratch[2]+d[4]*scratch[5]+d[5]*scratch[8],m11=d[3]*scratch[1]+d[4]*scratch[4]+d[5]*scratch[7];out[3]=(float)Math.atan2(-m12,m11);out[5]=0;}
 }
}
