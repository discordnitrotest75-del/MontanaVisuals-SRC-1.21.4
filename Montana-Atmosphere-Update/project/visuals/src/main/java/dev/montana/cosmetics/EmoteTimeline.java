package dev.montana.cosmetics;
/** Pure, bounded original keyframe math. No Minecraft, network or skeletal assets. */
public final class EmoteTimeline {
 private EmoteTimeline(){}
 private static float smooth(double x){float t=(float)Math.max(0,Math.min(1,x));return t*t*(3-2*t);}
 public static float[] sample(String dance,double seconds,double duration,float speed){
  float[] p=new float[18];return sampleInto(dance,seconds,duration,speed,p);
 }
 public static float[] sampleInto(String dance,double seconds,double duration,float speed,float[] p){
  if(p==null||p.length!=18)throw new IllegalArgumentException("18 pose values required");java.util.Arrays.fill(p,0);if(!Double.isFinite(seconds)||!Double.isFinite(duration)||seconds<0||seconds>=duration||duration<=0||!Float.isFinite(speed))return p;
  double t=seconds*Math.max(.5,Math.min(2,speed)),a=t*Math.PI*2;
  float w=smooth(seconds/.25)*smooth((duration-seconds)/.35),sin=(float)Math.sin(a),cos=(float)Math.cos(a);
  if(dance==null)return p;
  switch(dance){
   case "Волна"->{p[9]=-2.55f;p[11]=-.4f+sin*.5f;p[5]=sin*.07f;p[2]=cos*.06f;p[6]=-.15f;}
   case "Шаффл"->{p[12]=sin*.65f;p[15]=-sin*.65f;p[14]=cos*.10f;p[17]=-cos*.10f;p[6]=-.35f-sin*.45f;p[9]=-.35f+sin*.45f;p[8]=-.15f;p[11]=.15f;p[1]=sin*.10f;p[2]=cos*.12f;}
   case "Робот"->{float step=smooth((Math.sin(a*.5)+1)*.5);p[6]=-.3f-step*1.1f;p[7]=-.55f;p[9]=-1.4f+step*1.1f;p[10]=.55f;p[1]=(step-.5f)*.55f;p[4]=-(step-.5f)*.55f;p[12]=sin*.16f;p[15]=-sin*.16f;}
   case "Победа"->{p[6]=-2.6f;p[9]=-2.6f;p[8]=-.4f-sin*.18f;p[11]=.4f+sin*.18f;p[2]=sin*.13f;p[3]=-.12f;p[12]=cos*.15f;p[15]=-cos*.15f;}
   case "Поклон"->{p[0]=.65f*(.5f-.5f*cos);p[3]=.25f;p[6]=-.2f;p[9]=-.2f;}
   case "Разминка"->{p[8]=sin*1.1f;p[11]=-sin*1.1f;p[2]=sin*.08f;p[12]=cos*.12f;p[15]=-cos*.12f;}
   case "Даб"->{p[6]=-1.6f;p[8]=-1.0f;p[9]=-1.3f;p[10]=-.7f;p[11]=-.3f;p[4]=-.45f;p[2]=-.12f;}
   case "Дирижёр"->{p[6]=-1.1f+sin*.5f;p[9]=-1.1f+cos*.5f;p[8]=-.25f;p[11]=.25f;p[1]=sin*.08f;}
   // Original Sturby-inspired step: no third-party motion capture or copied keyframes.
   case "Sturby"->{p[6]=-.7f+sin*.32f;p[9]=-.7f-sin*.32f;p[7]=sin*.6f;p[10]=sin*.6f;p[8]=-.3f;p[11]=.3f;p[1]=sin*.16f;p[2]=cos*.08f;p[12]=Math.max(0,sin)*.45f;p[15]=Math.max(0,-sin)*.45f;}
   case "Руки влево-вправо"->{p[6]=-1.2f;p[9]=-1.2f;p[7]=sin*.8f;p[10]=sin*.8f;p[8]=-.18f;p[11]=.18f;p[1]=sin*.12f;p[4]=-sin*.10f;}
   case "Мельница"->{p[6]=-1.1f+sin*.75f;p[9]=-1.1f-sin*.75f;p[8]=-.5f+cos*.65f;p[11]=.5f+cos*.65f;p[2]=sin*.08f;}
   case "Снежный грув"->{p[6]=-.6f+sin*.2f;p[9]=-.6f+cos*.2f;p[7]=sin*.5f;p[10]=-cos*.5f;p[1]=cos*.14f;p[12]=sin*.3f;p[15]=-sin*.3f;}
   case "Пружина"->{float beat=(float)(.5-.5*Math.cos(a*2));p[0]=beat*.13f;p[12]=beat*.28f;p[15]=beat*.28f;p[6]=-.5f-beat*.8f;p[9]=-.5f-beat*.8f;p[8]=-.22f;p[11]=.22f;}
   case "Скользящий шаг"->{p[12]=sin*.4f;p[15]=-sin*.4f;p[13]=cos*.12f;p[16]=-cos*.12f;p[6]=-.15f-sin*.25f;p[9]=-.15f+sin*.25f;p[1]=cos*.12f;}
   case "Аплодисменты"->{p[6]=-1.25f;p[9]=-1.25f;float clap=(float)(.5+.5*Math.cos(a*2));p[7]=.25f+clap*.65f;p[10]=-.25f-clap*.65f;p[8]=-.18f;p[11]=.18f;p[3]=sin*.04f;}
   case "Сердце"->{p[6]=-1.8f;p[9]=-1.8f;p[7]=.55f;p[10]=-.55f;p[8]=-.55f;p[11]=.55f;p[2]=sin*.05f;p[3]=-.1f;}
   default->{return p;}
  }
  for(int i=0;i<p.length;i++)p[i]*=w;return p;
 }
}
