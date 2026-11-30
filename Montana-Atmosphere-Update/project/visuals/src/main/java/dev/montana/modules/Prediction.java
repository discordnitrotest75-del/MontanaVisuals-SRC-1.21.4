package dev.montana.modules;

import dev.montana.core.BoolSetting;
import dev.montana.core.Category;
import dev.montana.core.ColorSetting;
import dev.montana.core.Module;
import dev.montana.core.NumberSetting;
import dev.montana.render.Colors;
import dev.montana.render.W3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.Optional;

/**
 * Trajectory preview for your own throws (Pulse-style Prediction): bow, crossbow, trident,
 * ender pearl, snowball, egg, splash/lingering potion and experience bottle, plus your own pearl
 * while it is flying. Vanilla projectile physics are simulated on the client. The arc is
 * depth-tested like every Montana visual (never drawn through walls) and other players'
 * projectiles are not tracked.
 */
public final class Prediction extends Module {
    private final ColorSetting color = color("Цвет линии", ColorSetting.Mode.CUSTOM, 0xffff87c5);
    private final NumberSetting width = num("Толщина линии", .01, .06, .005, .022);
    private static final String[] ITEMS={"Лук","Арбалет","Трезубец","Жемчуг","Снежки","Яйца","Зелья","Опыт","Заряд ветра"};
    private final dev.montana.core.MultiSetting items=multi("Снаряды",ITEMS,ITEMS);
    private final BoolSetting flying=bool("Жемчуг в полёте",true),marker=bool("Точка столкновения",true),flow=bool("Бегущая подсветка",true);
    private final BoolSetting aimGlow=bool("Подсветить цель при наведении",false);
    private final ColorSetting aimColor=color("Цвет подсветки цели");
    private final NumberSetting brightness = num("Яркость линии", .2, 1, .05, .9);
    private final NumberSetting glow = num("Свечение линии", 0, 1, .05, .4);

    private static final int MAX_STEPS = 240;
    private final double[] px = new double[MAX_STEPS + 2], py = new double[MAX_STEPS + 2], pz = new double[MAX_STEPS + 2];
    private boolean hitEntity;
    private net.minecraft.entity.LivingEntity aimedEntity;
    private boolean readyToFire;
    private Direction hitSide;

    private record Kind(double speed, double gravity, double drag, double waterDrag, float pitchOffset) {}

    private static final Kind PEARL = new Kind(1.5, .03, .99, .8, 0f);

    public Prediction() {
        super("Prediction", "Показывает, куда полетит жемчуг, стрела, трезубец, снежок или зелье", Category.VISUALS, "orbit");
        aimColor.visibleIf(aimGlow::on);
    }

    private Kind kindFor(ClientPlayerEntity p, Hand hand) {
        ItemStack stack = p.getStackInHand(hand);
        if (stack.isEmpty()) return null;
        Item it = stack.getItem();
        boolean using = p.isUsingItem() && p.getActiveHand() == hand;
        {
            if (it == Items.BOW && items.has("Лук")) {
                if (!using) return null;
                float pull = BowItem.getPullProgress(p.getItemUseTime());
                return pull < .1f ? null : new Kind(3.0 * pull, .05, .99, .6, 0f);
            }
            if (it == Items.CROSSBOW && items.has("Арбалет")) return CrossbowItem.isCharged(stack) ? new Kind(3.15, .05, .99, .6, 0f) : null;
            if (it == Items.TRIDENT && items.has("Трезубец")) return using && p.getItemUseTime() >= 10 ? new Kind(2.5, .05, .99, .99, 0f) : null;
        }
        {
            if ((it == Items.ENDER_PEARL && items.has("Жемчуг")) || (it == Items.SNOWBALL && items.has("Снежки")) || (it == Items.EGG && items.has("Яйца"))) return PEARL;
            if ((it == Items.SPLASH_POTION || it == Items.LINGERING_POTION) && items.has("Зелья")) return new Kind(.5, .05, .99, .8, -20f);
            if (it == Items.EXPERIENCE_BOTTLE && items.has("Опыт")) return new Kind(.7, .07, .99, .8, -20f);
            if (it == Items.WIND_CHARGE && items.has("Заряд ветра")) return new Kind(1.5, 0, 1.0, 1.0, 0f);
        }
        return null;
    }

    @Override
    public void onRender3D(float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || p.isSpectator()) return;
        int oldBlend = W3D.blend;
        W3D.blend = W3D.ALPHA;
        try {
            for (Hand hand : Hand.values()) {
                Kind k = kindFor(p, hand);
                if (k == null) continue;
                Vec3d start = p.getLerpedPos(tickDelta).add(0, p.getStandingEyeHeight() - .1, 0);
                var stack=p.getStackInHand(hand);
                readyToFire=!stack.isOf(Items.BOW)||BowItem.getPullProgress(p.getItemUseTime())>=.95f;
                var charged=stack.get(net.minecraft.component.DataComponentTypes.CHARGED_PROJECTILES);
                int shots=stack.isOf(Items.CROSSBOW)&&charged!=null?Math.min(3,Math.max(1,charged.getProjectiles().size())):1;
                for(int shot=0;shot<shots;shot++){
                    float offset=shots==1?0:shot==0?0:shot%2==1?-10:10;
                    drawPath(p,start,launch(p,p.getPitch(tickDelta),p.getYaw(tickDelta)+offset,k),k,true);
                }
                break;
            }
            if (flying.on()) {
                for (Entity e : mc.world.getEntities()) {
                    if (e instanceof EnderPearlEntity pearl && pearl.getOwner() == p && pearl.squaredDistanceTo(p)<128*128) {
                        drawPath(p, pearl.getLerpedPos(tickDelta), pearl.getVelocity(), PEARL, false);
                    }
                }
            }
        } finally {
            W3D.blend = oldBlend;
        }
    }

    /** Same launch maths as ProjectileEntity.setVelocity, without the random spread. */
    private static Vec3d launch(ClientPlayerEntity p, float pitch, float yaw, Kind k) {
        float rad = 0.017453292F;
        float f = -MathHelper.sin(yaw * rad) * MathHelper.cos(pitch * rad);
        float g = -MathHelper.sin((pitch + k.pitchOffset()) * rad);
        float h = MathHelper.cos(yaw * rad) * MathHelper.cos(pitch * rad);
        Vec3d v = new Vec3d(f, g, h).normalize().multiply(k.speed());
        Vec3d m = p.getVelocity();
        return v.add(m.x, p.isOnGround() ? 0.0 : m.y, m.z);
    }

    /** Tick-by-tick flight: move, then drag, then gravity (vanilla order). Returns the last point index. */
    private int simulate(ClientPlayerEntity p, Vec3d start, Vec3d vel, Kind k) {
        World w = p.getWorld();
        hitEntity = false;aimedEntity=null;
        hitSide = null;
        double x = start.x, y = start.y, z = start.z, vx = vel.x, vy = vel.y, vz = vel.z;
        px[0] = x;
        py[0] = y;
        pz[0] = z;
        int n = 0;
        while (n < MAX_STEPS) {
            Vec3d a = new Vec3d(x, y, z), b = new Vec3d(x + vx, y + vy, z + vz);
            BlockHitResult bh = w.raycast(new RaycastContext(a, b, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
            boolean blockHit = bh.getType() != HitResult.Type.MISS;
            Vec3d end = blockHit ? bh.getPos() : b;
            double best = a.squaredDistanceTo(end);
            Vec3d entityPos = null;
            Box sweep = new Box(a, end).expand(1.0);
            for (Entity e : w.getOtherEntities(p, sweep, q -> q.isAlive() && q.canHit() && !q.isSpectator() && !q.isConnectedThroughVehicle(p))) {
                Optional<Vec3d> o = e.getBoundingBox().expand(.3).raycast(a, end);
                if (o.isPresent()) {
                    double d = a.squaredDistanceTo(o.get());
                    if (d < best) {
                        best = d;
                        entityPos = o.get();
                        aimedEntity=e instanceof net.minecraft.entity.LivingEntity le?le:null;
                    }
                }
            }
            n++;
            if (entityPos != null) {
                px[n] = entityPos.x;
                py[n] = entityPos.y;
                pz[n] = entityPos.z;
                hitEntity = true;
                return n;
            }
            if (blockHit) {
                px[n] = end.x;
                py[n] = end.y;
                pz[n] = end.z;
                hitSide = bh.getSide();
                return n;
            }
            x = b.x;
            y = b.y;
            z = b.z;
            px[n] = x;
            py[n] = y;
            pz[n] = z;
            double drag = w.getFluidState(BlockPos.ofFloored(x, y, z)).isIn(FluidTags.WATER) ? k.waterDrag() : k.drag();
            vx *= drag;
            vy *= drag;
            vz *= drag;
            vy -= k.gravity();
            if (y < w.getBottomY() - 16) break;
        }
        return n;
    }

    private void drawPath(ClientPlayerEntity p, Vec3d start, Vec3d vel, Kind k, boolean fromHand) {
        int n = simulate(p, start, vel, k);
        if (n < 2) return;
        float w = width.f();
        double hx = 0, hy = 0, hz = 0;
        if (fromHand && MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) {
            // start at the hand and blend into the real path over the first ticks
            hx = W3D.rx * .3 - W3D.ux * .2;
            hy = W3D.ry * .3 - W3D.uy * .2;
            hz = W3D.rz * .3 - W3D.uz * .2;
        }
        for (int i = 0; i < n; i++) {
            double fa = Math.max(0, 1 - i / 6.0), fb = Math.max(0, 1 - (i + 1) / 6.0);
            int ca = lineColor((float) i / n, i), cb = lineColor((float) (i + 1) / n, i + 1);
            if (glow.f() > 0) W3D.line(px[i] + hx * fa, py[i] + hy * fa, pz[i] + hz * fa,
                    px[i + 1] + hx * fb, py[i + 1] + hy * fb, pz[i + 1] + hz * fb, w * 3.5f, Colors.mulAlpha(ca, glow.f() * .35f), Colors.mulAlpha(cb, glow.f() * .35f));
            W3D.line(px[i] + hx * fa, py[i] + hy * fa, pz[i] + hz * fa,
                    px[i + 1] + hx * fb, py[i + 1] + hy * fb, pz[i + 1] + hz * fb, w, ca, cb);
        }
        if (marker.on()&&(hitEntity||hitSide!=null))drawMarker(px[n],py[n],pz[n]);
        if(fromHand&&aimGlow.on()&&readyToFire&&hitEntity&&aimedEntity!=null){
            var box=aimedEntity.getBoundingBox().expand(.025);int c=aimColor.get();
            W3D.boxEdges(box.minX,box.minY,box.minZ,box.maxX,box.maxY,box.maxZ,.045f,c);
            W3D.ringBillboard(px[n],py[n],pz[n],.16,.025f,40,c);
        }
    }

    private int lineColor(float progress, int i) {
        int c = color.get(progress);
        float a = brightness.f();
        if (flow.on()) a = brightness.f() * (.55f + .45f * (float) (.5 + .5 * Math.sin(progress * 18.0 - W3D.time * 4.0)));
        return Colors.mulAlpha(c, a * Math.min(1f, i / 3f));
    }

    /** Ring on the face that will be hit (red when the throw hits an entity). */
    private void drawMarker(double x, double y, double z) {
        double t = W3D.time;
        int c = hitEntity&&aimGlow.on()&&readyToFire ? aimColor.get() : color.get(0f);
        double r = .3 + .06 * (.5 + .5 * Math.sin(t * 5));
        Direction s = hitSide == null ? Direction.UP : hitSide;
        double nx = s.getOffsetX() * .02, ny = s.getOffsetY() * .02, nz = s.getOffsetZ() * .02;
        double ux, uy, uz, vx, vy, vz;
        if (s.getAxis() == Direction.Axis.Y) { ux = 1; uy = 0; uz = 0; vx = 0; vy = 0; vz = 1; }
        else if (s.getAxis() == Direction.Axis.X) { ux = 0; uy = 1; uz = 0; vx = 0; vy = 0; vz = 1; }
        else { ux = 1; uy = 0; uz = 0; vx = 0; vy = 1; vz = 0; }
        int ring = Colors.mulAlpha(c, .95f), inner = Colors.mulAlpha(c, .45f);
        int segs = 40;
        for (int i = 0; i < segs; i++) {
            double a0 = i * Math.PI * 2 / segs + t, a1 = (i + 1) * Math.PI * 2 / segs + t;
            double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            W3D.line(x + nx + (ux * c0 + vx * s0) * r, y + ny + (uy * c0 + vy * s0) * r, z + nz + (uz * c0 + vz * s0) * r,
                    x + nx + (ux * c1 + vx * s1) * r, y + ny + (uy * c1 + vy * s1) * r, z + nz + (uz * c1 + vz * s1) * r, .03f, ring, ring);
            if ((i & 1) == 0) {
                double ri = r * .45;
                W3D.line(x + nx + (ux * c0 + vx * s0) * ri, y + ny + (uy * c0 + vy * s0) * ri, z + nz + (uz * c0 + vz * s0) * ri,
                        x + nx + (ux * c1 + vx * s1) * ri, y + ny + (uy * c1 + vy * s1) * ri, z + nz + (uz * c1 + vz * s1) * ri, .02f, inner, inner);
            }
        }
    }
}
