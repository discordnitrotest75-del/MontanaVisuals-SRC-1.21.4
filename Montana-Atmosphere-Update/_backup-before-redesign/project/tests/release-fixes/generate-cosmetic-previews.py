from pathlib import Path
import re,subprocess,json,math,sys
import numpy as np
from PIL import Image,ImageDraw,ImageFont
R=Path(__file__).resolve().parents[3];J=R/'project/visuals/src/main/java/dev/montana';RES=R/'project/visuals/src/main/resources/assets/montana'
W=R/'project/tests/release-fixes/OUT/previews';W.mkdir(exist_ok=True)
# Evaluate original constructor geometry, using minimal model-data collectors (no Minecraft runtime).
s=(J/'cosmetics/AccessoryFeature.java').read_text();body=s[s.index('  ModelData d='):s.index('  ModelPart model=TexturedModelData.of(d')]
helper='''import java.util.*;
public class DumpAccessories {
 static class ModelTransform {static final Object NONE=new Object();}
 static class ModelData {ModelPartData root=new ModelPartData();ModelPartData getRoot(){return root;}}
 static class ModelPartData {Map<String,ModelPartBuilder> parts=new LinkedHashMap<>();void addChild(String n,ModelPartBuilder b,Object t){parts.put(n,b);}}
 static class ModelPartBuilder {
  List<float[]> cubes=new ArrayList<>();int u,v;static ModelPartBuilder create(){return new ModelPartBuilder();}
  ModelPartBuilder uv(int a,int b){u=a;v=b;return this;}
  ModelPartBuilder cuboid(float x,float y,float z,float w,float h,float d){cubes.add(new float[]{x,y,z,w,h,d,u,v});return this;}
 }
 public static void main(String[] a){
'''+body+'''for(var e:root.parts.entrySet()){System.out.print(e.getKey()+"\\t[");boolean first=true;for(float[] cube:e.getValue().cubes){if(!first)System.out.print(",");first=false;System.out.print(Arrays.toString(cube));}System.out.println("]");}
 }
}'''
(W/'DumpAccessories.java').write_text(helper)
# Knife meshes and emote pose samples come directly from existing dependency-free source.
(W/'DumpExtras.java').write_text('''import dev.montana.knife.*;import dev.montana.cosmetics.*;import java.util.*;
public class DumpExtras {public static void main(String[] a){
 for(int i=0;i<9;i++){Skin s=(i==1?Skin.BUTTERFLY:i==2||i==3?Skin.M9:i==5?Skin.CANDY:i>=6?Skin.FESTIVE:Skin.KARAMBIT)[0];Mesh m=KnifeModels.build(i,s);System.out.print("knife"+i+"\\t[");for(int q=0;q<m.n;q++){if(q>0)System.out.print(",");System.out.print("[");for(int k=0;k<12;k++){if(k>0)System.out.print(",");System.out.print(m.pos[q*12+k]);}System.out.print(","+m.col[q*4]+"]");}System.out.println("]");}
 for(String n:EmoteCatalog.names())System.out.println(n+"\\t"+Arrays.toString(EmoteTimeline.sample(n,.85,8,1)));
}}''')
cmd=['java','--module','jdk.compiler/com.sun.tools.javac.Main','--release','21','-encoding','UTF-8','-d',str(W),str(W/'DumpAccessories.java'),str(W/'DumpExtras.java')]+[str(J/p) for p in ['knife/KnifeModels.java','knife/Mesh.java','knife/Skin.java','cosmetics/EmoteCatalog.java','cosmetics/EmoteTimeline.java']]
subprocess.run(cmd,check=True)
def dump(name):return {line.split('\t',1)[0]:json.loads(line.split('\t',1)[1]) for line in subprocess.check_output(['java','-cp',str(W),name],text=True).splitlines()}
parts=dump('DumpAccessories');extras=dump('DumpExtras')
(W/'source-geometry.json').write_text(json.dumps(parts,indent=2));(W/'source-meshes-poses.json').write_text(json.dumps(extras,indent=2))
# A small deterministic CPU rasterizer produces static source-model thumbnails once at build time.
# At runtime the menu draws one cached atlas sprite per visible tile, no model rendering or file IO.
S=3;TW=128;TH=96
textures={p.stem:np.asarray(Image.open(p).convert('RGB')) for p in (RES/'textures/cosmetics').glob('*.png')}
faces=[]
def cube(c,tex=None,color=0xffffffff,rot=None,pivot=None):
 x,y,z,w,h,d,*uv=c;u,v=(uv+[0,0])[:2];pts=np.array([[x+(w if i&1 else 0),y+(h if i&2 else 0),z+(d if i&4 else 0)] for i in range(8)],float)
 if rot is not None:pts=pts@rot.T+np.array(pivot)
 # vanilla unfolded cube UV panels
 qs=[([0,1,3,2],(u+d,v+d,w,h)),([5,4,6,7],(u+2*d+w,v+d,w,h)),([4,0,2,6],(u,v+d,d,h)),([1,5,7,3],(u+d+w,v+d,d,h)),([4,5,1,0],(u+d,v,w,d)),([2,3,7,6],(u+d+w,v,w,d))]
 for inds,uvrect in qs:
  p=pts[inds];faces.append((p,color,tex,uvrect))
def model(name,tex=None,color=0xffffffff):
 for c in parts[name]:cube(c,tex,color)
def rgb(c):return np.array([(c>>16)&255,(c>>8)&255,c&255],float)
def render(back=False,weapon=False):
 global faces
 angle=math.radians(155 if not back else -25);pitch=math.radians(-12)
 ca,sa=math.cos(angle),math.sin(angle);cp,sp=math.cos(pitch),math.sin(pitch)
 ry=np.array([[ca,0,sa],[0,1,0],[-sa,0,ca]]);rx=np.array([[1,0,0],[0,cp,-sp],[0,sp,cp]]);rot=rx@ry
 transformed=[(p@rot.T,c,t,uv) for p,c,t,uv in faces]
 allpts=np.concatenate([a[0] for a in transformed]);mn=allpts[:,:2].min(0);mx=allpts[:,:2].max(0);scale=min((TW-16)/(mx[0]-mn[0]),(TH-10)/(mx[1]-mn[1]))*S
 center=(mn+mx)*.5
 out=np.zeros((TH*S,TW*S,4),dtype=np.uint8);depth=np.full((TH*S,TW*S),-np.inf)
 for p,col,tex,uv in transformed:
  xy=(p[:,:2]-center)*scale+np.array([TW*S/2,TH*S/2]);normal=np.cross(p[1]-p[0],p[2]-p[0]);nl=np.linalg.norm(normal)
  light=.60+.40*abs(np.dot(normal/nl,np.array([-.35,-.65,.68]))) if nl else .8
  for ids,uvs in [([0,1,2],[(0,0),(1,0),(1,1)]),([0,2,3],[(0,0),(1,1),(0,1)])]:
   q=xy[ids];zz=p[ids,2];lo=np.maximum(0,np.floor(q.min(0)).astype(int));hi=np.minimum([TW*S-1,TH*S-1],np.ceil(q.max(0)).astype(int))
   if (hi<lo).any():continue
   xx,yy=np.meshgrid(np.arange(lo[0],hi[0]+1)+.5,np.arange(lo[1],hi[1]+1)+.5);a,b,c=q;den=(b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1])
   if abs(den)<1e-8:continue
   w0=((b[1]-c[1])*(xx-c[0])+(c[0]-b[0])*(yy-c[1]))/den;w1=((c[1]-a[1])*(xx-c[0])+(a[0]-c[0])*(yy-c[1]))/den;w2=1-w0-w1;z=w0*zz[0]+w1*zz[1]+w2*zz[2]
   ds=depth[lo[1]:hi[1]+1,lo[0]:hi[0]+1];mask=(w0>=-1e-6)&(w1>=-1e-6)&(w2>=-1e-6)&(z>=ds-1e-5)
   if not mask.any():continue
   cols=np.ones((*xx.shape,3))*rgb(col)
   if tex:
    tx=textures[tex];uvs=np.array(uvs);uu=w0*uvs[0,0]+w1*uvs[1,0]+w2*uvs[2,0];vv=w0*uvs[0,1]+w1*uvs[1,1]+w2*uvs[2,1];u,v,uw,vh=uv
    px=np.floor(u+uu*uw).astype(int)%tx.shape[1];py=np.floor(v+vv*vh).astype(int)%tx.shape[0];cols=cols*tx[py,px]/255
   region=out[lo[1]:hi[1]+1,lo[0]:hi[0]+1];region[mask,:3]=np.clip(cols[mask]*light,0,255).astype(np.uint8);region[mask,3]=255;ds[mask]=z[mask]
 im=Image.fromarray(out).resize((TW,TH),Image.Resampling.LANCZOS);faces=[];return im
entries=[]
def add(tab,name,back=False,weapon=False):entries.append((tab,name,render(back,weapon)))
def headbase():cube([-4,-8,-4,8,8,8],color=0xff66778e)
heads=[('Кепка','cap','accessory_cloth'),('Корона','crown','accessory_gold'),('Венок','wreath','accessory_leaf'),('Шляпа','hat','accessory_dark'),('Кошачьи ушки','catEars','accessory_dark'),('Кроличьи ушки','bunnyEars','accessory_purple'),('Рожки','horns','accessory_dark'),('Шапка','beanie','accessory_cloth'),('Шапка Санты','santaHat','accessory_xmas'),('Рожки оленя','reindeer','accessory_xmas'),('Наушники','headphones','accessory_dark'),('Шляпа мага','wizard','accessory_purple')]
for name,part,tex in heads:
 headbase();model(part,tex)
 if part=='reindeer':model('reindeerNose',color=0xffff3b3b)
 add(1,name)
for name,layers in [('Снежная корона',[('snowCrown',0xffd5f5ff)]),('Колпак эльфа',[('elfHat',0xff368968),('elfTrim',0xffffe9cb)]),('Снеговик на голове',[('snowmanTop',0xfff2fbff),('snowmanTopFace',0xff28384a)])]:
 headbase()
 for p,c in layers:model(p,color=c)
 add(1,name)
for name,part,tex in [('Тёмные','glasses','accessory_dark'),('Фиолетовые','glasses','accessory_purple'),('Защитные','goggles','accessory_gold')]:headbase();model(part,tex);add(2,name)
packs=[('Классический','backpack','accessory_cloth'),('Кристалл','crystal','accessory_purple'),('Мини-рюкзак','miniPack','accessory_cloth'),('Техно','techPack','accessory_dark'),('Подарок','giftPack','accessory_xmas'),('Мини-ёлка','treePack','accessory_xmas'),('Гирлянда','garland','accessory_xmas'),('Шарф','scarf','accessory_xmas')]
for name,part,tex in packs:
 model(part,tex)
 if part=='treePack':model('treeStar',color=0xffffe27a)
 if part=='garland':
  for i in range(10):model('bulb'+str(i),color=[0xffff4d5e,0xffffd166,0xff6fe3ff,0xff8dff8a,0xffff87c5][i%5])
 add(3,name,back=part not in ('scarf','garland'))
for name,layers in [('Шарф: Север',[('scarf',0xff92bddc),('scarfTail',0xffbfdced)]),('Крипер-рюкзак',[('creeperPack',0xff65b94a),('creeperFace',0xff142517)]),('Пчела',[('beePack',0xffffce45),('beeStripes',0xff352b21),('beeWings',0xffdcf7ff)]),('Снеговик-рюкзак',[('snowmanPack',0xffedf8ff),('snowmanFace',0xff28384a)]),('Праздничные сани',[('sleighPack',0xffbb5862)]),('Колокольчики',[('bellPack',0xffffd785),('bellClappers',0xff775024)])]:
 for p,c in layers:model(p,color=c)
 add(3,name,back=not name.startswith('Шарф'))
for name,c in [('Дождевик: Лёд',0xff81b7d0),('Дождевик: Графит',0xff202b38),('Парка: Север',0xff34485f)]:model('coat',color=c);model('coatTrim',color=0xffe4e7df if name.startswith('Парка') else 0xffb5d9ef);add(6,name)
# Wings match original WingFeature geometry. The '+' model is the separate seven-feather rig.
for shadow in (False,True):
 for detailed in (False,True):
  tex='wing_shadow' if shadow else 'wing_north'
  for side in (-1,1):
   def wingcube(x,y,z,w,h,d,u,v):cube([x if side==1 else -x-w,y,z,w,h,d,u,v],tex)
   if not detailed:
    for a in [(1,1,3,6,4,1,0,0),(5,2,3,6,4,1,0,0),(2,5,3,3,6,1,0,12),(5,5,3,3,8,1,0,12),(8,5,3,3,7,1,0,12),(11,4,3,3,6,1,0,12),(1,1,2.5,11,1,1,0,26)]:wingcube(*a)
   else:
    wingcube(1,1,2.7,10.5,1.2,1,0,26)
    for i in range(7):
     x=1.5+i*1.75;y=2+i*.38;length=7.5+math.sin(i/6*math.pi)*4
     wingcube(x,y,3,1.9,length,1,0,12);wingcube(x+.3,y+length-.2,3,.95,1.9,.8,0,12)
  add(0,'Крылья: '+('Тень' if shadow else 'Север')+(' +' if detailed else ''),back=True)
# Existing capes retain their original texture UV; no generated substitutes.
for name,tex in [('Серебряный','cape_silver'),('Тёмный','cape_dark'),('Atelier: Milano Oro','cape_atelier_milano'),('Atelier: Verde Rosso','cape_atelier_verde'),('Atelier: Paris Noir','cape_atelier_paris'),('Atelier: Riviera','cape_atelier_riviera'),('Atelier: Eclat','cape_atelier_eclat'),('Atelier: Rouge','cape_atelier_rouge')]:
 cube([-5,0,0,10,16,1,0,0],tex);add(0,name)
for i,name in enumerate(['Керамбит','Бабочка','Штык M9','Охотничий','Стилет','Леденец','Ледяной меч','Молот подарков','Посох снежинки']):
 for f in extras['knife'+str(i)]:
  p=np.array(f[:12]).reshape(4,3);p[:,1]*=-1;faces.append((p,int(f[12])&0xffffffff,None,(0,0,0,0)))
 add(4,name,weapon=True)
def rotation(a):
 x,y,z=a;cx,sx=math.cos(x),math.sin(x);cy,sy=math.cos(y),math.sin(y);cz,sz=math.cos(z),math.sin(z)
 return np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])@np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]])@np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]])
for name,p in extras.items():
 if name.startswith('knife'):continue
 # Sample the exact original timeline on a neutral mannequin; static icon, not a new animation.
 rb=rotation(p[:3]);hip=np.array([0,12,0]);bodypivot=hip-rb@hip
 for box,pivot,idx,col in [([-4,0,-2,8,12,4],[0,0,0],0,0xff739ccc),([-4,-8,-4,8,8,8],[0,0,0],3,0xffc0d0df),([-1,-2,-2,4,12,4],[5,2,0],6,0xffacc2dc),([-3,-2,-2,4,12,4],[-5,2,0],9,0xffacc2dc),([-2,0,-2,4,12,4],[1.9,12,0],12,0xff455b79),([-2,0,-2,4,12,4],[-1.9,12,0],15,0xff455b79)]:
  r=rotation(p[idx:idx+3]);pv=np.array(pivot,float)
  if idx in (3,6,9):r=rb@r;pv=hip+rb@(pv-hip)
  elif idx==0:pv=bodypivot
  cube(box,color=col,rot=r,pivot=pv)
 add(5,name)
# None selections intentionally keep the clear X icon.
cols=8;rows=math.ceil(len(entries)/cols);atlas=Image.new('RGBA',(cols*TW,rows*TH))
manifest=[]
for i,(tab,name,img) in enumerate(entries):
 atlas.paste(img,((i%cols)*TW,(i//cols)*TH));manifest.append({'tab':tab,'name':name,'index':i})
out=RES/'textures/cosmetics/cosmetic_previews.png';atlas.save(out,optimize=True)
(W/'preview-index.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2))
print(f'Created {len(entries)} source-model thumbnails; atlas {atlas.size}, {out.stat().st_size} bytes.')
