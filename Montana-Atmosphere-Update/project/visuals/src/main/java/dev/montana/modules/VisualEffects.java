package dev.montana.modules;

import dev.montana.Montana;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.fx.Ghost;
import dev.montana.fx.Particles;
import dev.montana.fx.CustomCircle;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.*;

/** Custom-rendered combat / movement effects. Everything is drawn with Montana's glow primitives. */
public final class VisualEffects {
    private VisualEffects() {}

    public static void register() {
        ModuleManager.register(new JumpCircles());
        ModuleManager.register(new HitEffects());
        ModuleManager.register(new KillEffect());
        ModuleManager.register(new TotemParticles());
        ModuleManager.register(new Trails());
        ModuleManager.register(new ChinaHat());
        ModuleManager.register(new Nimb());
        ModuleManager.register(new Crosshair());
    }

    public static int hitTint(LivingEntity e){return HitColor.I==null?0:HitColor.I.value(e);}
    public static boolean hitTintArmor(){return HitColor.I!=null&&HitColor.I.armor();}
    public static boolean hitTintBody(){return HitColor.I!=null&&HitColor.I.body();}
    public static boolean hitFlat(){return HitColor.I!=null&&HitColor.I.flat();}
    static final Random RND = Particles.RND;

    static boolean firstPerson() { return MinecraftClient.getInstance().options.getPerspective().isFirstPerson(); }

    /** Gradient ring (colour follows the colour setting offset around the circle). */
    static void gradientRing(double x, double y, double z, double r, float w, double rot, ColorSetting col, float alpha) {
        int parts = 12;
        for (int i = 0; i < parts; i++) {
            float o0 = (float) i / parts, o1 = (float) (i + 1) / parts;
            int c0 = Colors.mulAlpha(col.get(tri(o0)), alpha), c1 = Colors.mulAlpha(col.get(tri(o1)), alpha);
            W3D.ringH(x, y, z, r, w, 96, rot, c0, c1, o0, o1);
        }
    }

    /** 0..1..0 so gradients/rainbows are seamless around a circle. */
    static float tri(float o) { return o < .5f ? o * 2 : (1 - o) * 2; }

    static float fadeInOut(float t, float in) { return Math.max(0, Math.min(1, t / in)) * (1 - t); }

    // ==================================================================== Jump Circles
    public static final class JumpCircles extends Module {
        final ModeSetting style = mode("Стиль", "Неоновое кольцо", "Неоновое кольцо", "Круг", "Двойной круг", "Шестиугольник", "Круг + частицы", "Свой рисунок", "Силуэт");
        final ButtonSetting editor = button("Открыть редактор рисунка", () -> MinecraftClient.getInstance().setScreen(new dev.montana.gui.CustomCircleScreen(MinecraftClient.getInstance().currentScreen, this)));
        final ColorSetting color = color("Цвет");
        { group("Анимация"); }
        final ModeSetting anim = mode("Тип анимации", "Расширение", "Расширение", "Пульс", "Затухание", "Вращение");
        final NumberSetting radius = num("Радиус", .4, 4, .05, 1.4);
        final NumberSetting duration = num("Длительность", .3, 4, .1, 1.2).suffix("с");
        final NumberSetting speed = num("Скорость", .2, 4, .1, 1).suffix("x");
        final NumberSetting spin = num("Вращение", -360, 360, 5, 35).suffix("°/с");
        final NumberSetting thickness = num("Толщина", .2, 3, .05, 1);
        final NumberSetting opacity = num("Прозрачность", .1, 1, .05, .9);
        final BoolSetting fill = bool("Заливка внутри", true);
        { group("Свечение"); }
        final BoolSetting glow = bool("Свечение", true);
        final NumberSetting glowSize = num("Размер свечения", 0, 1, .05, .5);
        final NumberSetting glowStrength = num("Сила свечения", 0, 1, .05, .6);
        final BoolSetting extra = bool("Добавить частицы", false);
        { group("Силуэт и волна"); }
        final BoolSetting blockWave = bool("Волна подсветки блоков", false);
        final ColorSetting blockWaveColor = color("Цвет волны блоков", ColorSetting.Mode.CUSTOM, 0xffff66cf);
        final NumberSetting blockRadius = num("Радиус волны блоков", 1, 8, .5, 5);
        final NumberSetting blockStrength = num("Яркость волны блоков", .1, 1, .05, .45);
        final NumberSetting ghostRise = num("Подъём силуэта", 0, 2, .05, .35);
        final NumberSetting ghostAlpha = num("Плотность силуэта", .1, 1, .05, .7);
        { group("Частицы"); }
        final NumberSetting pCount = num("Количество", 4, 80, 1, 22);
        final NumberSetting pSize = num("Размер частиц", .2, 3, .05, 1);
        final NumberSetting pLife = num("Время жизни", .2, 3, .1, 1).suffix("с");
        final NumberSetting pForce = num("Сила разлёта", .2, 4, .1, 1);
        final ModeSetting pKind = mode("Форма", "Звёзды", "Точки", "Звёзды", "Искры");
        { group("Отображение"); }
        final BoolSetting firstPersonShow = bool("Видно от первого лица", true);
        final BoolSetting landing = bool("Круг при приземлении", false);
        public final TextSetting painting = text("custom-circle-data", "");

        record Fx(Entity e, double x, double y, double z, float yaw, long time, float scale, List<double[]> blocks) {}
        final ArrayList<Fx> fx = new ArrayList<>();
        final Particles particles = new Particles();
        boolean selfGround = true;
        private boolean loadedPainting;

        public JumpCircles() {
            super("Jump Circles", "Круги и шестиугольники при прыжке", Category.VISUALS, "circle-dot");
            for (Setting<?> s : List.of(pCount, pSize, pLife, pForce, pKind)) s.visibleIf(() -> style.is("Круг + частицы") || extra.on());
            fill.visibleIf(() -> !style.is("Свой рисунок"));
            editor.visibleIf(() -> style.is("Свой рисунок"));
            ghostRise.visibleIf(() -> style.is("Силуэт")); ghostAlpha.visibleIf(() -> style.is("Силуэт"));
            blockWaveColor.visibleIf(blockWave::on); blockRadius.visibleIf(blockWave::on); blockStrength.visibleIf(blockWave::on);
            painting.visibleIf(() -> false);
            glowSize.visibleIf(glow::on); glowStrength.visibleIf(glow::on);
        }


        public void savePainting() { painting.set(CustomCircle.serialize()); dev.montana.core.ConfigManager.saveState(); }
        void loadPainting() { if (loadedPainting) return; loadedPainting = true; if (!painting.get().isBlank()) CustomCircle.deserialize(painting.get()); else CustomCircle.ensureDefault(); }

        public void onDisable() { fx.clear(); particles.clear(); }

        void spawn(Entity e, float scale) {
            var mc = MinecraftClient.getInstance();
            double x = e.getX(), y = groundY(mc, e), z = e.getZ();
            List<double[]> blocks = blockWave.on() ? surfaceBlocks(mc, x, y, z, blockRadius.d() * scale) : List.of();
            fx.add(new Fx(e, x, y, z, e instanceof LivingEntity l ? l.bodyYaw : e.getYaw(), System.currentTimeMillis(), scale, blocks));
            while (fx.size() > 40) fx.remove(0);
            if (style.is("Круг + частицы") || extra.on()) {
                int n = (int) (pCount.i() * scale * Optimization.fxScale());
                int kind = pKind.is("Звёзды") ? 1 : pKind.is("Искры") ? 2 : 0;
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / Math.max(1, n) + RND.nextDouble() * .3, sp = (1.2 + RND.nextDouble() * 1.4) * pForce.d() * radius.d() * scale;
                    var p = particles.add(x + Math.cos(a) * .25, y + .05, z + Math.sin(a) * .25, Math.cos(a) * sp, (.6 + RND.nextDouble() * 1.4) * pForce.d(), Math.sin(a) * sp,
                            pLife.f() * (.7f + RND.nextFloat() * .6f), .07f * pSize.f(), kind);
                    p.gravity = 2.2f; p.drag = 2.4f; p.offset = (float) i / Math.max(1, n);
                }
            }
        }

        // Snapshot nearby exposed collision surfaces once per jump, never every frame.
        static List<double[]> surfaceBlocks(MinecraftClient mc, double x, double y, double z, double radius) {
            if (mc.world == null) return List.of();
            ArrayList<double[]> result = new ArrayList<>();
            int minX=(int)Math.floor(x-radius), maxX=(int)Math.floor(x+radius);
            int minZ=(int)Math.floor(z-radius), maxZ=(int)Math.floor(z+radius), base=(int)Math.floor(y-.03);
            for (int bx=minX; bx<=maxX; bx++) for (int bz=minZ; bz<=maxZ; bz++) {
                double d=Math.hypot(bx+.5-x,bz+.5-z);
                if(d>radius+.7 || !mc.world.isChunkLoaded(bx>>4,bz>>4)) continue;
                for(int by=base+2; by>=base-3; by--) {
                    BlockPos pos=new BlockPos(bx,by,bz);
                    var shape=mc.world.getBlockState(pos).getCollisionShape(mc.world,pos);
                    if(shape.isEmpty()) continue;
                    double top=by+shape.getMax(Direction.Axis.Y);
                    if(Math.abs(top-y)>2.1) continue;
                    if(!mc.world.getBlockState(pos.up()).getCollisionShape(mc.world,pos.up()).isEmpty()) continue;
                    result.add(new double[]{bx, top+.018, bz, d});
                    break;
                }
            }
            return result;
        }

        void renderBlockWave(Fx f, float t) {
            if (!blockWave.on() || f.blocks.isEmpty()) return;
            double max=blockRadius.d()*f.scale, front=t*(max+1.25), width=1.05;
            for(double[] b : f.blocks) {
                double diff=Math.abs(b[3]-front);
                if(diff>=width || b[3]>max+.7) continue;
                float k=(float)(1-diff/width); k=k*k*(3-2*k);
                float strength=k*blockStrength.f()*opacity.f()*(float)Math.min(1,(1-t)*5);
                if(strength<.01f) continue;
                float distance=(float)(b[3]/Math.max(1,max));
                int c=Colors.mulAlpha(blockWaveColor.get(distance),strength);
                double x=b[0], y=b[1], z=b[2];
                // A soft square bloom plus a crisp procedural border matches the
                // reference wave while keeping every surface depth-tested.
                W3D.tile(x,y,z,x+1,z+1,Colors.mulAlpha(c,.20f));
                float edge=.006f+.006f*k;
                W3D.line(x,y+.002,z,x+1,y+.002,z,edge,Colors.mulAlpha(c,.55f),c);
                W3D.line(x+1,y+.002,z,x+1,y+.002,z+1,edge,c,Colors.mulAlpha(c,.72f));
                W3D.line(x+1,y+.002,z+1,x,y+.002,z+1,edge,Colors.mulAlpha(c,.72f),c);
                W3D.line(x,y+.002,z+1,x,y+.002,z,edge,c,Colors.mulAlpha(c,.55f));
            }
        }

        static double groundY(MinecraftClient mc, Entity e) {
            BlockPos b = BlockPos.ofFloored(e.getX(), e.getY() - 0.05, e.getZ());
            for (int i = 0; i < 3 && mc.world != null; i++, b = b.down()) {
                var st = mc.world.getBlockState(b);
                var shape = st.getCollisionShape(mc.world, b);
                if (!shape.isEmpty()) return b.getY() + shape.getMax(Direction.Axis.Y) + 0.015;
            }
            return e.getY() + 0.015;
        }


        public void onJump() {
            var p = MinecraftClient.getInstance().player;
            if (p != null) spawn(p, 1);
        }

        public void onTick() {
            var mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.world == null) return;
            boolean g = mc.player.isOnGround();
            if (landing.on() && g && !selfGround && mc.player.fallDistance > 0.6f) spawn(mc.player, .7f);
            selfGround = g;
        }

        /** Shared animation curve: [scale, alpha, extraRotation]. Also used by the editor preview. */
        public float[] curve(float t, double time) {
            float sp = speed.f(), e = Anim.easeOutCubic(Math.min(1, t * Math.max(.4f, sp)));
            float fadeIn = Math.min(1, t / .06f), out = (float) Math.pow(1 - t, 1.25);
            float sc, al = fadeIn * out, rot = 0;
            switch (anim.get()) {
                case "Пульс" -> { sc = (.75f + .25f * e) * (1 + .1f * (float) Math.sin(t * Math.PI * 6 * sp) * (1 - t)); }
                case "Затухание" -> { sc = 1; al = fadeIn * (1 - t); }
                case "Вращение" -> { sc = .55f + .45f * e; rot = (float) (t * Math.PI * 2 * sp); }
                default -> sc = .12f + .88f * e;
            }
            return new float[]{sc, Math.max(0, al), rot};
        }

        public void onRender3D(float td) {
            var mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            if (style.is("Свой рисунок")) loadPainting();
            long now = System.currentTimeMillis();
            double dur = duration.d() * 1000;
            fx.removeIf(f -> now - f.time > dur);
            boolean hideOwn = !firstPersonShow.on() && firstPerson();
            float th = thickness.f(), op = opacity.f();
            for (Fx f : fx) {
                if (hideOwn && f.e == mc.player) continue;
                float t = (float) ((now - f.time) / dur), e = Anim.easeOutCubic(t);
                float[] cv = curve(t, Montana.time());
                float a = op * cv[1];
                double R = radius.d() * f.scale, r = R * cv[0], rot = Math.toRadians(spin.d()) * (now - f.time) / 1000.0 + cv[2] + f.yaw * Math.PI / 180;
                renderBlockWave(f, t);
                switch (style.get()) {
                    case "Неоновое кольцо" -> {
                        // Soft layered bloom + hot white core, all depth-tested on the ground plane.
                        double y0 = f.y + .004;
                        gradientRing(f.x, y0, f.z, r, .14f * th, rot, color, a * .10f * (glow.on() ? 1 + glowStrength.f() : 1));
                        gradientRing(f.x, y0, f.z, r, .06f * th, rot, color, a * .32f);
                        gradientRing(f.x, y0, f.z, r, .018f * th, rot, color, a);
                        W3D.ringH(f.x, y0 + .001, f.z, r, .006f * th, Optimization.lowQuality() ? 32 : 64, rot, Colors.mulAlpha(0xffffffff, a * .55f));
                        if (fill.on()) W3D.disc(f.x, f.y + .001, f.z, r * .98, Colors.mulAlpha(color.get(), a * .08f));
                    }
                    case "Двойной круг" -> {
                        ring(f.x, f.y, f.z, r, th, rot, a);
                        float t2 = Math.max(0, t - .18f) / .82f;
                        if (t2 > 0) ring(f.x, f.y + .005, f.z, R * (.1 + .9 * Anim.easeOutCubic(t2)) * .72, th * .8f, -rot, a * (1 - t2));
                        if (fill.on()) W3D.disc(f.x, f.y, f.z, r * 1.05, Colors.mulAlpha(color.get(), a * .18f));
                    }
                    case "Шестиугольник" -> {
                        int c = Colors.mulAlpha(color.get(), a);
                        W3D.hexGround(f.x, f.y + .004, f.z, r, (float) rot, c);
                        if (glow.on()) W3D.hexGround(f.x, f.y + .003, f.z, r * (1.02 + .06 * glowSize.f()), (float) rot, Colors.mulAlpha(c, .35f * glowStrength.f()));
                        W3D.hexGround(f.x, f.y + .005, f.z, r * .985, (float) rot, Colors.mulAlpha(Colors.lerp(c, 0xffffffff, .6f), a * .5f));
                        if (fill.on()) W3D.disc(f.x, f.y, f.z, r * .9, Colors.mulAlpha(color.get(.5f), a * .12f));
                    }
                    case "Силуэт" -> {
                        ghost(f, td, e, a);
                        ring(f.x, f.y, f.z, r, th, rot, a);
                        if (fill.on()) W3D.disc(f.x, f.y, f.z, r * 1.05, Colors.mulAlpha(color.get(), a * .15f));
                    }
                    case "Свой рисунок" -> CustomCircle.renderGround(f.x, f.y + .006, f.z, r, rot, a, glow.on(), glowSize.f(), glowStrength.f());
                    default -> {
                        ring(f.x, f.y, f.z, r, th, rot, a);
                        if (fill.on()) W3D.disc(f.x, f.y, f.z, r * 1.05, Colors.mulAlpha(color.get(), a * .18f));
                    }
                }
            }
            particles.render(color, op);
        }



        void ghost(Fx f, float td, float e, float a) {
            if (f.e == null) return;
            Ghost.render(f.e, f.x, f.y + e * ghostRise.d(), f.z, 0, 1 + e * .05f, Colors.withAlphaF(color.get(), a * ghostAlpha.f()), td, 1.6f, false);
        }

        void ring(double x, double y, double z, double r, float th, double rot, float a) {
            gradientRing(x, y, z, r, .03f * th, rot, color, a);
            if (glow.on()) gradientRing(x, y, z, r, (.05f + .12f * glowSize.f()) * th, rot, color, a * .45f * glowStrength.f());
        }
    }

    // ==================================================================== Hit Effects
    public static final class HitEffects extends Module {
        final ModeSetting style = mode("Стиль", "Искры", "Искры", "Звёзды", "Сердца", "Кольца", "Частицы", "Свечение", "Евро", "Доллары");
        final ColorSetting color = color("Цвет");
        final NumberSetting count = num("Количество", 3, 60, 1, 16);
        final NumberSetting size = num("Размер", .2, 3, .05, 1);
        final NumberSetting duration = num("Длительность", .2, 3, .1, .8).suffix("с");
        final NumberSetting force = num("Сила разлёта", .2, 4, .1, 1);
        final NumberSetting opacity = num("Прозрачность", .1, 1, .05, .95);
        final BoolSetting gravity = bool("Гравитация", true), collisions=bool("Столкновения с блоками",true);
        final NumberSetting gravityForce=num("Сила гравитации",0,20,.25,9.8),bounce=num("Отскок от пола",0,.8,.05,.15),rest=num("На полу (секунды)",.2,5,.1,1.5),friction=num("Трение",0,20,.5,8);
        final BoolSetting onlyCrit = bool("Только криты", false);
        final BoolSetting flash = bool("Вспышка в точке удара", true);

        record Fx(double x, double y, double z, long time, double ax, double ay, double az) {}
        final ArrayList<Fx> fx = new ArrayList<>();
        final Particles particles = new Particles();

        public HitEffects() {
            super("Hit Effects", "Искры, звёзды, волны и пузыри при ударе", Category.VISUALS, "zap");
            particles.max=192;
            gravity.visibleIf(() -> !style.is("Кольца"));
        }

        public void onDisable() { fx.clear(); particles.clear(); }

        public void onAttack(Entity e) {
            var mc = MinecraftClient.getInstance();
            var p = mc.player;
            if (p == null || !(e instanceof LivingEntity)) return;
            boolean crit = p.fallDistance > 0 && !p.isOnGround() && !p.isClimbing() && !p.isTouchingWater() && !p.hasVehicle();
            if (onlyCrit.on() && !crit) return;
            // point on the entity's surface facing the player
            double cx = e.getX(), cy = e.getY() + e.getHeight() * .55, cz = e.getZ();
            double dx = p.getX() - cx, dz = p.getZ() - cz, l = Math.max(1e-4, Math.hypot(dx, dz));
            double x = cx + dx / l * e.getWidth() * .5, z = cz + dz / l * e.getWidth() * .5;
            fx.add(new Fx(x, cy, z, System.currentTimeMillis(), RND.nextDouble(), RND.nextDouble(), RND.nextDouble()));
            while (fx.size() > 30) fx.remove(0);
            int n = count.i() * (crit ? 2 : 1) / (crit && count.i() > 30 ? 2 : 1);
            float g = gravity.on() ? gravityForce.f() : 0f;
            int firstParticle=Math.min(particles.list.size(),Math.max(0,particles.max-Math.min(n,80)));
            switch (style.get()) {
                case "Искры" -> {
                    for (int i = 0; i < n; i++) {
                        double u = RND.nextDouble() * 2 - 1, th = RND.nextDouble() * Math.PI * 2, s = Math.sqrt(1 - u * u), sp = (3 + RND.nextDouble() * 4) * force.d();
                        // bias away from the attacker
                        double vx = Math.cos(th) * s * sp - dx / l * sp * .5, vz = Math.sin(th) * s * sp - dz / l * sp * .5;
                        var q = particles.add(x, cy, z, vx, (u * .7 + .5) * sp, vz, duration.f() * (.5f + RND.nextFloat() * .6f), .06f * size.f(), 2);
                        q.gravity = g; q.drag = 2.2f;
                    }
                }
                case "Евро", "Доллары" -> {
                    for(int i=0;i<Math.min(n,48);i++){
                        double angle=RND.nextDouble()*Math.PI*2,spread=(.55+RND.nextDouble()*.9)*force.d();
                        var q=particles.add(x,cy,z,Math.cos(angle)*spread,1.3+RND.nextDouble()*1.5,Math.sin(angle)*spread,6+rest.f(),.10f*size.f(),style.is("Евро")?5:6);
                        q.drag=.7f;q.gravity=g;
                    }
                }
                case "Звёзды" -> {
                    particles.burst(x, cy, z, n, 2.2 * force.d(), duration.f(), .09f * size.f(), 1, g * .25f);
                }
                case "Частицы", "Свечение" -> {
                    for (int i = 0; i < n; i++) {
                        double u = RND.nextDouble() * 2 - 1, angle = RND.nextDouble() * Math.PI * 2;
                        double radial = Math.sqrt(1 - u * u), sp = (.9 + RND.nextDouble() * 1.7) * force.d();
                        var q = particles.add(x, cy, z, Math.cos(angle) * radial * sp, u * sp + .35, Math.sin(angle) * radial * sp,
                                duration.f() * (.8f + RND.nextFloat() * .5f), (.11f + RND.nextFloat() * .09f) * size.f(), 0);
                        q.gravity = gravity.on() ? 1.8f : 0f; q.drag = 1.4f;
                    }
                }
                case "Сердца" -> {
                    for (int i = 0; i < n; i++) {
                        var q = particles.add(x + (RND.nextDouble() - .5) * .4, cy + RND.nextDouble() * .3, z + (RND.nextDouble() - .5) * .4,
                                (RND.nextDouble() - .5) * force.d(), (1 + RND.nextDouble()) * force.d(), (RND.nextDouble() - .5) * force.d(), duration.f() * 1.3f, .1f * size.f(), 4);
                        q.gravity = g * .1f; q.drag = 1.8f;
                    }
                }
                default -> {}
            }
            for(int i=firstParticle;i<particles.list.size();i++){
                var q=particles.list.get(i);q.collision=collisions.on();q.bounce=bounce.f();q.restLife=rest.f();q.groundFriction=friction.f();q.gravity=gravity.on()?gravityForce.f():0;
                if(collisions.on())q.life=Math.max(q.life,duration.f()+rest.f()+1);
            }
        }

        public void onRender3D(float td) {
            long now = System.currentTimeMillis();
            double dur = duration.d() * 1000;
            fx.removeIf(f -> now - f.time > dur);
            float op = opacity.f();
            for (Fx f : fx) {
                float t = (float) ((now - f.time) / dur), e = Anim.easeOutCubic(t), a = op * (1 - t);
                int c = Colors.mulAlpha(color.get(), a);
                double s = size.d();
                if (flash.on() && t < .35f) W3D.sprite(f.x, f.y, f.z, (float) (.35 * s * (1 - t / .35f)), Colors.mulAlpha(c, .8f));
                switch (style.get()) {
                    case "Свечение" -> {
                        float fade=(float)Math.sin(Math.PI*Math.min(1,t));
                        float radius=(float)(s*(.20+.22*e));
                        W3D.sprite(f.x,f.y,f.z,radius*2.8f,Colors.mulAlpha(c,.24f*fade));
                        W3D.sprite(f.x,f.y,f.z,radius*1.4f,Colors.mulAlpha(c,.48f*fade));
                        W3D.sprite(f.x,f.y,f.z,radius*.65f,Colors.mulAlpha(Colors.lerp(c,0xffffffff,.50f),.75f*fade));
                    }
                    case "Кольца" -> {
                        int n = Math.max(2, Math.min(6, count.i() / 5));
                        for (int i = 0; i < n; i++) {
                            double ang = (f.ax + i / (double) n) * Math.PI, tilt = (f.ay - .5) * 1.2 + i * .7;
                            float ax = (float) Math.cos(ang), az = (float) Math.sin(ang);
                            float bx = (float) (-Math.sin(ang) * Math.cos(tilt)), by = (float) Math.sin(tilt), bz = (float) (Math.cos(ang) * Math.cos(tilt));
                            W3D.ringPlane(f.x, f.y, f.z, (.15 + e * .6) * s, .03f * (float) s, 56, 0, Colors.mulAlpha(color.get((float) i / n), a), ax, 0, az, bx, by, bz);
                        }
                    }
                    default -> {}
                }
            }
            particles.render(color, op);
        }
    }

    // ==================================================================== Kill Effect
    public static final class KillEffect extends Module {
        final ModeSetting style = mode("Стиль", "Призрак", "Призрак", "Молния", "Столб света");
        final ColorSetting color = color("Цвет");
        final NumberSetting duration = num("Длительность", .5, 5, .1, 2.2).suffix("с");
        final NumberSetting rise = num("Высота подъёма", 0, 4, .1, 1.6);
        final NumberSetting size = num("Размер", .4, 2.5, .05, 1);
        final NumberSetting opacity = num("Прозрачность", .1, 1, .05, .8);
        final BoolSetting scan = bool("Голограмма (сканлайны)", false);
        final BoolSetting parts = bool("Частицы", true);
        final BoolSetting onlyOurs = bool("Только мои убийства", true);

        record Fx(Entity e, double x, double y, double z, float h, float w, float yaw, long time, double[][] bolt) {}
        final ArrayList<Fx> fx = new ArrayList<>();
        final Particles particles = new Particles();

        public KillEffect() {
            super("Kill Effect", "Поднимающийся призрак, душа, взрыв, молния", Category.VISUALS, "ghost");
            rise.visibleIf(() -> style.is("Призрак"));
            scan.visibleIf(() -> style.is("Призрак"));
        }

        public void onDisable() { fx.clear(); particles.clear(); }

        public void onDeath(LivingEntity e, boolean ours) {
            if (onlyOurs.on() && !ours) return;
            var mc = MinecraftClient.getInstance();
            if (mc.player == null || e == mc.player || e.isInvisibleTo(mc.player) || !mc.player.canSee(e) || e.squaredDistanceTo(mc.player) > 96 * 96) return;
            double x = e.getX(), y = e.getY(), z = e.getZ();
            float h = e.getHeight(), w = e.getWidth();
            fx.add(new Fx(e, x, y, z, h, w, e.bodyYaw, System.currentTimeMillis(), style.is("Молния") ? bolt(x, y + h * .5, z) : null));
            while (fx.size() > 12) fx.remove(0);
            if (!parts.on()) return;
            double cy = y + h * .5;
            switch (style.get()) {
                case "Молния" -> particles.burst(x, y + .1, z, 30, 4 * size.d(), .8f, .06f * size.f(), 2, 6f);
                default -> {
                    for (int i = 0; i < 24; i++) {
                        double a = RND.nextDouble() * Math.PI * 2, r = RND.nextDouble() * w * .7;
                        var p = particles.add(x + Math.cos(a) * r, y + RND.nextDouble() * h, z + Math.sin(a) * r, Math.cos(a) * .2, (.6 + RND.nextDouble()) * rise.d() * .8 + .2, Math.sin(a) * .2,
                                duration.f() * (.5f + RND.nextFloat() * .5f), .06f * size.f(), 0);
                        p.drag = .6f;
                    }
                }
            }
        }

        static double[][] bolt(double x, double y, double z) {
            int n = 14;
            double[][] pts = new double[n][3];
            double top = y + 14, ox = (RND.nextDouble() - .5) * 2, oz = (RND.nextDouble() - .5) * 2;
            for (int i = 0; i < n; i++) {
                double f = (double) i / (n - 1);
                double j = i == 0 || i == n - 1 ? 0 : .55;
                pts[i][0] = x + ox * (1 - f) + (RND.nextDouble() - .5) * j;
                pts[i][1] = top + (y - top) * f;
                pts[i][2] = z + oz * (1 - f) + (RND.nextDouble() - .5) * j;
            }
            return pts;
        }

        public void onRender3D(float td) {
            long now = System.currentTimeMillis();
            double dur = duration.d() * 1000;
            fx.removeIf(f -> now - f.time > dur);
            float op = opacity.f();
            double s = size.d();
            for (Fx f : fx) {
                float t = (float) ((now - f.time) / dur), e = Anim.easeOutCubic(t);
                float a = op * Math.min(1, t / .08f) * (1 - t * t);
                int c = Colors.mulAlpha(color.get(), a);
                switch (style.get()) {
                    case "Призрак" -> {
                        boolean soul = false;
                        float sc = (float) s * (soul ? .7f : 1f) * (1 + e * .08f);
                        double gy = f.y + rise.d() * e;
                        if (f.e != null) Ghost.render(f.e, f.x, gy, f.z, 0, sc, Colors.withAlphaF(color.get(), a * .75f), td, 2.4f, scan.on());
                        if (soul) {
                            for (int i = 0; i < 3; i++) {
                                double an = Montana.time() * 3 + i * Math.PI * 2 / 3;
                                for (int j = 0; j < 14; j++) {
                                    double aa = an - j * .14, rr = f.w * .9 * s;
                                    float k = 1 - j / 14f;
                                    W3D.sprite(f.x + Math.cos(aa) * rr, gy + f.h * sc * (.2 + .6 * ((i / 3.0 + j * .02) % 1)), f.z + Math.sin(aa) * rr, .07f * (float) s * k, Colors.mulAlpha(color.get(i / 3f), a * k));
                                }
                            }
                        }
                        gradientRing(f.x, f.y + .02, f.z, (f.w * .7 + .3 + e * .7) * s, .03f, 0, color, a * (1 - e));
                    }
                    case "Молния" -> {
                        if (f.bolt != null && t < .55f) {
                            float fl = (float) (.55 + .45 * Math.sin(now * .09));
                            double[][] b = f.bolt;
                            for (int i = 0; i < b.length - 1; i++) {
                                W3D.line(b[i][0], b[i][1], b[i][2], b[i + 1][0], b[i + 1][1], b[i + 1][2], .05f * (float) s, Colors.mulAlpha(0xffffffff, a * fl), Colors.mulAlpha(0xffffffff, a * fl));
                                W3D.line(b[i][0], b[i][1], b[i][2], b[i + 1][0], b[i + 1][1], b[i + 1][2], .2f * (float) s, Colors.mulAlpha(c, .6f * fl), Colors.mulAlpha(c, .6f * fl));
                            }
                        }
                        if (t < .3f) W3D.sprite(f.x, f.y + f.h * .5, f.z, (float) (2.4 * s * (1 - t / .3f)), Colors.mulAlpha(c, .45f));
                        gradientRing(f.x, f.y + .03, f.z, (.3 + e * 1.8) * s, .05f, 0, color, a * (1 - e));
                        W3D.disc(f.x, f.y + .02, f.z, 1.2 * s * (1 - e * .5), Colors.mulAlpha(c, .3f * (1 - t)));
                    }
                    case "Столб света" -> {
                        double r = (f.w * .6 + .15) * s * (1 - e * .4);
                        W3D.glowWall(f.x, f.y, f.z, r, 7 * (0.3 + .7 * e), 48, Colors.mulAlpha(c, .65f), Colors.withAlpha(c, 0));
                        W3D.glowWall(f.x, f.y, f.z, r * .45, 9 * e, 32, Colors.mulAlpha(0xffffffff, a * .35f), 0);
                        for (int i = 0; i < 3; i++) {
                            float ph = (float) ((t * 1.6 + i / 3.0) % 1);
                            gradientRing(f.x, f.y + ph * 4, f.z, r * (1.4 - ph * .6), .03f, 0, color, a * (1 - ph));
                        }
                        W3D.disc(f.x, f.y + .02, f.z, r * 3, Colors.mulAlpha(c, .25f));
                    }
                    default -> {}
                }
            }
            particles.render(color, op);
        }
    }

    // ==================================================================== Totem Particles
    public static final class TotemParticles extends Module {
        final ModeSetting style = mode("Стиль", "Вихрь", "Вихрь", "Взрыв", "Звёзды");
        final ColorSetting color = color("Цвет", ColorSetting.Mode.GRADIENT, 0xfffacc15);
        final NumberSetting count = num("Количество", 10, 150, 1, 60);
        final NumberSetting size = num("Размер", .2, 3, .05, 1);
        final NumberSetting duration = num("Длительность", .5, 4, .1, 1.8).suffix("с");
        final NumberSetting opacity = num("Прозрачность", .1, 1, .05, .9);

        record Fx(Entity e, long time, float seed) {}
        final ArrayList<Fx> fx = new ArrayList<>();
        final Particles particles = new Particles();

        public TotemParticles() {
            super("Totem Particles", "Свои частицы тотема вместо ванильных", Category.VISUALS, "sparkles");
            color.rgb2 = 0x22c55e;
        }

        public void onDisable() { fx.clear(); particles.clear(); }

        public void onTotemPop(Entity e) {
            var mc=MinecraftClient.getInstance();if(mc.player==null||(e!=mc.player&&(e.isInvisibleTo(mc.player)||!mc.player.canSee(e))))return;
            fx.add(new Fx(e, System.currentTimeMillis(), RND.nextFloat()));
            while (fx.size() > 10) fx.remove(0);
            double x = e.getX(), y = e.getY() + e.getHeight() * .55, z = e.getZ();
            if (style.is("Взрыв")) particles.burst(x, y, z, count.i(), 5 * size.d(), duration.f(), .07f * size.f(), 2, 4f);
            if (style.is("Звёзды")) particles.burst(x, y, z, count.i() / 2, 2.4 * size.d(), duration.f(), .1f * size.f(), 1, .6f);
        }

        public void onRender3D(float td) {
            long now = System.currentTimeMillis();
            double dur = duration.d() * 1000;
            var player=MinecraftClient.getInstance().player;
            fx.removeIf(f -> now - f.time > dur || f.e == null || player==null || (f.e!=player&&(f.e.isInvisibleTo(player)||!player.canSee(f.e))));
            float op = opacity.f();
            for (Fx f : fx) {
                float t = (float) ((now - f.time) / dur), e = Anim.easeOutCubic(t);
                var pos = f.e.getLerpedPos(td);
                double h = f.e.getHeight();
                if (style.is("Вихрь")) {
                    int n = count.i();
                    for (int i = 0; i < n; i++) {
                        float o = (float) i / n;
                        double ang = o * Math.PI * 14 + e * 6 + f.seed * 6;
                        double rr = (.35 + .5 * e) * size.d() * (.7 + .3 * Math.sin(i * 1.7));
                        double yy = pos.y + h * (o * 1.2) * (.3 + .7 * e);
                        float k = Math.max(0, 1 - Math.abs(o - e) * 1.4f);
                        W3D.sprite(pos.x + Math.cos(ang) * rr, yy, pos.z + Math.sin(ang) * rr, .06f * size.f() * (.5f + k), Colors.mulAlpha(color.get(o), op * (1 - t) * (.35f + .65f * k)));
                    }
                }
                gradientRing(pos.x, pos.y + .03, pos.z, (.3 + e * 1.4) * size.d(), .04f, 0, color, op * (1 - e));
            }
            particles.render(color, op);
        }
    }

    // ==================================================================== Trails
    public static final class Trails extends Module {
        final ModeSetting style = mode("Стиль", "Лента", "Лента", "Линия", "Частицы");
        final ColorSetting color = color("Цвет");
        final NumberSetting length = num("Длина", .2, 3, .1, 1).suffix("с");
        final NumberSetting height = num("Высота ленты", .1, 1.9, .05, .9);
        final NumberSetting width = num("Толщина", .2, 3, .05, 1);
        final NumberSetting opacity = num("Прозрачность", .1, 1, .05, .7);
        final BoolSetting hideFirst = bool("Скрыть от первого лица", true);
        final TextSetting text=text("Текст на ленте", "MONTANA");
        final BoolSetting textOn=bool("Текст на следе",false);
        final NumberSetting spacing=num("Расстояние между словами",1,2,.05,1);

        record Pt(double x, double y, double z, long time,double distance) {}
        private final double[] ribbonX=new double[400],ribbonY=new double[400],ribbonZ=new double[400],ribbonDistance=new double[400];
        private final int[] ribbonColors=new int[400];
        final Map<Integer, ArrayDeque<Pt>> trails = new HashMap<>();

        public Trails() {
            super("Trails", "Светящийся след за игроком", Category.VISUALS, "route");
            height.visibleIf(() -> style.is("Лента"));
            textOn.visibleIf(()->style.is("Лента"));text.visibleIf(()->style.is("Лента")&&textOn.on());spacing.visibleIf(()->style.is("Лента")&&textOn.on());
            textOn.desc("Буквы нанесены на ленту и изгибаются вместе с ней. Не отдельные подписи.");
            spacing.desc("1 — плотное заполнение; 2 — больше места между повторениями слова.");
            button("Лента с надписью",()->{style.set("Лента");textOn.set(true);});
        }

        public void onDisable() { trails.clear(); }

        void sample(Entity e, float td, long now) {
            var q = trails.computeIfAbsent(e.getId(), k -> new ArrayDeque<>());
            var p = e.getLerpedPos(td);
            Pt last = q.peekLast();
            double distance=last==null?0:Math.sqrt((p.x-last.x)*(p.x-last.x)+(p.y-last.y)*(p.y-last.y)+(p.z-last.z)*(p.z-last.z));
            if(distance>8){q.clear();last=null;distance=0;} // Do not draw giant ribbons across teleports.
            if(last==null||distance>.05)q.addLast(new Pt(p.x,p.y,p.z,now,last==null?0:last.distance+distance));
            while (!q.isEmpty() && now - q.peekFirst().time > length.d() * 1000) q.removeFirst();
            while (q.size() > 400) q.removeFirst();
        }

        public void onRender3D(float td) {
            var mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.world == null) return;
            long now = System.currentTimeMillis();
            List<Entity> list = new ArrayList<>();
            list.add(mc.player);
            Set<Integer> ids = new HashSet<>();
            for (Entity e : list) { sample(e, td, now); ids.add(e.getId()); }
            trails.keySet().retainAll(ids);
            double dur = length.d() * 1000;
            for (var en : trails.entrySet()) {
                if (en.getKey() == mc.player.getId() && hideFirst.on() && firstPerson()) continue;
                var pts = new ArrayList<>(en.getValue());
                int n = pts.size();
                if (n < 2) continue;
                switch (style.get()) {
                    case "Лента" -> {
                        double h = height.d();
                        for (int i = 0; i < n - 1; i++) {
                            Pt a = pts.get(i), b = pts.get(i + 1);
                            float fa = 1 - (float) ((now - a.time) / dur), fb = 1 - (float) ((now - b.time) / dur);
                            int ca = Colors.mulAlpha(color.get(1 - fa), opacity.f() * Math.max(0, fa)), cb = Colors.mulAlpha(color.get(1 - fb), opacity.f() * Math.max(0, fb));
                            W3D.quad(a.x, a.y, a.z, a.x, a.y + h, a.z, b.x, b.y + h, b.z, b.x, b.y, b.z, Colors.mulAlpha(ca, .15f), Colors.mulAlpha(ca, .75f), Colors.mulAlpha(cb, .75f), Colors.mulAlpha(cb, .15f));
                            W3D.line(a.x, a.y + h, a.z, b.x, b.y + h, b.z, .02f * width.f(), ca, cb);
                        }
                    }
                    case "Линия" -> {
                        double[] xs = new double[n], ys = new double[n], zs = new double[n];
                        float[] ws = new float[n];
                        int[] cs = new int[n];
                        for (int i = 0; i < n; i++) {
                            Pt p = pts.get(i);
                            float f = Math.max(0, 1 - (float) ((now - p.time) / dur));
                            xs[i] = p.x; ys[i] = p.y + .12; zs[i] = p.z; ws[i] = .045f * width.f() * (.3f + .7f * f);
                            cs[i] = Colors.mulAlpha(color.get(1 - f), opacity.f() * f);
                        }
                        W3D.ribbon(xs, ys, zs, ws, cs, n);
                    }
                    default -> {
                        for (int i = 0; i < n; i += 2) {
                            Pt p = pts.get(i);
                            float f = Math.max(0, 1 - (float) ((now - p.time) / dur));
                            double wob = Math.sin(p.time * .01 + i) * .15 * (1 - f);
                            W3D.sprite(p.x + wob, p.y + .2 + (1 - f) * .5, p.z - wob, .07f * width.f() * (.4f + .6f * f), Colors.mulAlpha(color.get((i % 10) / 10f), opacity.f() * f));
                        }
                    }
                }
            }
        }
        public void renderLabels(){
            var mc=MinecraftClient.getInstance();if(!style.is("Лента")||!textOn.on()||text.get().isBlank()||mc.player==null||hideFirst.on()&&firstPerson())return;
            String label=text.get().replaceAll("[\\p{Cntrl}]","");if(label.length()>48)label=label.substring(0,48);
            var q=trails.get(mc.player.getId());if(q==null||q.size()<2)return;long now=System.currentTimeMillis();int n=0;
            for(Pt p:q){if(n==400)break;ribbonX[n]=p.x;ribbonY[n]=p.y;ribbonZ[n]=p.z;ribbonDistance[n]=p.distance;
                float fade=Math.max(0,1-(float)((now-p.time)/(length.d()*1000)));
                ribbonColors[n++]=Colors.mulAlpha(color.get(1-fade),opacity.f()*fade);
            }
            Font.SEMIBOLD.drawRibbon(label,ribbonX,ribbonY,ribbonZ,ribbonDistance,ribbonColors,n,height.f(),spacing.f());
        }
    }

    // ==================================================================== China Hat
    public static final class ChinaHat extends Module {
        final ColorSetting color = color("Цвет");
        final NumberSetting size = num("Размер", .4, 2, .05, 1);
        final NumberSetting height = num("Высота конуса", .1, 1, .05, .3);
        final NumberSetting opacity = num("Прозрачность", .1, 1, .05, .55);
        final NumberSetting spin = num("Скорость вращения", 0, 4, .1, 1);
        final BoolSetting outline = bool("Обводка края", true);
        final BoolSetting hideFirst = bool("Скрыть от первого лица", true);

        public ChinaHat() { super("China Hat", "Светящаяся шляпа-конус над головой", Category.VISUALS, "triangle"); }

        public void onRender3D(float td) {
            var mc = MinecraftClient.getInstance();
            var p = mc.player;
            if (p == null || (hideFirst.on() && firstPerson()) || p.isInvisible()) return;
            var pos = p.getLerpedPos(td);
            double y = pos.y + p.getHeight() + (p.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD).isEmpty() ? .02 : .1);
            double r = .62 * size.d(), h = height.d() * size.d(), rot = Montana.time() * spin.d();
            int segs = 96;
            float op = opacity.f();
            for (int i = 0; i < segs; i++) {
                double a0 = rot + i * Math.PI * 2 / segs, a1 = rot + (i + 1) * Math.PI * 2 / segs;
                int c0 = Colors.mulAlpha(color.get(tri((float) i / segs)), op), c1 = Colors.mulAlpha(color.get(tri((float) (i + 1) / segs)), op);
                W3D.tri(pos.x, y + h, pos.z, pos.x + Math.cos(a0) * r, y, pos.z + Math.sin(a0) * r, pos.x + Math.cos(a1) * r, y, pos.z + Math.sin(a1) * r,
                        Colors.mulAlpha(c0, .35f), c0, c1);
            }
            if (outline.on()) gradientRing(pos.x, y, pos.z, r, .012f, rot, color, Math.min(1, op * 1.6f));
        }
    }

    // ==================================================================== Nimb
    public static final class Nimb extends Module {
        final ModeSetting style = mode("Стиль", "Кольцо", "Кольцо", "Двойное", "Золотой", "Неоновая трубка", "Частицы");
        final ColorSetting color = color("Цвет");
        final NumberSetting size = num("Размер", .4, 2, .05, 1);
        final NumberSetting tube = num("Толщина", .3, 2.5, .05, 1);
        final NumberSetting height = num("Высота над головой", .1, 1, .05, .32);
        final NumberSetting tilt = num("Наклон", -30, 30, 1, 8).suffix("°");
        final NumberSetting opacity = num("Прозрачность", .1, 1, .05, 1);
        final NumberSetting speed = num("Скорость", 0, 4, .1, 1);
        final NumberSetting hover = num("Амплитуда плавания", 0, .15, .005, .025);
        final NumberSetting glowStrength = num("Сила свечения", 0, 1, .05, .55);
        final NumberSetting glowRadius = num("Радиус свечения", .04, .25, .01, .11);
        final BoolSetting glow = bool("Свечение", false);
        final BoolSetting hideFirst = bool("Скрыть от первого лица", true);

        public Nimb() { super("Nimb", "Объёмный 3D-нимб над головой", Category.VISUALS, "circle"); tube.visibleIf(() -> !style.is("Частицы")); glowStrength.visibleIf(glow::on);glowRadius.visibleIf(glow::on); }

        public void onRender3D(float td) {
            var mc = MinecraftClient.getInstance();
            var p = mc.player;
            if (p == null || (hideFirst.on() && firstPerson()) || p.isInvisible()) return;
            var pos = p.getLerpedPos(td);
            double t = Montana.time() * speed.d();
            double y = pos.y + p.getHeight() + height.d() + Math.sin(t * 2) * hover.d(), R = .27 * size.d();
            float op = opacity.f();
            float yawRad = (float) Math.toRadians(-net.minecraft.util.math.MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw));
            float tl = (float) Math.toRadians(tilt.d());
            // tilt follows where the body faces
            float tiltX = (float) (Math.cos(yawRad) * tl), tiltZ = (float) (Math.sin(yawRad) * tl);
            switch (style.get()) {
                case "Частицы" -> {
                    int n = 18;
                    for (int i = 0; i < n; i++) {
                        double a = t * 1.5 + i * Math.PI * 2 / n;
                        W3D.sprite(pos.x + Math.cos(a) * R, y + Math.sin(a * 3 + t) * .025, pos.z + Math.sin(a) * R, .05f * size.f(), Colors.mulAlpha(color.get((float) i / n), op));
                    }
                    if (glow.on()) gradientRing(pos.x, y, pos.z, R, .05f, t, color, op * glowStrength.f() * .2f);
                }
                case "Неоновая трубка" -> {
                    torus(pos.x, y, pos.z, R, .016 * tube.d() * size.d(), t, tiltX, tiltZ, op, true);
                }
                case "Двойное" -> {
                    torus(pos.x, y, pos.z, R, .028 * tube.d() * size.d(), t, tiltX, tiltZ, op, false);
                    torus(pos.x, y + .07 * size.d(), pos.z, R * .72, .02 * tube.d() * size.d(), -t, tiltX, tiltZ, op, false);
                }
                default -> torus(pos.x, y, pos.z, R, .03 * tube.d() * size.d(), t, tiltX, tiltZ, op, false);
            }
        }

        void torus(double x, double y, double z, double R, double r, double rot, float tx, float tz, float op, boolean neon) {
            boolean gold = style.is("Золотой");
            W3D.solid = op >= .99f;
            W3D.torus(x, y, z, R, r, 96, 16, rot * .4, tx, tz, i -> gold ? Colors.lerp(0xffb8860b, 0xffffe08a, tri(i / 96f)) : neon ? Colors.lerp(color.get(tri(i / 96f)), 0xffffffff, .45f) : color.get(tri(i / 96f)), op);
            W3D.solid = false;
            if (glow.on()) {
                int c = gold ? 0xffffd36b : color.get();
                // Soft sprites follow the same tilted 3D ring instead of a detached flat disc.
                int oldBlend=W3D.blend;W3D.blend=W3D.ADD;
                try {for(int i=0;i<48;i++){
                    double a=Math.PI*2*i/48+rot*.4,px=R*Math.cos(a),pz=R*Math.sin(a);
                    double py=-pz*Math.sin(tx),zz=pz*Math.cos(tx);
                    double xx=px*Math.cos(tz)-py*Math.sin(tz),yy=px*Math.sin(tz)+py*Math.cos(tz);
                    W3D.sprite(x+xx,y+yy,z+zz,(float)glowRadius.d()*size.f(),Colors.mulAlpha(c,op*glowStrength.f()*.16f));
                }}finally{W3D.blend=oldBlend;}
            }
        }
    }

    // ==================================================================== Crosshair
    public static final class Crosshair extends Module {
        final ModeSetting style = mode("Стиль", "Крест", "Крест", "Точка", "Круг", "Уголки", "Т-образный", "Пиксельный");
        final ColorSetting color = color("Цвет", ColorSetting.Mode.CUSTOM, 0xffffffff);
        final NumberSetting size = num("Длина", 2, 20, .5, 6);
        final NumberSetting gap = num("Зазор", 0, 14, .5, 3);
        final NumberSetting thickness = num("Толщина", .5, 5, .1, 1.6);
        final BoolSetting outline = bool("Тёмная обводка", true);
        final BoolSetting dot = bool("Точка в центре", false);
        final BoolSetting dynamic = bool("Динамический зазор", true);
        final BoolSetting cooldown = bool("Индикатор перезарядки", true);
        final BoolSetting targetColor = bool("Подсветка при наведении", true);
        final ModeSetting perspective=mode("Перспектива","Оба","Оба","От первого лица","От третьего лица");
        final NumberSetting pixelScale=num("Масштаб пикселя",1,8,1,2),alpha=num("Непрозрачность прицела",.1,1,.05,1),offsetX=num("Смещение X",-100,100,1,0),offsetY=num("Смещение Y",-100,100,1,0);
        final TextSetting pixels=text("Пиксели прицела",dev.montana.fx.PixelCrosshair.preset(0).encode());
        private String cachedPixels;private int[] runs=new int[0];
        float spread, hover;

        public Crosshair() {
            super("Crosshair", "Собственный прицел с настройкой формы", Category.VISUALS, "crosshair");
            size.visibleIf(() -> !style.is("Точка")&&!style.is("Пиксельный"));gap.visibleIf(()->!style.is("Пиксельный"));thickness.visibleIf(()->!style.is("Пиксельный"));dynamic.visibleIf(()->!style.is("Пиксельный"));pixelScale.visibleIf(()->style.is("Пиксельный"));pixels.visibleIf(()->false);
            button("Открыть пиксельный редактор",()->{var mc=MinecraftClient.getInstance();mc.setScreen(new dev.montana.gui.CrosshairEditorScreen(mc.currentScreen,pixels.get(),color.get(),value->{pixels.set(value);style.set("Пиксельный");setEnabled(true);ConfigManager.saveState();}));});
        }

        public void onRender2D(float td) {
            var mc = MinecraftClient.getInstance();
            if (mc.player == null || !dev.montana.fx.PixelCrosshair.perspective(firstPerson(),perspective.index()) || mc.currentScreen != null && !(mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen)) return;
            float cx = R2D.width() / 2f+offsetX.f(), cy = R2D.height() / 2f+offsetY.f();
            var v = mc.player.getVelocity();
            float moving = (float) Math.min(1, Math.hypot(v.x, v.z) * 6 + (mc.player.isOnGround() ? 0 : .6));
            float cd = mc.player.getAttackCooldownProgress(td);
            spread = Anim.to(spread, dynamic.on() ? moving * 4 + (1 - cd) * 5 : 0, 12);
            hover = Anim.to(hover, targetColor.on() && mc.targetedEntity != null ? 1 : 0, 12);
            int c = Colors.mulAlpha(Colors.lerp(color.get(), Colors.accent(), hover),alpha.f());
            float g = gap.f() + spread, L = size.f(), w = thickness.f();
            int sh = 0x90000000;
            switch (style.get()) {
                case "Пиксельный" -> drawPixels(cx,cy,c);
                case "Точка" -> {
                    if (outline.on()) R2D.circle(cx, cy, w * 1.6f + 1.2f, sh);
                    R2D.circle(cx, cy, w * 1.6f, c);
                }
                case "Круг" -> {
                    float r = g + L * .5f;
                    if (outline.on()) R2D.ring(cx, cy, r, w + 1.6f, sh);
                    R2D.ring(cx, cy, r, w, c);
                }
                case "Уголки" -> {
                    float d = g + 2, l = L * .7f;
                    for (int sx = -1; sx <= 1; sx += 2)
                        for (int sy = -1; sy <= 1; sy += 2) {
                            float x = cx + sx * d, y = cy + sy * d;
                            seg(x, y, x + sx * l, y, w, c, sh); seg(x, y, x, y + sy * l, w, c, sh);
                        }
                }
                case "Т-образный" -> {
                    seg(cx - g - L, cy, cx - g, cy, w, c, sh); seg(cx + g, cy, cx + g + L, cy, w, c, sh); seg(cx, cy + g, cx, cy + g + L, w, c, sh);
                }
                default -> {
                    seg(cx - g - L, cy, cx - g, cy, w, c, sh); seg(cx + g, cy, cx + g + L, cy, w, c, sh);
                    seg(cx, cy - g - L, cx, cy - g, w, c, sh); seg(cx, cy + g, cx, cy + g + L, w, c, sh);
                }
            }
            if (dot.on() && !style.is("Точка")) { if (outline.on()) R2D.circle(cx, cy, w + 1, sh); R2D.circle(cx, cy, w, c); }
            if (cooldown.on() && cd < .999f) {
                float bw = 22, y = cy + (style.is("Пиксельный")?12.5f*pixelScale.f()/R2D.unit():g+L) + 7;
                R2D.rect(cx - bw / 2, y, bw, 2.4f, 1.2f, 0x80000000);
                R2D.rect(cx - bw / 2, y, bw * cd, 2.4f, 1.2f, Colors.accent());
            }
        }

        private void drawPixels(float cx,float cy,int color){
            if(!java.util.Objects.equals(cachedPixels,pixels.get())){cachedPixels=pixels.get();var grid=dev.montana.fx.PixelCrosshair.decode(cachedPixels);if(grid==null)grid=dev.montana.fx.PixelCrosshair.preset(0);runs=grid.runs();}
            float unit=R2D.unit(),cell=pixelScale.f()/unit,left=Math.round((cx-12.5f*cell)*unit)/unit,top=Math.round((cy-12.5f*cell)*unit)/unit;
            if(outline.on()){float edge=1/unit;int shade=Colors.mulAlpha(0xff07101c,alpha.f());for(int i=0;i<runs.length;i+=3)R2D.rect(left+runs[i+1]*cell-edge,top+runs[i]*cell-edge,runs[i+2]*cell+edge*2,cell+edge*2,0,shade);}
            for(int i=0;i<runs.length;i+=3)R2D.rect(left+runs[i+1]*cell,top+runs[i]*cell,runs[i+2]*cell,cell,0,color);
        }

        void seg(float x1, float y1, float x2, float y2, float w, int c, int sh) {
            if (outline.on()) {
                float dx = Math.signum(x2 - x1) * .8f, dy = Math.signum(y2 - y1) * .8f;
                R2D.line(x1 - dx, y1 - dy, x2 + dx, y2 + dy, w + 1.6f, sh);
            }
            R2D.line(x1, y1, x2, y2, w, c);
        }
    }
}
