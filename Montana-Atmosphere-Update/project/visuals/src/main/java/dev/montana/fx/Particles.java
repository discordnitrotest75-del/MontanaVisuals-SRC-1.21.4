package dev.montana.fx;

import dev.montana.core.ColorSetting;
import dev.montana.render.Colors;
import dev.montana.render.W3D;

import java.util.ArrayList;
import java.util.Random;

/** Lightweight custom particle system (glow sprites / stars, never vanilla particles). */
public final class Particles {
    public static final Random RND = new Random();

    public static final class P {
        public double x, y, z, vx, vy, vz;
        public float age, life, size, offset, spin, gravity = 0, drag = 1.2f;
        public boolean collision,settled;public float bounce=.2f,groundFriction=7f,restLife=1.5f,restAge;
        public int kind; // 0 orb, 1 star, 2 spark (stretched along velocity)
    }

    public final ArrayList<P> list = new ArrayList<>();
    public int max = 1500;
    private final double[] currencyQuad=new double[12],currencyRotation=new double[9];

    public P add(double x, double y, double z, double vx, double vy, double vz, float life, float size, int kind) {
        int cap=RenderSafety.capacity(max,dev.montana.modules.Optimization.fxScale());
        if(list.size()>=cap)list.subList(0,list.size()-cap+1).clear();
        P p = new P();
        p.x = x; p.y = y; p.z = z; p.vx = vx; p.vy = vy; p.vz = vz; p.life = Math.max(0.05f, life); p.size = size; p.kind = kind;
        p.offset = RND.nextFloat(); p.spin = (RND.nextFloat() - .5f) * 6;
        list.add(p);
        return p;
    }

    /** Random burst in a sphere. */
    public void burst(double x, double y, double z, int n, double speed, float life, float size, int kind, float gravity) {
        for (int i = 0; i < n; i++) {
            double u = RND.nextDouble() * 2 - 1, th = RND.nextDouble() * Math.PI * 2, s = Math.sqrt(1 - u * u);
            double sp = speed * (0.45 + RND.nextDouble() * 0.75);
            P p = add(x, y, z, Math.cos(th) * s * sp, u * sp, Math.sin(th) * s * sp, life * (0.6f + RND.nextFloat() * 0.7f), size * (0.6f + RND.nextFloat() * 0.8f), kind);
            p.gravity = gravity;
        }
    }

    public void clear() { list.clear(); }

    /** Integrate and draw. */
    public void render(ColorSetting color, float opacity) {
        float dt = net.minecraft.client.MinecraftClient.getInstance().isPaused()?0:RenderSafety.delta(W3D.dt);
        for (int i = list.size() - 1; i >= 0; i--) {
            P p = list.get(i);
            if(!Double.isFinite(p.x)||!Double.isFinite(p.y)||!Double.isFinite(p.z)||!Double.isFinite(p.vx)||!Double.isFinite(p.vy)||!Double.isFinite(p.vz)||!Float.isFinite(p.age)||!Float.isFinite(p.life)||!Float.isFinite(p.size)){list.remove(i);continue;}
            p.age += dt;
            if (p.age >= p.life) { list.remove(i); continue; }
            float k = (float) Math.exp(-p.drag * dt);
            p.vx *= k; p.vz *= k; p.vy = p.vy * ((p.kind==5||p.kind==6)?(float)Math.exp(-.08f*dt):k) - p.gravity * dt;
            if(p.collision&&dt>0)move(p,dt);else {p.x += p.vx * dt;p.y += p.vy * dt;p.z += p.vz * dt;}
            if(p.settled){p.restAge+=dt;if(p.restAge>=p.restLife){list.remove(i);continue;}}
            if(!W3D.visibleSphere(p.x,p.y,p.z,Math.max(.1,p.size*2)))continue;
            float t = p.age / p.life;
            boolean currency=p.kind==5||p.kind==6;
            float fade = currency?Math.min(1,p.age/.08f):(t < 0.12f ? t / 0.12f : (1 - t) / 0.88f);
            if(currency&&!p.settled)fade*=Math.min(1,(p.life-p.age)/.5f);
            if(p.settled)fade*=Math.min(1,Math.max(0,(p.restLife-p.restAge)/.4f));
            fade = Math.max(0, fade);
            int c = Colors.mulAlpha(color.get(p.offset), opacity * fade);
            float s = p.size * (0.55f + 0.45f * (1 - t));
            switch (p.kind) {
                case 5,6 -> currency(p,p.size,Colors.mulAlpha(color.get(p.offset),fade),opacity);
                case 1 -> W3D.star5(p.x, p.y, p.z, s * 1.7f, p.spin * p.age * .35f, c);
                case 4 -> W3D.heart(p.x, p.y, p.z, s * 1.7f, p.spin * p.age * .15f, c);
                case 3 -> W3D.galaxy(p.x, p.y, p.z, s * 2.2f, p.spin * p.age, c);
                case 2 -> {
                    double sp = Math.sqrt(p.vx * p.vx + p.vy * p.vy + p.vz * p.vz);
                    double l = Math.min(0.35, sp * 0.045) + 0.02;
                    if (sp > 1e-4) W3D.line(p.x, p.y, p.z, p.x - p.vx / sp * l, p.y - p.vy / sp * l, p.z - p.vz / sp * l, s * 0.35f, c, Colors.withAlpha(c, 0));
                    W3D.sprite(p.x, p.y, p.z, s * 0.7f, c);
                }
                default -> W3D.sprite(p.x, p.y, p.z, s, c);
            }
        }
    }
    private static double groundLift(P p){
        if(p.kind!=5&&p.kind!=6)return 0;
        double air=p.age-p.restAge,pitch=Math.sin(p.offset*19)+p.spin*air*.65;
        if(p.settled){double t=Math.min(1,p.restAge/.2);t=t*t*(3-2*t);pitch=pitch*(1-t)-Math.PI/2*t;}
        return p.size*(Math.abs(Math.cos(pitch))*1.18+Math.abs(Math.sin(pitch))*.075);
    }
    private static double snowTop(P p,double x,double z){
        var world=net.minecraft.client.MinecraftClient.getInstance().world;
        return dev.montana.fx.SnowSurface.top(world,x,z);
    }
    private static double snowCrossing(P p,net.minecraft.util.math.Vec3d a,net.minecraft.util.math.Vec3d b){
        if(b.y>=a.y)return Double.NaN;
        int n=Math.max(1,Math.min(32,(int)Math.ceil(Math.hypot(b.x-a.x,b.z-a.z)*4)));
        for(int i=0;i<=n;i++){
            double s=i/(double)n,top=snowTop(p,a.x+(b.x-a.x)*s,a.z+(b.z-a.z)*s);
            if(!Double.isFinite(top)||top>a.y+.01||top<b.y-.001)continue;
            double t=Math.max(0,Math.min(1,(a.y-top)/(a.y-b.y))),x=a.x+(b.x-a.x)*t,z=a.z+(b.z-a.z)*t;
            double exact=snowTop(p,x,z);if(Double.isFinite(exact)&&Math.abs(exact-top)<.002)return t;
        }return Double.NaN;
    }
    private static void move(P p,float dt){
        var mc=net.minecraft.client.MinecraftClient.getInstance();
        if(mc.world==null||mc.player==null)return;
        if(p.settled){
            double top=snowTop(p,p.x,p.z),bottom=p.y-groundLift(p);
            // A growing visible layer raises resting particles, but a roof above never teleports them.
            if(Double.isFinite(top)&&top>=bottom-.5&&top<=bottom+.5)p.y=top+.008+groundLift(p);
            double friction=Math.exp(-p.groundFriction*dt);p.vx*=friction;p.vz*=friction;
            var a=new net.minecraft.util.math.Vec3d(p.x,p.y,p.z);var b=a.add(p.vx*dt,0,p.vz*dt);
            var side=mc.world.raycast(new net.minecraft.world.RaycastContext(a,b,net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.NONE,mc.player));
            if(side.getType()==net.minecraft.util.hit.HitResult.Type.MISS){p.x=b.x;p.z=b.z;}else{p.vx=p.vz=0;}
            double support=snowTop(p,p.x,p.z);
            if(Double.isFinite(support)&&Math.abs((p.y-groundLift(p))-(support+.008))<.03){p.vy=0;return;}
            var down=mc.world.raycast(new net.minecraft.world.RaycastContext(new net.minecraft.util.math.Vec3d(p.x,p.y+.025,p.z),new net.minecraft.util.math.Vec3d(p.x,p.y-groundLift(p)-.25,p.z),net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.NONE,mc.player));
            if(down.getType()!=net.minecraft.util.hit.HitResult.Type.MISS&&down.getSide()==net.minecraft.util.math.Direction.UP){p.y=down.getPos().y+.008+groundLift(p);p.vy=0;return;}
            p.settled=false;p.restAge=0;
        }
        int steps=Math.min(8,Math.max(1,(int)Math.ceil(Math.sqrt(p.vx*p.vx+p.vy*p.vy+p.vz*p.vz)*dt/.18)));
        double h=dt/steps;
        for(int i=0;i<steps;i++){
            double lift=groundLift(p);var a=new net.minecraft.util.math.Vec3d(p.x,p.y-lift,p.z);var b=a.add(p.vx*h,p.vy*h,p.vz*h);
            var hit=mc.world.raycast(new net.minecraft.world.RaycastContext(a,b,net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.NONE,mc.player));
            double snowT=snowCrossing(p,a,b);
            double blockDistance=hit.getType()==net.minecraft.util.hit.HitResult.Type.MISS?Double.POSITIVE_INFINITY:a.squaredDistanceTo(hit.getPos());
            if(Double.isFinite(snowT)&&a.squaredDistanceTo(a.lerp(b,snowT))<=blockDistance+.0001){
                var at=a.lerp(b,snowT);p.x=at.x;p.y=at.y+.008+lift;p.z=at.z;
                p.vy=-p.vy*p.bounce;p.vx*=Math.exp(-p.groundFriction*dt);p.vz*=Math.exp(-p.groundFriction*dt);
                if(Math.abs(p.vy)<.5){p.settled=true;p.vy=0;}continue;
            }
            if(hit.getType()!=net.minecraft.util.hit.HitResult.Type.MISS){
                var side=hit.getSide();var at=hit.getPos().add(side.getOffsetX()*.006,side.getOffsetY()*.008+lift,side.getOffsetZ()*.006);p.x=at.x;p.y=at.y;p.z=at.z;
                switch(side.getAxis()){case X->p.vx=-p.vx*p.bounce;case Y->p.vy=-p.vy*p.bounce;case Z->p.vz=-p.vz*p.bounce;}
                if(side==net.minecraft.util.math.Direction.UP){p.vx*=Math.exp(-p.groundFriction*dt);p.vz*=Math.exp(-p.groundFriction*dt);if(Math.abs(p.vy)<.5){p.settled=true;p.vy=0;}}
            }else{p.x=b.x;p.y=b.y+lift;p.z=b.z;}
        }
    }
    private void currency(P p,float size,int color,float opacity){
        var mesh=CurrencyMesh.get(p.kind==6);double air=p.age-p.restAge;
        double yaw=p.offset*Math.PI*2+p.spin*air*.45,roll=p.spin*air*.5,pitch=Math.sin(p.offset*19)+p.spin*air*.65;
        if(p.settled){double t=Math.min(1,p.restAge/.2);t=t*t*(3-2*t);pitch=pitch*(1-t)-Math.PI/2*t;}
        double[] q=currencyQuad,rotation=currencyRotation;CurrencyMesh.rotation(yaw,pitch,roll,rotation);int previous=W3D.blend;boolean solid=W3D.solid;W3D.blend=W3D.ALPHA;W3D.solid=(color>>>24)>=250&&opacity>=.9f;if(W3D.solid)color=Colors.withAlpha(color,255);else color=Colors.mulAlpha(color,opacity);
        try{for(int i=0;i<mesh.n;i++){
            CurrencyMesh.transform(mesh.pos,i*12,rotation,size,p.x,p.y,p.z,q);
            double nx=rotation[0]*mesh.nor[i*3]+rotation[1]*mesh.nor[i*3+1]+rotation[2]*mesh.nor[i*3+2];
            double ny=rotation[3]*mesh.nor[i*3]+rotation[4]*mesh.nor[i*3+1]+rotation[5]*mesh.nor[i*3+2];
            double nz=rotation[6]*mesh.nor[i*3]+rotation[7]*mesh.nor[i*3+1]+rotation[8]*mesh.nor[i*3+2];
            double light=.48+.52*Math.max(0,nx*.25+ny*.85+nz*.46);
            int c=Colors.mulAlpha(color,1);c=(c&0xff000000)|((int)(((c>>>16)&255)*light)<<16)|((int)(((c>>>8)&255)*light)<<8)|(int)((c&255)*light);
            W3D.quad(q[0],q[1],q[2],q[3],q[4],q[5],q[6],q[7],q[8],q[9],q[10],q[11],c,c,c,c);
        }}finally{W3D.blend=previous;W3D.solid=solid;}
    }
}
