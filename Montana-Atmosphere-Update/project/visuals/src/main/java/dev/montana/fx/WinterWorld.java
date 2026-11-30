package dev.montana.fx;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.SnowBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.BlockView;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.biome.ColorResolver;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;

/** Compatibility facade for legacy Sodium mixins. Geometry injection is retired;
 * SnowSurface renders continuously growing, world-anchored vanilla-textured layers.
 * The only live hook here is the cosmetic snow footstep query. No renderer reloads.
 */
public final class WinterWorld {
    private WinterWorld() {}

    public static volatile boolean active;
    private static volatile int thickness = 1;
    private static volatile int revealStage = 16;
    private static volatile boolean drifts = true, snowyGrass = true, buryPlants = true, winterTint = true, snowSteps = true;

    private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    private static final BlockState[] SNOW = new BlockState[9];
    private static final ThreadLocal<BlockPos.Mutable> POS = ThreadLocal.withInitial(BlockPos.Mutable::new);
    private static final ThreadLocal<Chunk> CHUNK = new ThreadLocal<>();

    private static int applied, pending = -1, pendingTicks;

    // ------------------------------------------------------------------ settings

    /** Kept for binary/source compatibility. No chunks are changed. */
    public static void configure(boolean on, int depth, boolean drift, boolean grass, boolean plants, boolean tint, boolean steps, float progress) {
        active=false; // Legacy Sodium hooks intentionally remain inactive; no mesh mutation.
    }
    public static void disable(){active=false;}

    // ------------------------------------------------------------------ Sodium meshing hooks

    /** Block state the chunk mesher should see at x,y,z instead of {@code real}, or null to keep the real one. */
    public static BlockState adjust(BlockRenderView v, int x, int y, int z, BlockState real) {
        if (!active || !WinterProgress.covered(x,z,revealStage)) return null;
        if (real.isAir() || buryPlants && isPlant(real)) {
            BlockPos.Mutable p = POS.get();
            p.set(x, y - 1, z);
            if (!holdsSnow(v, p, v.getBlockState(p))) return null;
            if (v.getLightLevel(LightType.SKY, p.set(x, y, z)) < 15) return null;
            return snow(layers(v, p, x, y, z));
        }
        if (snowyGrass && real.contains(Properties.SNOWY) && !real.get(Properties.SNOWY)) {
            BlockPos.Mutable p = POS.get();
            BlockState above = v.getBlockState(p.set(x, y + 1, z));
            if (!(above.isAir() || buryPlants && isPlant(above))) return null;
            if (v.getLightLevel(LightType.SKY, p) < 15) return null;
            if (!holdsSnow(v, p.set(x, y, z), real)) return null;
            return real.with(Properties.SNOWY, true);
        }
        return null;
    }

    /** Winter colour for grass and leaf tints, or -1 to keep the biome colour. */
    public static int tint(ColorResolver resolver) {
        if (!active || !winterTint) return -1;
        if (resolver == BiomeColors.GRASS_COLOR) return 0x80B497;
        if (resolver == BiomeColors.FOLIAGE_COLOR) return 0x60A17B;
        return -1;
    }

    /** Remembers which chunk Sodium is inspecting (see {@link #skipEmpty}). */
    public static void track(Chunk chunk) {
        CHUNK.set(chunk);
    }

    /**
     * Sodium never meshes sections that contain only air. With the winter world on, the air section
     * right above terrain is kept: it holds the snow lying on the top block row of the section below.
     */
    public static boolean skipEmpty(ChunkSection section) {
        if (section == null) return true;
        boolean empty = section.isEmpty();
        if (!empty || !active) return empty;
        Chunk chunk = CHUNK.get();
        if (chunk == null) return true;
        ChunkSection[] sections = chunk.getSectionArray();
        for (int i = 1; i < sections.length; i++) {
            if (sections[i] == section) return sections[i - 1] == null || sections[i - 1].isEmpty();
        }
        return true;
    }

    // ------------------------------------------------------------------ footsteps

    /** True when the winter world shows snow lying on top of {@code ground}. */
    public static boolean snowOn(World world, BlockPos ground) {
        return dev.montana.modules.Snowfall.snowSteps()&&dev.montana.fx.SnowSurface.onGround(world,ground);
    }

    // ------------------------------------------------------------------ helpers

    private static boolean isPlant(BlockState s) {
        return s.isOf(Blocks.SHORT_GRASS) || s.isOf(Blocks.FERN);
    }

    private static boolean holdsSnow(BlockView v, BlockPos pos, BlockState s) {
        if (s.isAir() || s.isOf(Blocks.ICE) || s.isOf(Blocks.PACKED_ICE) || s.isOf(Blocks.BLUE_ICE) || s.isOf(Blocks.BARRIER)) return false;
        return s.getBlock() instanceof LeavesBlock || s.isSideSolidFullSquare(v, pos, Direction.UP);
    }

    /** Snow depth in layers: base thickness, drifts against walls and soft hills from smooth noise. */
    private static int layers(BlockView v, BlockPos.Mutable p, int x, int y, int z) {
        int base = thickness;
        if (!drifts) return base;
        int walls = 0;
        for (Direction d : SIDES) {
            p.set(x + d.getOffsetX(), y, z + d.getOffsetZ());
            if (v.getBlockState(p).isSideSolidFullSquare(v, p, d.getOpposite())) walls++;
        }
        int n = base + Math.min(walls, 2);
        double hill = noise(x, z);
        if (hill > .62) n++;
        if (hill > .82) n++;
        return Math.min(n, base + 2);
    }

    private static BlockState snow(int layers) {
        int n = MathHelper.clamp(layers, 1, 8);
        BlockState s = SNOW[n];
        if (s == null) SNOW[n] = s = Blocks.SNOW.getDefaultState().with(SnowBlock.LAYERS, n);
        return s;
    }

    /** Smooth value noise on a 6-block grid, 0..1. */
    private static double noise(int x, int z) {
        int gx = Math.floorDiv(x, 6), gz = Math.floorDiv(z, 6);
        double fx = (x - gx * 6) / 6.0, fz = (z - gz * 6) / 6.0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = MathHelper.lerp(fx, rnd(gx, gz), rnd(gx + 1, gz));
        double b = MathHelper.lerp(fx, rnd(gx, gz + 1), rnd(gx + 1, gz + 1));
        return MathHelper.lerp(fz, a, b);
    }

    private static double rnd(int x, int z) {
        int h = x * 0x1F1F1F1F ^ z * 0x5BD1E995;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }
}
