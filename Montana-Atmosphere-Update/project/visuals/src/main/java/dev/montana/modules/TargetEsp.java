package dev.montana.modules;

import dev.montana.Montana;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.fx.Proj;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/** Animated highlight of the current target with many styles. Only visible (line-of-sight) targets are marked. */
public final class TargetEsp extends Module {
    private final ModeSetting style = mode("Стиль", "Призрак", "Призрак", "Кристаллы", "Квадрат", "Кольца", "Ленты", "Контур", "EU-звёзды", "Индикатор");
    private final ModeSetting trigger = mode("Срабатывание", "Наведение и удар", "Наведение и удар", "Наведение", "Удар");
    private final ColorSetting color = color("Цвет");
    private final ColorSetting squareColor = color("Цвет квадрата", ColorSetting.Mode.CUSTOM, 0xffffe52b);
    private final BoolSetting hitEnabled = bool("Цвет при ударе", true);
    private final ColorSetting hitColor = color("Цвет удара", ColorSetting.Mode.CUSTOM, 0xffff4b55);
    private final NumberSetting hitDuration = num("Длительность вспышки", .1, 2, .05, .55).suffix("с");
    private final BoolSetting hitPulse = bool("Пульсация при ударе", true);
    private final NumberSetting pulseStrength = num("Сила пульсации", 0, 1, .05, .3);
    private final NumberSetting size = num("Размер", .4, 2.5, .05, 1);
    private final NumberSetting speed = num("Скорость", .1, 4, .05, 1);
    private final NumberSetting count = num("Количество", 1, 8, 1, 3);
    private final NumberSetting tail = num("Длина хвоста", 4, 40, 1, 18);
    private final NumberSetting thickness = num("Толщина", .2, 3, .05, 1);
    private final NumberSetting opacity = num("Прозрачность", .1, 1, .05, .9);
    private final NumberSetting duration = num("Время после удара", .5, 10, .5, 3).suffix("с");

    private final NumberSetting euCount=num("EU: количество звёзд",3,24,1,12),euRadius=num("EU: радиус орбиты",.3,2.5,.05,1.2),euHeight=num("EU: высота",0,1.5,.05,.55),euSize=num("EU: размер звезды",.025,.35,.005,.09),euInner=num("EU: форма лучей",.15,.8,.01,.45);
    private final ColorSetting euColor=color("EU: цвет звёзд",ColorSetting.Mode.CUSTOM,0xffffd447),euEdgeColor=color("EU: цвет обводки",ColorSetting.Mode.CUSTOM,0xff32405f);
    private final ModeSetting euPlane=mode("EU: плоскость","Лицом к камере","Лицом к камере","Горизонтально");
    private final BoolSetting euOrbit=bool("EU: вращать орбиту",true),euSpin=bool("EU: вращать сами звёзды",false),euClockwise=bool("EU: по часовой стрелке",true),euBoost=bool("EU: ускорять при ударе",true),euFill=bool("EU: заливка",true),euOutline=bool("EU: обводка",false),euGlow=bool("EU: свечение",true);
    private final NumberSetting euOrbitSpeed=num("EU: скорость орбиты",0,360,5,35).suffix("°/с"),euSpinSpeed=num("EU: скорость звёзд",0,720,10,90).suffix("°/с"),euBoostPower=num("EU: ускорение удара",1,8,.25,3),euBoostTime=num("EU: время ускорения",.1,3,.05,.7).suffix("с"),euStart=num("EU: начальный угол",0,360,1,0),euGlowPower=num("EU: сила свечения",0,1,.05,.2),euEdgeWidth=num("EU: толщина обводки",.002,.03,.001,.006);
    private long euClock;private double euAngle,euSpinAngle;private final double[] euX=new double[10],euY=new double[10],euZ=new double[10];

    private final BoolSetting bandScan=bool("Индикатор: сканирование",true),bandGlow=bool("Индикатор: свечение",true);
    private final NumberSetting bandHeight=num("Индикатор: высота",0,1,.05,.55),bandArc=num("Индикатор: длина дуги",.15,1,.05,.8);
    private static final int RIBBON_STEPS = 34;
    private final double[] rx = new double[RIBBON_STEPS], ry = new double[RIBBON_STEPS], rz = new double[RIBBON_STEPS];
    private final float[] rw = new float[RIBBON_STEPS];
    private final int[] rc = new int[RIBBON_STEPS];

    private Entity target;
    private long until;
    private long hitAt;
    private Entity hitTarget;
    private float fade;
    private double lx, ly, lz, lh, lw; // last position (so the effect can fade out after the target is gone)

    public TargetEsp() {
        super("Target ESP", "Подсветка цели в стиле Pulse: призраки, кристаллы, квадрат, кольца, ленты", Category.VISUALS, "target");
        euColor.set(0xffffd447);euEdgeColor.set(0xff32405f);
        for(Setting<?> setting:new Setting<?>[]{euCount,euRadius,euHeight,euSize,euInner,euColor,euEdgeColor,euPlane,euOrbit,euSpin,euClockwise,euBoost,euFill,euOutline,euGlow,euOrbitSpeed,euSpinSpeed,euBoostPower,euBoostTime,euStart,euGlowPower,euEdgeWidth})setting.visibleIf(()->style.is("EU-звёзды"));
        euOrbitSpeed.visibleIf(()->style.is("EU-звёзды")&&euOrbit.on());euSpinSpeed.visibleIf(()->style.is("EU-звёзды")&&euSpin.on());euBoostPower.visibleIf(()->style.is("EU-звёзды")&&euBoost.on());euBoostTime.visibleIf(()->style.is("EU-звёзды")&&euBoost.on());euEdgeColor.visibleIf(()->style.is("EU-звёзды")&&euOutline.on());euEdgeWidth.visibleIf(()->style.is("EU-звёзды")&&euOutline.on());euGlowPower.visibleIf(()->style.is("EU-звёзды")&&euGlow.on());speed.visibleIf(()->!style.is("EU-звёзды"));
        for(Setting<?> setting:new Setting<?>[]{bandScan,bandGlow,bandHeight,bandArc})setting.visibleIf(()->style.is("Индикатор"));
        squareColor.visibleIf(() -> style.is("Квадрат"));
        color.visibleIf(() -> !style.is("Квадрат")&&!style.is("EU-звёзды"));
        count.visibleIf(() -> !style.is("Квадрат") && !style.is("Контур")&&!style.is("EU-звёзды"));
        tail.visibleIf(() -> style.is("Призрак"));
        duration.visibleIf(() -> !trigger.is("Наведение"));
        hitColor.visibleIf(hitEnabled::on);
        pulseStrength.visibleIf(hitPulse::on);
        hitDuration.visibleIf(() -> hitEnabled.on() || hitPulse.on());
    }

    public void onDisable() { euClock=0;euAngle=euSpinAngle=0;target = null; hitTarget = null; hitAt = until = 0; fade = 0; }

    public void onAttack(Entity e) {
        if (!(e instanceof LivingEntity)) return;
        long now = System.currentTimeMillis();
        hitAt = now; hitTarget = e;
        if (!trigger.is("Наведение")) { target = e; until = now + (long) (duration.d() * 1000); }
    }

    private float hitAmount() {
        if (target == null || target != hitTarget || hitAt == 0) return 0;
        float progress = (System.currentTimeMillis() - hitAt) / (1000f * hitDuration.f());
        if (progress < 0 || progress >= 1) return 0;
        // Quick onset and a gentle, frame-rate-independent return.
        float remain = 1f - progress;
        return remain * remain * (3f - 2f * remain);
    }

    private int effectColor(float offset) {
        int base = color.get(offset);
        return hitEnabled.on() ? Colors.lerp(base, hitColor.get(offset), hitAmount()) : base;
    }

    private boolean screenStyle() { return style.is("Квадрат"); }

    private boolean visible(MinecraftClient mc, Entity e) {
        return e != null && e.isAlive() && !e.isRemoved() && !e.isInvisibleTo(mc.player) && mc.player.canSee(e);
    }

    private void update(MinecraftClient mc, float td) {
        long now = System.currentTimeMillis();
        // Never keep following, fading or projecting a target once it is hidden.
        if(target!=null&&!visible(mc,target)){target=null;hitTarget=null;fade=0;until=0;}
        if (!trigger.is("Удар") && mc.targetedEntity instanceof LivingEntity l && visible(mc, l)) {
            if (target != l) fade = Math.min(fade, 0.2f);
            target = l; until = Math.max(until, now + 350);
        }
        boolean active = target != null && visible(mc, target) && now < until;
        fade = Anim.to(fade, active ? 1 : 0, active ? 10 : 7);
        if (target != null && !target.isRemoved()) {
            var p = target.getLerpedPos(td);
            lx = p.x; ly = p.y; lz = p.z; lh = target.getHeight(); lw = target.getWidth();
        }
        if (!active && fade < 0.01f) target = null;
    }

    @Override
    public void onRender3D(float td) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        update(mc, td);
        if (fade < 0.01f) return;
        double x = lx, y = ly, z = lz, hgt = lh;
        double r = (Math.max(lw * 0.8, 0.38) * size.d() + 0.12) * (hitPulse.on() ? 1 + hitAmount() * pulseStrength.d() : 1);
        double t = Montana.time() * speed.d();
        float a = fade * opacity.f(), th = thickness.f();
        int n = count.i();
        // All target effects are depth-tested and are only generated for visible targets.
        float appear = Anim.easeOutBack(fade);
        switch (style.get()) {
            case "Индикатор" -> {
                double scan=bandScan.on()?Math.max(.05,Math.min(.95,bandHeight.d()+Math.sin(t*1.25)*.35)):bandHeight.d();double yy=y+hgt*scan;
                int old=W3D.blend;boolean solid=W3D.solid;W3D.blend=W3D.ALPHA;W3D.solid=false;
                try{int c=Colors.mulAlpha(effectColor(0),a);if(bandGlow.on())W3D.ringH(x,yy,z,r*appear,.085f*th,64,t*.65,Colors.mulAlpha(c,.12f));W3D.ringH(x,yy,z,r*appear,.022f*th,64,t*.65,c,Colors.mulAlpha(c,0),0,bandArc.d());}finally{W3D.blend=old;W3D.solid=solid;}
            }
            case "EU-звёзды" -> renderEuStars(x,y,z,hgt,r*appear,a,th);
            case "Квадрат" -> {
                // Analytic signed-distance chevrons in one camera-facing quad: no texture corners.
                double radius=Math.max(.48,lw*.82)*size.d()*Math.max(.01,appear)*(hitPulse.on()?1+hitAmount()*pulseStrength.d():1),cy=y+hgt*.53;
                double vx=W3D.cx-x,vy=W3D.cy-cy,vz=W3D.cz-z,dist=Math.sqrt(vx*vx+vy*vy+vz*vz);
                double front=Math.min(Math.max(lw*.9,.48),dist*.45);
                if(dist>1e-6){vx*=front/dist;vy*=front/dist;vz*=front/dist;}else{vx=vy=vz=0;}
                int base=squareColor.get(0);if(hitEnabled.on())base=Colors.lerp(base,hitColor.get(0),hitAmount());
                renderSquare(x+vx,cy+vy,z+vz,radius,(float)(t*.35),th,Colors.mulAlpha(base,a));
            }
            case "Призрак" -> {
                // Preserve the original orbit, thickness and taper. Denser overlapping samples
                // smooth the trail; a subtle larger halo adds blur without extra rings.
                int len=tail.i();
                for(int k=0;k<n;k++){
                    double phase=k*Math.PI*2/n;
                    for(int j=len-1;j>=0;j--){
                        double oldJ=j,ang=t*2.6+phase-oldJ*.085;
                        double yy=y+hgt*(.52+.34*Math.sin(ang*.9+phase*1.7));
                        double rr=r*appear*(1+.08*Math.sin(ang*2));float f=1-j/(float)len;
                        int c=Colors.mulAlpha(effectColor(k/(float)n+(float)oldJ*.01f),a*f*f);
                        float width=(.05f+.13f*f)*size.f()*th;
                        double px=x+Math.cos(ang)*rr,pz=z+Math.sin(ang)*rr;
                        W3D.sprite(px,yy,pz,width*1.8f,Colors.mulAlpha(c,.22f));W3D.sprite(px,yy,pz,width,c);
                    }
                }
            }
            case "Кольца" -> {
                for (int i = 0; i < n; i++) {
                    double ph = (t * .3 + (double) i / n) % 1;
                    int c = Colors.mulAlpha(effectColor((float) i / n), a * (float) Math.sin(Math.PI * ph));
                    W3D.ringH(x, y + hgt * ph, z, r * appear, .03f * th, 56, 0, c);
                }
            }
            case "Ленты" -> {
                // Pulse-style: up to 4 rotating ribbons; buffers are reused every frame.
                int steps = RIBBON_STEPS, ribbons = Math.min(4, n);
                double[] xs = rx, ys = ry, zs = rz;
                float[] ws = rw;
                int[] cs = rc;
                for (int i = 0; i < ribbons; i++) {
                    for (int j = 0; j < steps; j++) {
                        float f = (float) j / (steps - 1);
                        double aa = t * 2 + i * Math.PI * 2 / ribbons + f * 5;
                        xs[j] = x + Math.cos(aa) * r * appear; ys[j] = y + f * hgt; zs[j] = z + Math.sin(aa) * r * appear;
                        ws[j] = .05f * th;
                        cs[j] = Colors.mulAlpha(effectColor((float) i / ribbons + f * .3f), a * (float) Math.sin(Math.PI * f));
                    }
                    W3D.ribbon(xs, ys, zs, ws, cs, steps);
                }
            }
            case "Контур" -> renderContour(x, y, z, hgt, (float)(r * appear), th, a, t);
            case "Кристаллы" -> {
                for (int i = 0; i < n; i++) {
                    double aa = t * 1.6 + i * Math.PI * 2 / n;
                    double yy = y + hgt * (.25 + .5 * (0.5 + 0.5 * Math.sin(t * 1.2 + i)));
                    W3D.crystal(x + Math.cos(aa) * r * appear, yy, z + Math.sin(aa) * r * appear, .12f * size.f(), t * 2 + i, Colors.mulAlpha(effectColor((float) i / n), a));
                }
            }
        }
    }

    /** Five-point vector stars. Uses existing manual-target/visibility gate; never aims or attacks. */
    private void renderEuStars(double x,double y,double z,double height,double radius,float alpha,float thickness){
        long nano=System.nanoTime();double dt=euClock==0?0:Math.max(0,(nano-euClock)/1_000_000_000.0);euClock=nano;
        double elapsed=(System.currentTimeMillis()-hitAt)/1000.0,multiplier=euBoost.on()&&target==hitTarget&&hitAt!=0?dev.montana.fx.EuStarsMath.boost(elapsed,euBoostTime.d(),euBoostPower.d()):1;
        euAngle=dev.montana.fx.EuStarsMath.phase(euAngle,dt,euOrbit.on()?euOrbitSpeed.d():0,multiplier,euClockwise.on());euSpinAngle=dev.montana.fx.EuStarsMath.phase(euSpinAngle,dt,euSpin.on()?euSpinSpeed.d():0,multiplier,euClockwise.on());
        double cy=y+height*euHeight.d();boolean camera=euPlane.is("Лицом к камере");
        if(camera){double dx=W3D.cx-x,dy=W3D.cy-cy,dz=W3D.cz-z,dist=Math.sqrt(dx*dx+dy*dy+dz*dz);if(dist>1e-6){double front=Math.min(Math.max(lw*.9,.48),dist*.45)/dist;x+=dx*front;cy+=dy*front;z+=dz*front;}}
        int oldBlend=W3D.blend;boolean oldSolid=W3D.solid;W3D.blend=W3D.ALPHA;W3D.solid=false;
        try{int count=euCount.i();for(int k=0;k<count;k++){
            double angle=euAngle+Math.toRadians(euStart.d())+k*Math.PI*2/count,ca=Math.cos(angle)*radius*euRadius.d(),sa=Math.sin(angle)*radius*euRadius.d();
            double px=x+(camera?W3D.rx*ca+W3D.ux*sa:ca),py=cy+(camera?W3D.ry*ca+W3D.uy*sa:0),pz=z+(camera?W3D.rz*ca+W3D.uz*sa:sa);
            int base=euColor.get(k/(float)count);if(hitEnabled.on())base=Colors.lerp(base,hitColor.get(k/(float)count),hitAmount());int color=Colors.mulAlpha(base,alpha),edge=Colors.mulAlpha(euEdgeColor.get(k/(float)count),alpha);double scale=euSize.d()*(hitPulse.on()?1+hitAmount()*pulseStrength.d():1);
            if(euGlow.on())W3D.sprite(px,py,pz,(float)scale*2,Colors.mulAlpha(color,euGlowPower.f()));
            for(int i=0;i<10;i++){double sx=dev.montana.fx.EuStarsMath.x(i,euSpinAngle,euInner.d())*scale,sy=-dev.montana.fx.EuStarsMath.y(i,euSpinAngle,euInner.d())*scale;euX[i]=px+W3D.rx*sx+W3D.ux*sy;euY[i]=py+W3D.ry*sx+W3D.uy*sy;euZ[i]=pz+W3D.rz*sx+W3D.uz*sy;}
            for(int i=0;i<10;i++){int next=(i+1)%10;if(euFill.on())W3D.tri(px,py,pz,euX[i],euY[i],euZ[i],euX[next],euY[next],euZ[next],color,color,color);if(euOutline.on()||!euFill.on())W3D.line(euX[i],euY[i],euZ[i],euX[next],euY[next],euZ[next],euEdgeWidth.f()*thickness,euOutline.on()?edge:color,euOutline.on()?edge:color);}
        }}finally{W3D.blend=oldBlend;W3D.solid=oldSolid;}
    }

    /** Texture-free vector cage around the visible target, with depth testing left on. */
    private void renderContour(double x,double y,double z,double h,float radius,float th,float alpha,double time){
        float ry=Math.max(.28f,radius*.55f), topY=(float)(y+h);
        int segments=32, connectors=8;
        for(int layer=1;layer>=0;layer--){
            float scale=layer==0?1f:1.10f;
            float width=(layer==0?.018f:.07f)*th;
            float strength=alpha*(layer==0?.82f:.20f);
            int base=Colors.mulAlpha(effectColor(0),strength);
            W3D.ringH(x,y+.035,z,ry*scale,width,segments,(double)time*.16,base);
            W3D.ringH(x,y+topY-y-.035,z,ry*scale,width,segments,(double)time*.16,Colors.mulAlpha(effectColor(.52f),strength*.84f));
            for(int i=0;i<connectors;i++){
                double angle=Math.PI*2*i/connectors+(double)time*.16;
                double px=x+Math.cos(angle)*ry*scale,pz=z+Math.sin(angle)*ry*scale;
                int c=Colors.mulAlpha(effectColor(i/(float)connectors),strength*(.72f+.28f*(float)Math.sin(time+i)));
                W3D.line(px,y+.045,pz,px,topY-.045,pz,width*1.35f,c,c);
            }
        }
    }

    private static void renderSquare(double x,double y,double z,double radius,float angle,float thickness,int color){
        var program=Shaders.program(Shaders.TARGET_SQUARE);if(program==null)return;
        float side=(float)(radius*1.65);double ax=W3D.rx*side,ay=W3D.ry*side,az=W3D.rz*side,bx=W3D.ux*side,by=W3D.uy*side,bz=W3D.uz*side;
        var b=net.minecraft.client.render.Tessellator.getInstance().begin(net.minecraft.client.render.VertexFormat.DrawMode.QUADS,net.minecraft.client.render.VertexFormats.POSITION_TEXTURE_COLOR);
        squareVertex(b,x-ax-bx,y-ay-by,z-az-bz,-1,-1,color);squareVertex(b,x-ax+bx,y-ay+by,z-az+bz,-1,1,color);squareVertex(b,x+ax+bx,y+ay+by,z+az+bz,1,1,color);squareVertex(b,x+ax-bx,y+ay-by,z+az-bz,1,-1,color);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f,1f,1f,1f);com.mojang.blaze3d.systems.RenderSystem.enableBlend();com.mojang.blaze3d.systems.RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SrcFactor.SRC_ALPHA,com.mojang.blaze3d.platform.GlStateManager.DstFactor.ONE);com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();com.mojang.blaze3d.systems.RenderSystem.depthMask(false);com.mojang.blaze3d.systems.RenderSystem.disableCull();
        program=Shaders.use(Shaders.TARGET_SQUARE);Shaders.set(program,"SquareParams",angle,thickness,1,0);net.minecraft.client.render.BufferRenderer.drawWithGlobalProgram(b.end());
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();com.mojang.blaze3d.systems.RenderSystem.depthMask(true);com.mojang.blaze3d.systems.RenderSystem.enableCull();com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }
    private static void squareVertex(net.minecraft.client.render.BufferBuilder b,double x,double y,double z,float u,float v,int color){b.vertex((float)(x-W3D.cx),(float)(y-W3D.cy),(float)(z-W3D.cz)).texture(u,v).color(color);}

}
